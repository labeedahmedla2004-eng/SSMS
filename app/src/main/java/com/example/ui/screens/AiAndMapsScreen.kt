package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GeoPoint
import com.example.data.MapsGroundedAnswer
import com.example.data.ServiceTriageAdvice
import com.example.domain.CustomerAddress
import com.example.domain.CustomerAppliance
import com.example.domain.ServiceCategory
import com.example.domain.ServiceRequest
import com.example.domain.UserRole
import com.example.domain.WorkOrderJob
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.StatusTone
import com.example.ui.components.toneForStatus
import com.example.ui.viewmodel.UiState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

data class MapLocationPin(
  val id: String,
  val title: String,
  val subtitle: String,
  val address: String,
  val kind: String,
  val status: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAndMapsScreen(
  effectiveRole: UserRole,
  jobs: List<WorkOrderJob>,
  requests: List<ServiceRequest>,
  addresses: List<CustomerAddress>,
  appliances: List<CustomerAppliance>,
  isMapsSdkConfigured: Boolean,
  deviceLocationState: UiState<GeoPoint?>?,
  geocodedPins: Map<String, GeoPoint>,
  triageState: UiState<ServiceTriageAdvice>?,
  mapsGroundedState: UiState<MapsGroundedAnswer>?,
  prefilledAnchorAddress: String?,
  prefilledQueryNonce: Int,
  onRequestDeviceLocation: () -> Unit,
  onGeocodeAddresses: (List<Pair<String, String>>) -> Unit,
  onRunTriage: (ServiceCategory, String, String?) -> Unit,
  onRunMapsGroundedQuery: (String, String?, Boolean) -> Unit,
) {
  val context = LocalContext.current
  var selectedTab by remember { mutableIntStateOf(0) }
  var selectedAnchorAddress by remember { mutableStateOf(prefilledAnchorAddress ?: "") }
  var useDeviceGps by remember { mutableStateOf(false) }

  LaunchedEffect(prefilledQueryNonce, prefilledAnchorAddress) {
    if (prefilledQueryNonce > 0 && !prefilledAnchorAddress.isNullOrBlank()) {
      selectedAnchorAddress = prefilledAnchorAddress
      useDeviceGps = false
      selectedTab = 1
    }
  }

  val locationPins = remember(jobs, requests, addresses) {
    buildList {
      jobs.forEach { job ->
        if (job.serviceAddress.isNotBlank()) {
          add(
            MapLocationPin(
              id = "job_${job.id}",
              title = "${job.referenceCode} • ${job.serviceName}",
              subtitle = "${job.customerName} • ${job.scheduledSlot}",
              address = job.serviceAddress,
              kind = "Job",
              status = job.status,
            )
          )
        }
      }
      requests.forEach { req ->
        if (req.serviceAddress.isNotBlank()) {
          add(
            MapLocationPin(
              id = "req_${req.id}",
              title = "${req.referenceCode} • ${req.serviceName}",
              subtitle = "${req.customerName} • ${req.urgencyEnum.label}",
              address = req.serviceAddress,
              kind = "Request",
              status = req.status,
            )
          )
        }
      }
      addresses.forEach { addr ->
        val full = "${addr.street}, ${addr.city}".trim(',', ' ')
        if (full.isNotBlank()) {
          add(
            MapLocationPin(
              id = "addr_${addr.id}",
              title = addr.label,
              subtitle = addr.notes ?: "Saved customer address",
              address = full,
              kind = "Address",
              status = if (addr.defaultAddress) "ACTIVE" else "AVAILABLE",
            )
          )
        }
      }
    }
  }

  LaunchedEffect(locationPins) {
    val distinctAddresses = locationPins.map { it.address to it.address }.distinctBy { it.first }
    if (distinctAddresses.isNotEmpty()) {
      onGeocodeAddresses(distinctAddresses)
    }
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
      val granted = grants.values.any { it }
      if (granted) {
        useDeviceGps = true
        onRequestDeviceLocation()
      }
    }

  Column(modifier = Modifier.fillMaxSize().testTag("ai_maps_screen")) {
    PrimaryTabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text("Dispatch Map") },
        modifier = Modifier.testTag("tab_dispatch_map"),
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text("AI & Maps Locator") },
        modifier = Modifier.testTag("tab_ai_locator"),
      )
    }

    when (selectedTab) {
      0 -> DispatchMapTab(
        locationPins = locationPins,
        geocodedPins = geocodedPins,
        isMapsSdkConfigured = isMapsSdkConfigured,
        deviceLocationState = deviceLocationState,
        onUseMyLocation = {
          permissionLauncher.launch(
            arrayOf(
              Manifest.permission.ACCESS_COARSE_LOCATION,
              Manifest.permission.ACCESS_FINE_LOCATION,
            )
          )
        },
        onOpenExternalMaps = { address -> openGoogleMapsQuery(context, address) },
        onFindNearbySupply = { address ->
          selectedAnchorAddress = address
          useDeviceGps = false
          selectedTab = 1
        },
      )

      1 -> AiAndGroundedLocatorTab(
        effectiveRole = effectiveRole,
        locationPins = locationPins,
        appliances = appliances,
        selectedAnchorAddress = selectedAnchorAddress,
        useDeviceGps = useDeviceGps,
        deviceLocationState = deviceLocationState,
        triageState = triageState,
        mapsGroundedState = mapsGroundedState,
        onSelectAnchorAddress = { addr ->
          selectedAnchorAddress = addr
          useDeviceGps = false
        },
        onToggleDeviceGps = { enabled ->
          if (enabled) {
            permissionLauncher.launch(
              arrayOf(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION,
              )
            )
          } else {
            useDeviceGps = false
          }
        },
        onRunTriage = onRunTriage,
        onRunMapsGroundedQuery = onRunMapsGroundedQuery,
        onOpenUri = { uri -> openExternalUri(context, uri) },
      )
    }
  }
}

@Composable
private fun DispatchMapTab(
  locationPins: List<MapLocationPin>,
  geocodedPins: Map<String, GeoPoint>,
  isMapsSdkConfigured: Boolean,
  deviceLocationState: UiState<GeoPoint?>?,
  onUseMyLocation: () -> Unit,
  onOpenExternalMaps: (String) -> Unit,
  onFindNearbySupply: (String) -> Unit,
) {
  val devicePoint = (deviceLocationState as? UiState.Success)?.data
  val firstGeocoded = locationPins.firstNotNullOfOrNull { geocodedPins[it.address] }
  val initialLatLng =
    devicePoint?.let { LatLng(it.latitude, it.longitude) }
      ?: firstGeocoded?.let { LatLng(it.latitude, it.longitude) }
      ?: LatLng(37.7749, -122.4194)

  val cameraPositionState = rememberCameraPositionState {
    position = CameraPosition.fromLatLngZoom(initialLatLng, 11f)
  }

  LaunchedEffect(devicePoint) {
    devicePoint?.let {
      cameraPositionState.animate(
        CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 12.5f)
      )
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dispatch_map_tab"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(
        title = "Field Dispatch & Service Map",
        subtitle = "Active work orders, service requests, and saved addresses",
        trailing = {
          OutlinedButton(
            onClick = onUseMyLocation,
            modifier = Modifier.testTag("use_my_location_button"),
          ) {
            Icon(Icons.Filled.MyLocation, contentDescription = "Locate me")
            Text(" Locate", modifier = Modifier.padding(start = 4.dp))
          }
        },
      )
    }

    if (deviceLocationState is UiState.Error) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          shape = MaterialTheme.shapes.medium,
        ) {
          Text(
            text = deviceLocationState.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }

    item {
      if (isMapsSdkConfigured) {
        Card(
          shape = MaterialTheme.shapes.large,
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(270.dp)
                .clip(MaterialTheme.shapes.large),
          ) {
            GoogleMap(
              modifier = Modifier.fillMaxSize().testTag("google_map_canvas"),
              cameraPositionState = cameraPositionState,
              uiSettings = MapUiSettings(zoomControlsEnabled = true, compassEnabled = true),
            ) {
              devicePoint?.let { pt ->
                Marker(
                  state = MarkerState(position = LatLng(pt.latitude, pt.longitude)),
                  title = "My Current Location",
                  snippet = "Active field position",
                  icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN),
                )
              }
              locationPins.forEach { pin ->
                val geo = geocodedPins[pin.address]
                if (geo != null) {
                  val hue = when (pin.kind) {
                    "Job" -> BitmapDescriptorFactory.HUE_AZURE
                    "Request" -> BitmapDescriptorFactory.HUE_ORANGE
                    else -> BitmapDescriptorFactory.HUE_VIOLET
                  }
                  Marker(
                    state = MarkerState(position = LatLng(geo.latitude, geo.longitude)),
                    title = pin.title,
                    snippet = "${pin.kind} • ${pin.address}",
                    icon = BitmapDescriptorFactory.defaultMarker(hue),
                  )
                }
              }
            }
          }
        }
      } else {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("maps_key_setup_notice"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Filled.Map,
              contentDescription = "Google Maps Setup",
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Configure MAPS_API_KEY for Embedded Map Tiles",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
              Text(
                text = "Add your Google Maps Android API key as MAPS_API_KEY in the AI Studio Secrets panel to render live embedded tiles. Native Google Maps navigation and Gemini Maps Grounding work immediately below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }
      }
    }

    item {
      SectionHeader(
        title = "Service Stops (${locationPins.size})",
        subtitle = "Tap Navigate for turn-by-turn directions or search nearby supply houses",
      )
    }

    if (locationPins.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Filled.LocationOn,
          title = "No service locations logged yet",
          tip = "Save a customer address or create a service booking/work order to view pins here.",
        )
      }
    } else {
      items(locationPins, key = { it.id }) { pin ->
        val geo = geocodedPins[pin.address]
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                  text = pin.title,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              StatusBadge(label = pin.kind, tone = toneForStatus(pin.status))
            }
            Text(pin.address, style = MaterialTheme.typography.bodyMedium)
            Text(
              text = buildString {
                append(pin.subtitle)
                if (geo != null) {
                  append(" • Pin (${String.format("%.4f", geo.latitude)}, ${String.format("%.4f", geo.longitude)})")
                }
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = { onOpenExternalMaps(pin.address) },
                modifier = Modifier.testTag("navigate_pin_${pin.id}"),
              ) {
                Icon(Icons.Filled.Directions, contentDescription = "Navigate")
                Text(" Navigate", modifier = Modifier.padding(start = 4.dp))
              }
              OutlinedButton(
                onClick = { onFindNearbySupply(pin.address) },
                modifier = Modifier.testTag("supply_pin_${pin.id}"),
              ) {
                Icon(Icons.Filled.Storefront, contentDescription = "Nearby supply")
                Text(" Nearby Supply", modifier = Modifier.padding(start = 4.dp))
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiAndGroundedLocatorTab(
  effectiveRole: UserRole,
  locationPins: List<MapLocationPin>,
  appliances: List<CustomerAppliance>,
  selectedAnchorAddress: String,
  useDeviceGps: Boolean,
  deviceLocationState: UiState<GeoPoint?>?,
  triageState: UiState<ServiceTriageAdvice>?,
  mapsGroundedState: UiState<MapsGroundedAnswer>?,
  onSelectAnchorAddress: (String) -> Unit,
  onToggleDeviceGps: (Boolean) -> Unit,
  onRunTriage: (ServiceCategory, String, String?) -> Unit,
  onRunMapsGroundedQuery: (String, String?, Boolean) -> Unit,
  onOpenUri: (String) -> Unit,
) {
  var mapsQuery by remember {
    mutableStateOf(
      when (effectiveRole) {
        UserRole.TECHNICIAN -> "Nearest plumbing supply stores and appliance parts distributors open now"
        UserRole.MANAGER, UserRole.ADMINISTRATOR -> "Plumbing wholesale suppliers and HVAC/appliance parts warehouses nearby"
        else -> "Hardware stores and appliance service supply shops near me"
      }
    )
  }

  var triageCategory by remember { mutableStateOf(ServiceCategory.APPLIANCE_REPAIR) }
  var selectedAppliance by remember { mutableStateOf<CustomerAppliance?>(null) }
  var symptomText by remember { mutableStateOf("") }

  val suggestedMapPrompts = remember(effectiveRole) {
    when (effectiveRole) {
      UserRole.TECHNICIAN -> listOf(
        "Nearest plumbing supply house open now",
        "Appliance spare parts distributor nearby",
        "Hardware store with copper fittings & shutoff valves",
      )
      UserRole.MANAGER, UserRole.ADMINISTRATOR -> listOf(
        "Wholesale plumbing & appliance parts warehouses nearby",
        "Commercial HVAC & refrigeration parts suppliers",
        "Closest hardware stores open today",
      )
      else -> listOf(
        "Hardware stores open now near my address",
        "Water shutoff & plumbing emergency supply nearby",
        "Appliance water filter & hose stores nearby",
      )
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("ai_locator_tab"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SectionHeader(
        title = "Nearby Supply & Place Locator",
        subtitle = "Location-aware search powered by Gemini & Google Maps data",
      )
    }

    item {
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Location Anchor", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = useDeviceGps,
                onClick = { onToggleDeviceGps(!useDeviceGps) },
                leadingIcon = { Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = {
                  Text(
                    if (deviceLocationState is UiState.Success && deviceLocationState.data != null) "My GPS (Ready)"
                    else "Use My GPS"
                  )
                },
                modifier = Modifier.testTag("anchor_device_gps_chip"),
              )
            }
            items(locationPins.distinctBy { it.address }.take(6), key = { it.id }) { pin ->
              FilterChip(
                selected = !useDeviceGps && selectedAnchorAddress == pin.address,
                onClick = { onSelectAnchorAddress(pin.address) },
                label = { Text(pin.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              )
            }
          }

          if (!useDeviceGps && selectedAnchorAddress.isNotBlank()) {
            Text(
              text = "Anchored to: $selectedAnchorAddress",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            suggestedMapPrompts.forEach { preset ->
              AssistChip(
                onClick = { mapsQuery = preset },
                label = { Text(preset, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              )
            }
          }

          OutlinedTextField(
            value = mapsQuery,
            onValueChange = { mapsQuery = it },
            label = { Text("Ask about nearby supply houses, parts shops, or places") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("maps_grounding_query_input"),
          )

          Button(
            enabled = mapsQuery.trim().length >= 3 && mapsGroundedState !is UiState.Loading,
            onClick = {
              onRunMapsGroundedQuery(
                mapsQuery,
                selectedAnchorAddress.ifBlank { null },
                useDeviceGps,
              )
            },
            modifier = Modifier.fillMaxWidth().testTag("run_maps_grounding_button"),
          ) {
            if (mapsGroundedState is UiState.Loading) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Text(" Searching with Google Maps...", modifier = Modifier.padding(start = 8.dp))
            } else {
              Icon(Icons.Filled.Search, contentDescription = null)
              Text(" Search Nearby with Google Maps", modifier = Modifier.padding(start = 6.dp))
            }
          }

          when (mapsGroundedState) {
            is UiState.Error -> {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                  Text(
                    text = mapsGroundedState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
              }
            }

            is UiState.Success -> {
              val answer = mapsGroundedState.data
              HorizontalDivider()
              Text(
                text = answer.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("maps_grounding_result_text"),
              )

              if (answer.sources.isNotEmpty()) {
                Text(
                  text = "Sources (${answer.sources.size})",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  answer.sources.forEach { src ->
                    OutlinedButton(
                      onClick = { onOpenUri(src.uri) },
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Icon(Icons.Filled.Place, contentDescription = null, modifier = Modifier.size(18.dp))
                      Text(
                        text = src.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                      )
                      Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open source", modifier = Modifier.size(16.dp))
                    }
                  }
                }
              }

              // Compliant Google Maps text attribution immediately following grounded content
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "Place data provided via",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "Google Maps",
                  fontFamily = FontFamily.SansSerif,
                  fontWeight = FontWeight.Normal,
                  fontSize = 13.sp,
                  maxLines = 1,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            else -> Unit
          }
        }
      }
    }

    item {
      SectionHeader(
        title = "AI Service & Diagnostic Assistant",
        subtitle = "Pre-visit troubleshooting, safety steps & probable parts (Gemini 3.8 Flash)",
      )
    }

    item {
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ServiceCategory.entries.forEach { cat ->
              FilterChip(
                selected = triageCategory == cat,
                onClick = { triageCategory = cat },
                label = { Text(cat.label) },
              )
            }
          }

          if (appliances.isNotEmpty() && triageCategory == ServiceCategory.APPLIANCE_REPAIR) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(appliances, key = { it.id }) { app ->
                FilterChip(
                  selected = selectedAppliance?.id == app.id,
                  onClick = { selectedAppliance = if (selectedAppliance?.id == app.id) null else app },
                  label = { Text("${app.brand} ${app.model}") },
                )
              }
            }
          }

          OutlinedTextField(
            value = symptomText,
            onValueChange = { symptomText = it },
            label = { Text("Describe appliance or plumbing issue") },
            placeholder = { Text("e.g., Front-load washer shows UE error and won't drain") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("ai_triage_symptom_input"),
          )

          Button(
            enabled = symptomText.trim().length >= 4 && triageState !is UiState.Loading,
            onClick = {
              onRunTriage(
                triageCategory,
                symptomText,
                selectedAppliance?.let { "${it.categoryEnum.label}: ${it.brand} ${it.model}" },
              )
            },
            modifier = Modifier.fillMaxWidth().testTag("run_ai_triage_button"),
          ) {
            if (triageState is UiState.Loading) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Text(" Diagnosing...", modifier = Modifier.padding(start = 8.dp))
            } else {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null)
              Text(" Run Smart Diagnosis", modifier = Modifier.padding(start = 6.dp))
            }
          }

          when (triageState) {
            is UiState.Error -> {
              Text(
                text = triageState.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }

            is UiState.Success -> {
              HorizontalDivider()
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Filled.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("AI Technical Brief", style = MaterialTheme.typography.titleSmall)
                StatusBadge(label = triageState.data.modelUsed, tone = StatusTone.INFO)
              }
              Text(
                text = triageState.data.summary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("ai_triage_result_text"),
              )
            }

            else -> Unit
          }
        }
      }
    }
  }
}

fun openGoogleMapsQuery(context: Context, queryAddress: String) {
  val encoded = Uri.encode(queryAddress)
  val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded"))
  val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded"))
  if (geoIntent.resolveActivity(context.packageManager) != null) {
    context.startActivity(geoIntent)
  } else {
    context.startActivity(webIntent)
  }
}

private fun openExternalUri(context: Context, uriString: String) {
  runCatching {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uriString)))
  }
}
