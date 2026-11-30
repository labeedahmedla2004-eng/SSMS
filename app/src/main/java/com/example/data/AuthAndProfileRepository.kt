package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.AppNotification
import com.example.domain.ApplianceCategory
import com.example.domain.AuditLog
import com.example.domain.CustomerAddress
import com.example.domain.CustomerAppliance
import com.example.domain.CustomerRecord
import com.example.domain.CustomerType
import com.example.domain.NotificationCategory
import com.example.domain.TechnicianProfile
import com.example.domain.TechnicianType
import com.example.domain.UserProfile
import com.example.domain.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AuthAndProfileRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing SSMS.")

  fun isBootstrappedAdmin(): Boolean {
    val user = auth.currentUser ?: return false
    return user.email == "labeedahmedla2004@gmail.com" && user.isEmailVerified
  }

  suspend fun ensureCurrentUserProfile(
    onboardingDisplayName: String? = null,
    onboardingPhone: String? = null,
    onboardingCustomerType: CustomerType = CustomerType.RESIDENTIAL,
    onboardingCompanyName: String? = null,
    onboardingTechType: TechnicianType? = null,
    onboardingSkills: List<String> = emptyList(),
  ): Result<UserProfile> =
    try {
      val user = auth.currentUser ?: error("Not signed in")
      val uid = user.uid
      val docRef = db.collection("users").document(uid)
      val existing = docRef.get().await()
      if (existing.exists()) {
        val profile = existing.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (profile != null) return Result.success(profile)
      }
      val role = if (isBootstrappedAdmin()) UserRole.ADMINISTRATOR.name else UserRole.CUSTOMER.name
      val resolvedName =
        onboardingDisplayName?.trim()?.takeIf { it.isNotBlank() }
          ?: user.displayName?.takeIf { it.isNotBlank() }
          ?: (user.email?.substringBefore("@") ?: "SSMS User")
      val resolvedPhone =
        onboardingPhone?.trim()?.takeIf { it.isNotBlank() }
          ?: (user.phoneNumber ?: "")
      val profile =
        UserProfile(
          id = uid,
          userId = uid,
          displayName = resolvedName.take(120),
          email = user.email ?: "user@ssms.local",
          phone = resolvedPhone.take(40),
          role = role,
          customerType = onboardingCustomerType.name,
          companyName = onboardingCompanyName?.trim()?.takeIf { it.isNotBlank() }?.take(150),
          technicianType = onboardingTechType?.name,
          skills = onboardingSkills.map { it.trim() }.filter { it.isNotBlank() }.take(15),
          available = true,
          active = true,
        )
      docRef.set(profile.toCreateMap()).await()
      Result.success(profile)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}")
      Result.failure(e)
    }

  fun observeUserProfile(uid: String): Flow<UserProfile?> =
    db.collection("users").document(uid).snapshots().map { snap ->
      if (snap.exists()) {
        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      } else null
    }

  fun observeAllUsers(uid: String): Flow<List<UserProfile>> =
    if (isBootstrappedAdmin()) {
      db.collection("users").snapshots().map {
        it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
    } else {
      db.collection("users").whereEqualTo("userId", uid).snapshots().map {
        it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
    }

  fun observeAddresses(uid: String): Flow<List<CustomerAddress>> =
    db.collection("users").document(uid).collection("addresses").snapshots().map {
      it.toObjects(CustomerAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeAppliances(uid: String): Flow<List<CustomerAppliance>> =
    db.collection("users").document(uid).collection("appliances").snapshots().map {
      it.toObjects(CustomerAppliance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeNotifications(uid: String): Flow<List<AppNotification>> =
    db.collection("users").document(uid).collection("notifications").snapshots().map { snap ->
      snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

  fun observeCustomers(uid: String): Flow<List<CustomerRecord>> {
    val query =
      if (isBootstrappedAdmin()) db.collection("customers")
      else db.collection("customers").whereArrayContains("staffUids", uid)
    return query.snapshots().map {
      it.toObjects(CustomerRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }
  }

  fun observeTechnicians(uid: String): Flow<List<TechnicianProfile>> {
    val query =
      if (isBootstrappedAdmin()) db.collection("technicians")
      else db.collection("technicians").whereArrayContains("staffUids", uid)
    return query.snapshots().map {
      it.toObjects(TechnicianProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }
  }

  fun observeAuditLogs(uid: String): Flow<List<AuditLog>> {
    val query =
      if (isBootstrappedAdmin()) db.collection("audit_logs")
      else db.collection("audit_logs").whereArrayContains("staffUids", uid)
    return query.snapshots().map { snap ->
      snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
  }

  suspend fun updateOwnProfile(
    displayName: String,
    phone: String,
    customerType: CustomerType,
    companyName: String?,
    contactPerson: String?,
    available: Boolean = true,
    technicianType: TechnicianType? = null,
    skills: List<String> = emptyList(),
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(displayName.isNotBlank()) { "Display name is required." }
      val cleanedSkills = skills.map { it.trim() }.filter { it.isNotBlank() }.take(15)
      val updates =
        mutableMapOf<String, Any>(
          "displayName" to displayName.trim().take(120),
          "phone" to phone.trim().take(40),
          "customerType" to customerType.name,
          "available" to available,
          "skills" to cleanedSkills,
          "companyName" to (companyName?.trim()?.takeIf { it.isNotBlank() }?.take(150) ?: FieldValue.delete()),
          "contactPerson" to (contactPerson?.trim()?.takeIf { it.isNotBlank() }?.take(120) ?: FieldValue.delete()),
          "technicianType" to (technicianType?.name ?: FieldValue.delete()),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      db.collection("users").document(uid).update(updates).await()

      // Sync availability if user also has a Technician directory record
      val matchingTechs = db.collection("technicians").whereEqualTo("userId", uid).get().await()
      matchingTechs.documents.forEach { doc ->
        doc.reference.update(
          mapOf(
            "available" to available,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
      Result.failure(e)
    }

  suspend fun updateUserRoleAndStatus(
    targetUserId: String,
    role: UserRole,
    active: Boolean,
  ): Result<Unit> =
    try {
      requireUserId()
      require(targetUserId.isNotBlank()) { "User ID required" }
      db.collection("users").document(targetUserId).update(
        mapOf(
          "role" to role.name,
          "active" to active,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
      Result.failure(e)
    }

  suspend fun addAddress(
    label: String,
    street: String,
    city: String,
    notes: String?,
    defaultAddress: Boolean,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(label.isNotBlank() && street.length >= 2 && city.isNotBlank()) {
        "Label, street, and city are required."
      }
      val docRef = db.collection("users").document(uid).collection("addresses").document()
      val model =
        CustomerAddress(
          userId = uid,
          label = label.trim().take(60),
          street = street.trim().take(200),
          city = city.trim().take(100),
          notes = notes?.trim()?.take(300),
          defaultAddress = defaultAddress,
        )
      docRef.set(model.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/addresses")
      Result.failure(e)
    }

  suspend fun addAppliance(
    ownerUid: String,
    category: ApplianceCategory,
    brand: String,
    modelName: String,
    serialNumber: String,
    purchaseDate: String?,
    warrantyProvider: String?,
    warrantyExpiry: String?,
    notes: String?,
  ): Result<Unit> =
    try {
      requireUserId()
      require(brand.isNotBlank() && modelName.isNotBlank() && serialNumber.isNotBlank()) {
        "Brand, model, and serial number are required."
      }
      val docRef = db.collection("users").document(ownerUid).collection("appliances").document()
      val appliance =
        CustomerAppliance(
          userId = ownerUid,
          category = category.name,
          brand = brand.trim().take(80),
          model = modelName.trim().take(80),
          serialNumber = serialNumber.trim().take(100),
          purchaseDate = purchaseDate?.trim()?.take(40),
          warrantyProvider = warrantyProvider?.trim()?.take(120),
          warrantyExpiry = warrantyExpiry?.trim()?.take(40),
          notes = notes?.trim()?.take(400),
        )
      docRef.set(appliance.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "users/$ownerUid/appliances")
      Result.failure(e)
    }

  suspend fun saveCustomerRecord(
    displayName: String,
    customerType: CustomerType,
    companyName: String?,
    contactPerson: String?,
    phone: String,
    email: String?,
    primaryAddress: String,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(displayName.isNotBlank() && phone.isNotBlank() && primaryAddress.length >= 2) {
        "Name, phone, and address are required."
      }
      val docRef = db.collection("customers").document()
      val record =
        CustomerRecord(
          displayName = displayName.trim().take(120),
          customerType = customerType.name,
          companyName = companyName?.trim()?.take(150),
          contactPerson = contactPerson?.trim()?.take(120),
          phone = phone.trim().take(40),
          email = email?.trim()?.take(200),
          primaryAddress = primaryAddress.trim().take(250),
          staffUids = listOf(uid),
        )
      docRef.set(record.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "customers")
      Result.failure(e)
    }

  suspend fun saveTechnicianProfile(
    linkedUserId: String,
    displayName: String,
    technicianType: TechnicianType,
    skills: List<String>,
    phone: String,
    available: Boolean,
    active: Boolean,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(displayName.isNotBlank()) { "Technician name is required." }
      val techUid = linkedUserId.ifBlank { "tech_${System.currentTimeMillis()}" }
      val docRef = db.collection("technicians").document()
      val tech =
        TechnicianProfile(
          userId = techUid,
          displayName = displayName.trim().take(120),
          technicianType = technicianType.name,
          skills = skills.map { it.trim() }.filter { it.isNotBlank() }.take(15),
          phone = phone.trim().take(40),
          available = available,
          active = active,
          staffUids = listOf(uid),
        )
      docRef.set(tech.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "technicians")
      Result.failure(e)
    }

  suspend fun toggleTechnicianAvailability(techId: String, available: Boolean): Result<Unit> =
    try {
      requireUserId()
      db.collection("technicians").document(techId).update(
        mapOf("available" to available, "updatedAt" to FieldValue.serverTimestamp())
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "technicians/$techId")
      Result.failure(e)
    }

  suspend fun toggleTechnicianActive(techId: String, active: Boolean): Result<Unit> =
    try {
      requireUserId()
      db.collection("technicians").document(techId).update(
        mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "technicians/$techId")
      Result.failure(e)
    }

  suspend fun sendNotification(
    targetUserId: String,
    title: String,
    message: String,
    category: NotificationCategory,
    relatedId: String? = null,
  ): Result<Unit> =
    try {
      requireUserId()
      if (targetUserId.isBlank()) return Result.success(Unit)
      val docRef = db.collection("users").document(targetUserId).collection("notifications").document()
      val payload =
        mapOf(
          "userId" to targetUserId,
          "title" to title.trim().take(120),
          "message" to message.trim().take(500),
          "category" to category.name,
          "relatedId" to relatedId?.take(128),
          "seen" to false,
          "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "users/$targetUserId/notifications")
      Result.failure(e)
    }

  suspend fun markNotificationSeen(notificationId: String): Result<Unit> =
    try {
      val uid = requireUserId()
      db.collection("users").document(uid).collection("notifications").document(notificationId)
        .update(mapOf("seen" to true))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/notifications/$notificationId")
      Result.failure(e)
    }

  suspend fun recordAuditLog(
    actorName: String,
    actorRole: UserRole,
    action: String,
    entityType: String,
    entityId: String,
    summary: String,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      val docRef = db.collection("audit_logs").document()
      val payload =
        mapOf(
          "actorUid" to uid,
          "actorName" to actorName.ifBlank { "SSMS User" }.take(120),
          "actorRole" to actorRole.name,
          "action" to action.take(80),
          "entityType" to entityType.take(60),
          "entityId" to entityId.take(128),
          "summary" to summary.take(500),
          "staffUids" to listOf(uid),
          "createdAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "audit_logs")
      Result.failure(e)
    }
}
