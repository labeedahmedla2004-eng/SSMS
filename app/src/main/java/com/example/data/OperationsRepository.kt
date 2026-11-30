package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.CustomerType
import com.example.domain.JobPartUsage
import com.example.domain.JobStatus
import com.example.domain.JobStatusHistory
import com.example.domain.RequestStatus
import com.example.domain.ServiceCategory
import com.example.domain.ServiceItem
import com.example.domain.ServiceRequest
import com.example.domain.ServiceReview
import com.example.domain.SsmsReferenceGenerator
import com.example.domain.SsmsStateMachine
import com.example.domain.UrgencyLevel
import com.example.domain.UserRole
import com.example.domain.WorkOrderJob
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

class OperationsRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun isBootstrappedAdmin(): Boolean {
    val user = auth.currentUser ?: return false
    return user.email == "labeedahmedla2004@gmail.com" && user.isEmailVerified
  }

  fun observeServices(includeInactive: Boolean, uid: String): Flow<List<ServiceItem>> {
    val query =
      when {
        includeInactive && isBootstrappedAdmin() -> db.collection("services")
        includeInactive -> db.collection("services").whereArrayContains("staffUids", uid)
        else -> db.collection("services").whereEqualTo("active", true)
      }
    return query.snapshots().map { snap ->
      snap.toObjects(ServiceItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedBy { it.name }
    }
  }

  fun observeServiceRequests(role: UserRole, uid: String): Flow<List<ServiceRequest>> {
    val query =
      when {
        isBootstrappedAdmin() -> db.collection("service_requests")
        role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT) ->
          db.collection("service_requests").whereArrayContains("staffUids", uid)
        else -> db.collection("service_requests").whereEqualTo("customerId", uid)
      }
    return query.snapshots().map { snap ->
      snap.toObjects(ServiceRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
  }

  fun observeJobs(role: UserRole, uid: String): Flow<List<WorkOrderJob>> {
    val query =
      when {
        isBootstrappedAdmin() -> db.collection("jobs")
        role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT) ->
          db.collection("jobs").whereArrayContains("staffUids", uid)
        role == UserRole.TECHNICIAN ->
          db.collection("jobs").whereArrayContains("assignedTechnicianUids", uid)
        else -> db.collection("jobs").whereEqualTo("customerId", uid)
      }
    return query.snapshots().map { snap ->
      snap.toObjects(WorkOrderJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
  }

  fun observeJobStatusHistory(jobId: String, role: UserRole, uid: String): Flow<List<JobStatusHistory>> {
    val col = db.collection("jobs").document(jobId).collection("status_history")
    val query =
      when {
        isBootstrappedAdmin() -> col
        role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT) ->
          col.whereArrayContains("staffUids", uid)
        role == UserRole.TECHNICIAN -> col.whereArrayContains("assignedTechnicianUids", uid)
        else -> col.whereEqualTo("customerId", uid)
      }
    return query.snapshots().map { snap ->
      snap.toObjects(JobStatusHistory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
  }

  fun observeJobParts(jobId: String, role: UserRole, uid: String): Flow<List<JobPartUsage>> {
    val col = db.collection("jobs").document(jobId).collection("job_parts")
    val query =
      when {
        isBootstrappedAdmin() -> col
        role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT) ->
          col.whereArrayContains("staffUids", uid)
        role == UserRole.TECHNICIAN -> col.whereArrayContains("assignedTechnicianUids", uid)
        else -> col.whereEqualTo("customerId", uid)
      }
    return query.snapshots().map { snap ->
      snap.toObjects(JobPartUsage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
  }

  fun observeReviews(role: UserRole, uid: String): Flow<List<ServiceReview>> {
    val query =
      when {
        isBootstrappedAdmin() -> db.collection("reviews")
        role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT) ->
          db.collection("reviews").whereArrayContains("staffUids", uid)
        else -> db.collection("reviews").whereEqualTo("customerId", uid)
      }
    return query.snapshots().map { snap ->
      snap.toObjects(ServiceReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
  }

  suspend fun createServiceItem(
    category: ServiceCategory,
    name: String,
    description: String,
    baseFee: Double,
    estimatedDurationMins: Long,
    active: Boolean,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(name.trim().length >= 2 && description.isNotBlank() && baseFee >= 0 && estimatedDurationMins > 0) {
        "Invalid service catalogue fields."
      }
      val docRef = db.collection("services").document()
      val item =
        ServiceItem(
          category = category.name,
          name = name.trim().take(120),
          description = description.trim().take(500),
          baseFee = baseFee,
          estimatedDurationMins = estimatedDurationMins,
          active = active,
          staffUids = listOf(uid),
        )
      docRef.set(item.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "services")
      Result.failure(e)
    }

  suspend fun toggleServiceActive(serviceId: String, active: Boolean): Result<Unit> =
    try {
      requireUserId()
      db.collection("services").document(serviceId).update(
        mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "services/$serviceId")
      Result.failure(e)
    }

  suspend fun submitServiceRequest(
    customerId: String,
    customerName: String,
    customerType: CustomerType,
    service: ServiceItem,
    applianceId: String?,
    applianceSummary: String?,
    plumbingLocation: String?,
    plumbingFixtureType: String?,
    urgency: UrgencyLevel,
    description: String,
    serviceAddress: String,
    preferredSlot: String,
  ): Result<ServiceRequest> =
    try {
      val uid = requireUserId()
      require(service.active || isBootstrappedAdmin()) { "Inactive services cannot be booked (FR-03.5)." }
      require(description.trim().length >= 3 && serviceAddress.trim().length >= 3 && preferredSlot.trim().length >= 3) {
        "Description, service address, and preferred appointment slot are required."
      }
      val docRef = db.collection("service_requests").document()
      val refCode = SsmsReferenceGenerator.nextCode("SR")
      val req =
        ServiceRequest(
          id = docRef.id,
          referenceCode = refCode,
          customerId = customerId,
          customerName = customerName.trim().take(120),
          customerType = customerType.name,
          serviceCategory = service.category,
          serviceId = service.id,
          serviceName = service.name,
          applianceId = applianceId?.takeIf { it.isNotBlank() },
          applianceSummary = applianceSummary?.takeIf { it.isNotBlank() },
          plumbingLocation = plumbingLocation?.trim()?.takeIf { it.isNotBlank() },
          plumbingFixtureType = plumbingFixtureType?.trim()?.takeIf { it.isNotBlank() },
          urgency = urgency.name,
          description = description.trim().take(1000),
          serviceAddress = serviceAddress.trim().take(250),
          preferredSlot = preferredSlot.trim().take(80),
          status = RequestStatus.NEW.name,
          createdByUid = uid,
          staffUids = (service.staffUids + uid).distinct().take(20),
        )
      docRef.set(req.toCreateMap()).await()
      Result.success(req)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "service_requests")
      Result.failure(e)
    }

  suspend fun reviewServiceRequest(
    request: ServiceRequest,
    newStatus: RequestStatus,
    reviewNotes: String,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      check(SsmsStateMachine.canTransitionRequest(request.statusEnum, newStatus)) {
        "Invalid request transition from ${request.statusEnum.label} to ${newStatus.label}."
      }
      val updatedStaff = (request.staffUids + uid).distinct().take(20)
      db.collection("service_requests").document(request.id).update(
        mapOf(
          "status" to newStatus.name,
          "reviewNotes" to reviewNotes.trim().take(500),
          "staffUids" to updatedStaff,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "service_requests/${request.id}")
      Result.failure(e)
    }

  suspend fun convertRequestToJob(
    request: ServiceRequest,
    customerPhone: String,
    scheduledSlot: String,
    laborCost: Double,
    assignedTechUids: List<String>,
    assignedTechNames: List<String>,
    actorName: String,
  ): Result<WorkOrderJob> =
    try {
      val uid = requireUserId()
      check(request.statusEnum == RequestStatus.APPROVED) {
        "BR-03: Only an Approved request can be converted into a work order."
      }
      val jobRef = db.collection("jobs").document()
      val initialStatus =
        if (assignedTechUids.isNotEmpty()) JobStatus.SCHEDULED else JobStatus.NEW
      val staffList = (request.staffUids + uid).distinct().take(20)
      val job =
        WorkOrderJob(
          id = jobRef.id,
          referenceCode = SsmsReferenceGenerator.nextCode("JOB"),
          requestId = request.id,
          customerId = request.customerId,
          customerName = request.customerName,
          customerPhone = customerPhone.trim().take(40),
          serviceCategory = request.serviceCategory,
          serviceName = request.serviceName,
          serviceAddress = request.serviceAddress,
          applianceId = request.applianceId,
          applianceSummary = request.applianceSummary,
          description = request.description,
          scheduledSlot = scheduledSlot.ifBlank { request.preferredSlot }.take(80),
          status = initialStatus.name,
          assignedTechnicianUids = assignedTechUids.take(10),
          assignedTechnicianNames = assignedTechNames.take(10),
          assignmentAcknowledged = false,
          laborCost = laborCost.coerceAtLeast(0.0),
          partsTotalCost = 0.0,
          attachmentLabels = emptyList(),
          staffUids = staffList,
        )

      val historyRef = jobRef.collection("status_history").document()
      val reqRef = db.collection("service_requests").document(request.id)

      db.runBatch { batch ->
        batch.set(jobRef, job.toCreateMap())
        batch.set(
          historyRef,
          mapOf(
            "fromStatus" to "",
            "toStatus" to initialStatus.name,
            "actorUid" to uid,
            "actorName" to actorName.ifBlank { "Manager" }.take(120),
            "note" to "Converted from ${request.referenceCode}",
            "customerId" to request.customerId,
            "assignedTechnicianUids" to assignedTechUids.take(10),
            "staffUids" to staffList,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        batch.update(
          reqRef,
          mapOf(
            "status" to RequestStatus.CONVERTED_TO_JOB.name,
            "linkedJobId" to jobRef.id,
            "staffUids" to staffList,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()

      Result.success(job)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "jobs")
      Result.failure(e)
    }

  suspend fun assignTechniciansToJob(
    job: WorkOrderJob,
    technicianUids: List<String>,
    technicianNames: List<String>,
    scheduledSlot: String,
    actorName: String,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(technicianUids.isNotEmpty()) { "Select at least one active technician." }
      val newStatus = if (scheduledSlot.isNotBlank()) JobStatus.SCHEDULED else JobStatus.ASSIGNED
      val jobRef = db.collection("jobs").document(job.id)
      val histRef = jobRef.collection("status_history").document()
      val staffList = (job.staffUids + uid).distinct().take(20)
      db.runBatch { batch ->
        batch.update(
          jobRef,
          mapOf(
            "assignedTechnicianUids" to technicianUids.take(10),
            "assignedTechnicianNames" to technicianNames.take(10),
            "assignmentAcknowledged" to false,
            "scheduledSlot" to scheduledSlot.ifBlank { job.scheduledSlot }.take(80),
            "status" to newStatus.name,
            "staffUids" to staffList,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        batch.set(
          histRef,
          mapOf(
            "fromStatus" to job.status,
            "toStatus" to newStatus.name,
            "actorUid" to uid,
            "actorName" to actorName.ifBlank { "Manager" }.take(120),
            "note" to "Assigned to ${technicianNames.joinToString(", ")}",
            "customerId" to job.customerId,
            "assignedTechnicianUids" to technicianUids.take(10),
            "staffUids" to staffList,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "jobs/${job.id}")
      Result.failure(e)
    }

  suspend fun updateJobExecution(
    job: WorkOrderJob,
    newStatus: JobStatus,
    acknowledgeAssignment: Boolean,
    diagnosisNotes: String,
    workPerformed: String,
    holdReason: String,
    completionSummary: String,
    attachmentLabels: List<String>,
    actorName: String,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      val candidate =
        job.copy(
          diagnosisNotes = diagnosisNotes.trim().ifBlank { null },
          workPerformed = workPerformed.trim().ifBlank { null },
          holdReason = holdReason.trim().ifBlank { null },
          completionSummary = completionSummary.trim().ifBlank { null },
        )
      if (newStatus != job.statusEnum) {
        val check = SsmsStateMachine.validateJobTransition(candidate, newStatus)
        if (check.isFailure) return check
      }
      val jobRef = db.collection("jobs").document(job.id)
      val updates =
        mutableMapOf<String, Any>(
          "status" to newStatus.name,
          "assignmentAcknowledged" to acknowledgeAssignment,
          "attachmentLabels" to attachmentLabels.take(15),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (diagnosisNotes.isNotBlank()) updates["diagnosisNotes"] = diagnosisNotes.trim().take(1000)
      if (workPerformed.isNotBlank()) updates["workPerformed"] = workPerformed.trim().take(1000)
      if (holdReason.isNotBlank()) updates["holdReason"] = holdReason.trim().take(500)
      if (completionSummary.isNotBlank()) updates["completionSummary"] = completionSummary.trim().take(1000)

      db.runBatch { batch ->
        batch.update(jobRef, updates)
        if (newStatus != job.statusEnum) {
          val histRef = jobRef.collection("status_history").document()
          batch.set(
            histRef,
            mapOf(
              "fromStatus" to job.status,
              "toStatus" to newStatus.name,
              "actorUid" to uid,
              "actorName" to actorName.ifBlank { "Technician" }.take(120),
              "note" to (holdReason.ifBlank { completionSummary.ifBlank { "Status updated to ${newStatus.label}" } }).take(500),
              "customerId" to job.customerId,
              "assignedTechnicianUids" to job.assignedTechnicianUids,
              "staffUids" to job.staffUids,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "jobs/${job.id}")
      Result.failure(e)
    }

  suspend fun submitCustomerReview(
    job: WorkOrderJob,
    rating: Long,
    comment: String,
    customerName: String,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(rating in 1L..5L) { "Rating must be between 1 and 5." }
      val docRef = db.collection("reviews").document()
      val payload =
        mapOf(
          "jobId" to job.id,
          "jobReference" to job.referenceCode,
          "customerId" to uid,
          "customerName" to customerName.ifBlank { job.customerName }.take(120),
          "rating" to rating,
          "comment" to comment.trim().take(1000),
          "technicianNames" to job.assignedTechnicianNames.take(10),
          "staffUids" to job.staffUids.take(20),
          "createdAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "reviews")
      Result.failure(e)
    }
}
