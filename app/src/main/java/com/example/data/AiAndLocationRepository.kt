package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.domain.ServiceCategory
import com.example.domain.UserRole
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LatLng
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.ToolConfig
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.retrievalConfig
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume

data class GeoPoint(
  val latitude: Double,
  val longitude: Double,
  val label: String = "",
)

data class MapsGroundedSource(
  val title: String,
  val uri: String,
  val placeId: String?,
)

data class MapsGroundedAnswer(
  val text: String,
  val sources: List<MapsGroundedSource>,
  val usedMapsGrounding: Boolean,
  val anchorLabel: String?,
)

data class ServiceTriageAdvice(
  val summary: String,
  val modelUsed: String,
)

class AiAndLocationRepository(private val context: Context) {

  private val firebaseAi by lazy {
    Firebase.ai(backend = GenerativeBackend.googleAI())
  }

  private val triageModel by lazy {
    firebaseAi.generativeModel(
      modelName = MODEL_GEMINI_FLASH,
      generationConfig = generationConfig {
        temperature = 0.4f
        maxOutputTokens = 1024
      },
      systemInstruction = content {
        text(
          "You are an expert Appliance Repair and Plumbing Operations Specialist inside Smart Service Manager (SSMS). " +
            "Provide concise, practical, safety-first guidance. Include: (1) likely root cause, " +
            "(2) recommended SSMS service category (Appliance Repair or Plumbing) and urgency level, " +
            "(3) immediate safety precautions before a technician arrives, and (4) likely tools or spare parts needed."
        )
      },
    )
  }

  fun isMapsSdkKeyConfigured(): Boolean {
    val key = BuildConfig.MAPS_API_KEY
    return key.isNotBlank() && key != "MY_MAPS_API_KEY"
  }

  fun hasLocationPermission(): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  @SuppressLint("MissingPermission")
  suspend fun getCurrentDeviceLocation(): Result<GeoPoint> {
    if (!hasLocationPermission()) {
      return Result.failure(IllegalStateException("Location permission has not been granted."))
    }
    return try {
      val fusedClient = LocationServices.getFusedLocationProviderClient(context)
      val cts = CancellationTokenSource()
      val loc =
        withTimeout(15_000L) {
          suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { cts.cancel() }
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
              .addOnSuccessListener { current ->
                if (current != null) {
                  cont.resume(current)
                } else {
                  fusedClient.lastLocation
                    .addOnSuccessListener { last -> cont.resume(last) }
                    .addOnFailureListener { cont.resume(null) }
                }
              }
              .addOnFailureListener {
                fusedClient.lastLocation
                  .addOnSuccessListener { last -> cont.resume(last) }
                  .addOnFailureListener { cont.resume(null) }
              }
          }
        }
      if (loc != null) {
        Result.success(GeoPoint(loc.latitude, loc.longitude, "My Current Location"))
      } else {
        Result.failure(IllegalStateException("Unable to acquire GPS fix. Select a saved or job address instead."))
      }
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      Log.w(TAG, "Failed to get device location", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Location lookup failed."))
    }
  }

  suspend fun geocodeAddress(addressText: String, label: String = addressText): GeoPoint? {
    val query = addressText.trim()
    if (query.length < 3 || !Geocoder.isPresent()) return null
    return try {
      withContext(Dispatchers.IO) {
        val geocoder = Geocoder(context, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          suspendCancellableCoroutine { cont ->
            geocoder.getFromLocationName(query, 1) { addresses ->
              val first = addresses.firstOrNull()
              if (cont.isActive) {
                cont.resume(
                  first?.let { GeoPoint(it.latitude, it.longitude, label) }
                )
              }
            }
          }
        } else {
          @Suppress("DEPRECATION")
          val first = geocoder.getFromLocationName(query, 1)?.firstOrNull()
          first?.let { GeoPoint(it.latitude, it.longitude, label) }
        }
      }
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      Log.w(TAG, "Geocoding failed for $query", e)
      null
    }
  }

  suspend fun analyzeServiceIssue(
    role: UserRole,
    category: ServiceCategory,
    symptomDescription: String,
    applianceSummary: String?,
  ): Result<ServiceTriageAdvice> {
    val cleanDesc = symptomDescription.trim()
    if (cleanDesc.length < 4) {
      return Result.failure(IllegalArgumentException("Please enter a symptom or technical question (at least 4 characters)."))
    }
    return try {
      val promptText = buildString {
        appendLine("User Role: ${role.label}")
        appendLine("Service Category: ${category.label}")
        if (!applianceSummary.isNullOrBlank()) {
          appendLine("Linked Asset: $applianceSummary")
        }
        appendLine("Symptom / Question: $cleanDesc")
      }
      val response = withTimeout(AI_TIMEOUT_MS) {
        triageModel.generateContent(promptText)
      }
      val text = response.text?.trim()
      if (text.isNullOrBlank()) {
        Result.failure(IllegalStateException("Gemini returned an empty diagnostic response. Please try again."))
      } else {
        Result.success(ServiceTriageAdvice(summary = text, modelUsed = MODEL_GEMINI_FLASH))
      }
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      Log.w(TAG, "Service triage generation failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "AI diagnostic request failed."))
    }
  }

  suspend fun askMapsGroundedAssistant(
    query: String,
    role: UserRole,
    anchorPoint: GeoPoint?,
    anchorAddressHint: String?,
  ): Result<MapsGroundedAnswer> {
    val cleanQuery = query.trim()
    if (cleanQuery.length < 3) {
      return Result.failure(IllegalArgumentException("Please enter a location or supply query."))
    }
    return try {
      val toolConfig =
        anchorPoint?.let { pt ->
          ToolConfig(
            retrievalConfig = retrievalConfig {
              latLng = LatLng(latitude = pt.latitude, longitude = pt.longitude)
              languageCode = "en-US"
            }
          )
        }

      val groundedModel = firebaseAi.generativeModel(
        modelName = MODEL_GEMINI_FLASH,
        tools = listOf(Tool.googleMaps()),
        toolConfig = toolConfig,
        generationConfig = generationConfig {
          temperature = 0.3f
          maxOutputTokens = 1024
        },
        systemInstruction = content {
          text(
            "You are a location-aware Field Service & Supply Assistant for Smart Service Manager (appliance repair & plumbing). " +
              "When asked about nearby plumbing/appliance supply stores, hardware shops, neighborhoods, or service areas, " +
              "use the Google Maps tool to return accurate names, addresses, hours, and practical logistics."
          )
        },
      )

      val fullPrompt = buildString {
        appendLine("Role: ${role.label}")
        if (!anchorAddressHint.isNullOrBlank()) {
          appendLine("Reference Location: $anchorAddressHint")
        }
        appendLine("Query: $cleanQuery")
      }

      val response = withTimeout(AI_TIMEOUT_MS) {
        groundedModel.generateContent(fullPrompt)
      }

      val answerText = response.text?.trim()
      if (answerText.isNullOrBlank()) {
        return Result.failure(IllegalStateException("No response received from Google Maps-grounded assistant."))
      }

      val groundingMetadata = response.candidates.firstOrNull()?.groundingMetadata
      val sources = groundingMetadata?.groundingChunks
        ?.mapNotNull { chunk ->
          val maps = chunk.maps ?: return@mapNotNull null
          val title = maps.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
          val uri = maps.uri?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
          MapsGroundedSource(
            title = title,
            uri = uri,
            placeId = maps.placeId,
          )
        }
        ?.distinctBy { it.uri }
        .orEmpty()

      Result.success(
        MapsGroundedAnswer(
          text = answerText,
          sources = sources,
          usedMapsGrounding = groundingMetadata != null || sources.isNotEmpty(),
          anchorLabel = anchorPoint?.label?.ifBlank { anchorAddressHint } ?: anchorAddressHint,
        )
      )
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      Log.w(TAG, "Maps-grounded AI request failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Google Maps-grounded AI query failed."))
    }
  }

  private companion object {
    const val TAG = "AiLocationRepo"
    const val MODEL_GEMINI_FLASH = "gemini-3.8-flash"
    const val AI_TIMEOUT_MS = 60_000L
  }
}
