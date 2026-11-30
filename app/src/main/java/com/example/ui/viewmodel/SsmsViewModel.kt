package com.example.ui.viewmodel

import com.example.data.AiAndLocationRepository
import com.example.data.AuthAndProfileRepository
import com.example.data.GeoPoint
import com.example.data.InventoryAndFinanceRepository
import com.example.data.MapsGroundedAnswer
import com.example.data.OperationsRepository
import com.example.data.ServiceTriageAdvice
import com.example.domain.AppNotification
import com.example.domain.ApplianceCategory
import com.example.domain.AuditLog
import com.example.domain.CustomerAddress
import com.example.domain.CustomerAppliance
import com.example.domain.CustomerRecord
import com.example.domain.CustomerType
import com.example.domain.Expense
import com.example.domain.ExpenseCategory
import com.example.domain.InventoryTransaction
import com.example.domain.InventoryTxType
import com.example.domain.Invoice
import com.example.domain.JobPartUsage
import com.example.domain.JobStatus
import com.example.domain.JobStatusHistory
import com.example.domain.NotificationCategory
import com.example.domain.PartCategory
import com.example.domain.Payment
import com.example.domain.PaymentMethod
import com.example.domain.PaymentStatus
import com.example.domain.RequestStatus
import com.example.domain.ServiceCategory
import com.example.domain.ServiceItem
import com.example.domain.ServiceRequest
import com.example.domain.ServiceReview
import com.example.domain.SparePart
import com.example.domain.SsmsConflictChecker
import com.example.domain.SsmsFinancialCalculator
import com.example.domain.Supplier
import com.example.domain.TechnicianProfile
import com.example.domain.TechnicianType
import com.example.domain.UrgencyLevel
import com.example.domain.UserProfile
import com.example.domain.UserRole
import com.example.domain.WarrantyClaim
import com.example.domain.WarrantyClaimStatus
import com.example.domain.WorkOrderJob
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OnboardingDraft(
  val selectedRole: UserRole = UserRole.CUSTOMER,
  val customerType: CustomerType = CustomerType.RESIDENTIAL,
  val fullName: String = "",
  val phone: String = "",
  val companyName: String = "",
  val technicianType: TechnicianType = TechnicianType.EMPLOYED,
  val skillsCsv: String = "",
)

@OptIn(ExperimentalCoroutinesApi::class)
class SsmsViewModel(
  private val profileRepo: AuthAndProfileRepository,
  private val opsRepo: OperationsRepository,
  private val financeRepo: InventoryAndFinanceRepository,
  private val aiLocationRepo: AiAndLocationRepository,
  val currentUserId: String,
  private val onboardingDraft: OnboardingDraft? = null,
) : ViewModel() {

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private val _deviceLocationState = MutableStateFlow<UiState<GeoPoint?>?>(null)
  val deviceLocationState: StateFlow<UiState<GeoPoint?>?> = _deviceLocationState.asStateFlow()

  private val _geocodedPins = MutableStateFlow<Map<String, GeoPoint>>(emptyMap())
  val geocodedPins: StateFlow<Map<String, GeoPoint>> = _geocodedPins.asStateFlow()

  private val _triageState = MutableStateFlow<UiState<ServiceTriageAdvice>?>(null)
  val triageState: StateFlow<UiState<ServiceTriageAdvice>?> = _triageState.asStateFlow()

  private val _mapsGroundedState = MutableStateFlow<UiState<MapsGroundedAnswer>?>(null)
  val mapsGroundedState: StateFlow<UiState<MapsGroundedAnswer>?> = _mapsGroundedState.asStateFlow()

  val isMapsSdkConfigured: Boolean
    get() = aiLocationRepo.isMapsSdkKeyConfigured()

  private val _workspaceRoleOverride = MutableStateFlow<UserRole?>(null)
  val workspaceRoleOverride: StateFlow<UserRole?> = _workspaceRoleOverride.asStateFlow()

  private val _selectedJobId = MutableStateFlow<String?>(null)
  val selectedJobId: StateFlow<String?> = _selectedJobId.asStateFlow()

  val userProfile: StateFlow<UiState<UserProfile?>> =
    profileRepo.observeUserProfile(currentUserId)
      .asUiState(TAG, "Failed to load user profile")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  private val actualRoleFlow =
    profileRepo.observeUserProfile(currentUserId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  val services: StateFlow<UiState<List<ServiceItem>>> =
    actualRoleFlow.flatMapLatest { profile ->
      val includeInactive = profile?.roleEnum == UserRole.ADMINISTRATOR || profileRepo.isBootstrappedAdmin()
      opsRepo.observeServices(includeInactive, currentUserId)
    }
      .asUiState(TAG, "Failed to load service catalogue")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val requests: StateFlow<UiState<List<ServiceRequest>>> =
    actualRoleFlow.flatMapLatest { profile ->
      val role = if (profileRepo.isBootstrappedAdmin()) UserRole.ADMINISTRATOR else (profile?.roleEnum ?: UserRole.CUSTOMER)
      opsRepo.observeServiceRequests(role, currentUserId)
    }
      .asUiState(TAG, "Failed to load service requests")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val jobs: StateFlow<UiState<List<WorkOrderJob>>> =
    actualRoleFlow.flatMapLatest { profile ->
      val role = if (profileRepo.isBootstrappedAdmin()) UserRole.ADMINISTRATOR else (profile?.roleEnum ?: UserRole.CUSTOMER)
      opsRepo.observeJobs(role, currentUserId)
    }
      .asUiState(TAG, "Failed to load jobs")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val selectedJobHistory: StateFlow<List<JobStatusHistory>> =
    _selectedJobId.flatMapLatest { jobId ->
      if (jobId.isNullOrBlank()) flowOf(emptyList())
      else {
        val role = if (profileRepo.isBootstrappedAdmin()) UserRole.ADMINISTRATOR else (actualRoleFlow.value?.roleEnum ?: UserRole.CUSTOMER)
        opsRepo.observeJobStatusHistory(jobId, role, currentUserId)
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val selectedJobParts: StateFlow<List<JobPartUsage>> =
    _selectedJobId.flatMapLatest { jobId ->
      if (jobId.isNullOrBlank()) flowOf(emptyList())
      else {
        val role = if (profileRepo.isBootstrappedAdmin()) UserRole.ADMINISTRATOR else (actualRoleFlow.value?.roleEnum ?: UserRole.CUSTOMER)
        opsRepo.observeJobParts(jobId, role, currentUserId)
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val addresses: StateFlow<List<CustomerAddress>> =
    profileRepo.observeAddresses(currentUserId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val appliances: StateFlow<List<CustomerAppliance>> =
    profileRepo.observeAppliances(currentUserId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val notifications: StateFlow<List<AppNotification>> =
    profileRepo.observeNotifications(currentUserId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val customers: StateFlow<List<CustomerRecord>> =
    actualRoleFlow.flatMapLatest { profile ->
      val role = profile?.roleEnum ?: UserRole.CUSTOMER
      if (profileRepo.isBootstrappedAdmin() || role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT)) {
        profileRepo.observeCustomers(currentUserId)
      } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val technicians: StateFlow<List<TechnicianProfile>> =
    actualRoleFlow.flatMapLatest { profile ->
      val role = profile?.roleEnum ?: UserRole.CUSTOMER
      if (profileRepo.isBootstrappedAdmin() || role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.TECHNICIAN)) {
        profileRepo.observeTechnicians(currentUserId)
      } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val allUsers: StateFlow<List<UserProfile>> =
    actualRoleFlow.flatMapLatest { profile ->
      if (profileRepo.isBootstrappedAdmin() || profile?.roleEnum == UserRole.ADMINISTRATOR) {
        profileRepo.observeAllUsers(currentUserId)
      } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val parts: StateFlow<List<SparePart>> =
    actualRoleFlow.flatMapLatest { profile ->
      val includeInactive = profileRepo.isBootstrappedAdmin() || profile?.roleEnum == UserRole.ADMINISTRATOR
      financeRepo.observeParts(includeInactive)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val inventoryTransactions: StateFlow<List<InventoryTransaction>> =
    actualRoleFlow.flatMapLatest { profile ->
      val role = profile?.roleEnum ?: UserRole.CUSTOMER
      if (profileRepo.isBootstrappedAdmin() || role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT)) {
        financeRepo.observeInventoryTransactions(currentUserId)
      } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val suppliers: StateFlow<List<Supplier>> =
    actualRoleFlow.flatMapLatest { profile ->
      val role = profile?.roleEnum ?: UserRole.CUSTOMER
      if (profileRepo.isBootstrappedAdmin() || role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT)) {
        financeRepo.observeSuppliers(currentUserId)
      } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val invoices: StateFlow<List<Invoice>> =
    actualRoleFlow.flatMapLatest { profile ->
      val role = if (profileRepo.isBootstrappedAdmin()) UserRole.ADMINISTRATOR else (profile?.roleEnum ?: UserRole.CUSTOMER)
      financeRepo.observeInvoices(role, currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val payments: StateFlow<List<Payment>> =
    actualRoleFlow.flatMapLatest { profile ->
      val role = if (profileRepo.isBootstrappedAdmin()) UserRole.ADMINISTRATOR else (profile?.roleEnum ?: UserRole.CUSTOMER)
      financeRepo.observePayments(role, currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val expenses: StateFlow<List<Expense>> =
    actualRoleFlow.flatMapLatest { profile ->
      val role = profile?.roleEnum ?: UserRole.CUSTOMER
      if (profileRepo.isBootstrappedAdmin() || role in setOf(UserRole.ADMINISTRATOR, UserRole.ACCOUNTANT, UserRole.MANAGER)) {
        financeRepo.observeExpenses(currentUserId)
      } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val warrantyClaims: StateFlow<List<WarrantyClaim>> =
    actualRoleFlow.flatMapLatest { profile ->
      val role = if (profileRepo.isBootstrappedAdmin()) UserRole.ADMINISTRATOR else (profile?.roleEnum ?: UserRole.CUSTOMER)
      financeRepo.observeWarrantyClaims(role, currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val reviews: StateFlow<List<ServiceReview>> =
    actualRoleFlow.flatMapLatest { profile ->
      val role = if (profileRepo.isBootstrappedAdmin()) UserRole.ADMINISTRATOR else (profile?.roleEnum ?: UserRole.CUSTOMER)
      opsRepo.observeReviews(role, currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val auditLogs: StateFlow<List<AuditLog>> =
    actualRoleFlow.flatMapLatest { profile ->
      if (profileRepo.isBootstrappedAdmin() || profile?.roleEnum == UserRole.ADMINISTRATOR) {
        profileRepo.observeAuditLogs(currentUserId)
      } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  init {
    viewModelScope.launch {
      val draft = onboardingDraft
      val skills = draft?.skillsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
      val result = profileRepo.ensureCurrentUserProfile(
        onboardingDisplayName = draft?.fullName,
        onboardingPhone = draft?.phone,
        onboardingCustomerType = draft?.customerType ?: CustomerType.RESIDENTIAL,
        onboardingCompanyName = draft?.companyName,
        onboardingTechType = if (draft?.selectedRole == UserRole.TECHNICIAN) draft.technicianType else null,
        onboardingSkills = skills,
      )
      result.onSuccess { prof ->
        val isAdminAccount = prof.roleEnum == UserRole.ADMINISTRATOR || profileRepo.isBootstrappedAdmin()
        if (isAdminAccount) {
          financeRepo.seedInitialCatalogueAndParts()
          if (draft != null && draft.selectedRole != UserRole.ADMINISTRATOR) {
            _workspaceRoleOverride.value = draft.selectedRole
          }
        } else if (draft != null && draft.selectedRole != prof.roleEnum) {
          _feedbackMessage.value =
            "Signed in as ${prof.roleEnum.label}. An Administrator can upgrade your account to ${draft.selectedRole.label}."
        }
      }.onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Failed to initialize profile"
      }
    }
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun setWorkspaceRoleOverride(role: UserRole?) {
    val actual = actualRoleFlow.value?.roleEnum ?: UserRole.CUSTOMER
    if (actual == UserRole.ADMINISTRATOR || profileRepo.isBootstrappedAdmin()) {
      _workspaceRoleOverride.value = role
    }
  }

  fun selectJob(jobId: String?) {
    _selectedJobId.value = jobId
  }

  fun effectiveRole(profile: UserProfile?): UserRole {
    val actual = if (profileRepo.isBootstrappedAdmin()) UserRole.ADMINISTRATOR else (profile?.roleEnum ?: UserRole.CUSTOMER)
    return if (actual == UserRole.ADMINISTRATOR) (_workspaceRoleOverride.value ?: actual) else actual
  }

  fun canSwitchWorkspaces(profile: UserProfile?): Boolean =
    profileRepo.isBootstrappedAdmin() || profile?.roleEnum == UserRole.ADMINISTRATOR

  private fun actorName(): String = actualRoleFlow.value?.displayName?.ifBlank { "SSMS User" } ?: "SSMS User"
  private fun actorRole(): UserRole = effectiveRole(actualRoleFlow.value)

  fun seedStarterData() = viewModelScope.launch {
    financeRepo.seedInitialCatalogueAndParts()
      .onSuccess { count ->
        _feedbackMessage.value = if (count > 0) "Loaded $count starter catalogue, part, and technician records." else "Starter data already loaded."
      }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to seed starter data" }
  }

  fun updateProfile(
    displayName: String,
    phone: String,
    customerType: CustomerType,
    companyName: String?,
    contactPerson: String?,
    available: Boolean = true,
    technicianType: TechnicianType? = null,
    skillsCsv: String = "",
  ) = viewModelScope.launch {
    val parsedSkills = skillsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
    profileRepo.updateOwnProfile(
      displayName = displayName,
      phone = phone,
      customerType = customerType,
      companyName = companyName,
      contactPerson = contactPerson,
      available = available,
      technicianType = technicianType,
      skills = parsedSkills,
    )
      .onSuccess {
        profileRepo.recordAuditLog(actorName(), actorRole(), "UPDATE_PROFILE", "USER", currentUserId, "Updated profile details")
        _feedbackMessage.value = "Profile updated."
      }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Update failed" }
  }

  fun updateUserRole(targetUid: String, role: UserRole, active: Boolean) = viewModelScope.launch {
    profileRepo.updateUserRoleAndStatus(targetUid, role, active)
      .onSuccess {
        profileRepo.recordAuditLog(actorName(), actorRole(), "UPDATE_ROLE", "USER", targetUid, "Set role to ${role.label}, active=$active")
        _feedbackMessage.value = "User role updated to ${role.label}."
      }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to update role" }
  }

  fun addAddress(label: String, street: String, city: String, notes: String?, defaultAddress: Boolean) = viewModelScope.launch {
    profileRepo.addAddress(label, street, city, notes, defaultAddress)
      .onSuccess { _feedbackMessage.value = "Address saved." }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to save address" }
  }

  fun addAppliance(
    category: ApplianceCategory,
    brand: String,
    modelName: String,
    serialNumber: String,
    purchaseDate: String?,
    warrantyProvider: String?,
    warrantyExpiry: String?,
    notes: String?,
  ) = viewModelScope.launch {
    profileRepo.addAppliance(currentUserId, category, brand, modelName, serialNumber, purchaseDate, warrantyProvider, warrantyExpiry, notes)
      .onSuccess { _feedbackMessage.value = "Appliance registered." }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to save appliance" }
  }

  fun saveCustomerRecord(
    displayName: String,
    customerType: CustomerType,
    companyName: String?,
    contactPerson: String?,
    phone: String,
    email: String?,
    primaryAddress: String,
  ) = viewModelScope.launch {
    profileRepo.saveCustomerRecord(displayName, customerType, companyName, contactPerson, phone, email, primaryAddress)
      .onSuccess {
        profileRepo.recordAuditLog(actorName(), actorRole(), "CREATE_CUSTOMER", "CUSTOMER", currentUserId, "Created customer $displayName (${customerType.label})")
        _feedbackMessage.value = "Customer record saved."
      }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to save customer" }
  }

  fun saveTechnician(
    linkedUserId: String,
    displayName: String,
    technicianType: TechnicianType,
    skillsCsv: String,
    phone: String,
  ) = viewModelScope.launch {
    val skills = skillsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
    profileRepo.saveTechnicianProfile(linkedUserId, displayName, technicianType, skills, phone, available = true, active = true)
      .onSuccess {
        profileRepo.recordAuditLog(actorName(), actorRole(), "CREATE_TECHNICIAN", "TECHNICIAN", currentUserId, "Registered ${technicianType.label} technician $displayName")
        _feedbackMessage.value = "Technician added."
      }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to add technician" }
  }

  fun toggleTechnicianAvailable(tech: TechnicianProfile) = viewModelScope.launch {
    profileRepo.toggleTechnicianAvailability(tech.id, !tech.available)
      .onSuccess { _feedbackMessage.value = "${tech.displayName} marked ${if (!tech.available) "Available" else "Busy"}." }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Update failed" }
  }

  fun toggleTechnicianActive(tech: TechnicianProfile) = viewModelScope.launch {
    profileRepo.toggleTechnicianActive(tech.id, !tech.active)
      .onSuccess { _feedbackMessage.value = "${tech.displayName} ${if (!tech.active) "activated" else "deactivated"}." }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Update failed" }
  }

  fun createServiceItem(
    category: ServiceCategory,
    name: String,
    description: String,
    baseFee: Double,
    durationMins: Long,
  ) = viewModelScope.launch {
    opsRepo.createServiceItem(category, name, description, baseFee, durationMins, true)
      .onSuccess { _feedbackMessage.value = "Service added to catalogue." }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to create service" }
  }

  fun toggleServiceActive(service: ServiceItem) = viewModelScope.launch {
    opsRepo.toggleServiceActive(service.id, !service.active)
      .onSuccess { _feedbackMessage.value = "${service.name} is now ${if (!service.active) "Active" else "Inactive"}." }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Update failed" }
  }

  fun submitBooking(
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
  ) = viewModelScope.launch {
    opsRepo.submitServiceRequest(
      customerId = customerId,
      customerName = customerName,
      customerType = customerType,
      service = service,
      applianceId = applianceId,
      applianceSummary = applianceSummary,
      plumbingLocation = plumbingLocation,
      plumbingFixtureType = plumbingFixtureType,
      urgency = urgency,
      description = description,
      serviceAddress = serviceAddress,
      preferredSlot = preferredSlot,
    ).onSuccess { req ->
      profileRepo.sendNotification(
        customerId,
        "Request ${req.referenceCode} Received",
        "Your ${req.serviceName} request is logged for $preferredSlot.",
        NotificationCategory.REQUEST,
        req.id,
      )
      profileRepo.recordAuditLog(actorName(), actorRole(), "CREATE_REQUEST", "SERVICE_REQUEST", req.id, "Submitted ${req.referenceCode} for ${req.serviceName}")
      _feedbackMessage.value = "Booking submitted (${req.referenceCode})."
    }.onFailure { _feedbackMessage.value = it.localizedMessage ?: "Booking failed" }
  }

  fun reviewRequest(request: ServiceRequest, newStatus: RequestStatus, notes: String) = viewModelScope.launch {
    opsRepo.reviewServiceRequest(request, newStatus, notes)
      .onSuccess {
        profileRepo.sendNotification(
          request.customerId,
          "Request ${request.referenceCode}: ${newStatus.label}",
          notes.ifBlank { "Your service request status is now ${newStatus.label}." },
          NotificationCategory.REQUEST,
          request.id,
        )
        profileRepo.recordAuditLog(actorName(), actorRole(), "REVIEW_REQUEST", "SERVICE_REQUEST", request.id, "${request.referenceCode} -> ${newStatus.label}")
        _feedbackMessage.value = "Request ${request.referenceCode} marked ${newStatus.label}."
      }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Review update failed" }
  }

  fun checkSchedulingConflicts(techUids: List<String>, slot: String, excludeJobId: String? = null): List<WorkOrderJob> {
    val currentJobs = (jobs.value as? UiState.Success)?.data ?: emptyList()
    return SsmsConflictChecker.findSchedulingConflicts(techUids, slot, currentJobs, excludeJobId)
  }

  fun convertToJob(
    request: ServiceRequest,
    customerPhone: String,
    scheduledSlot: String,
    laborCost: Double,
    selectedTechs: List<TechnicianProfile>,
  ) = viewModelScope.launch {
    val activeTechs = selectedTechs.filter { it.active }
    opsRepo.convertRequestToJob(
      request = request,
      customerPhone = customerPhone,
      scheduledSlot = scheduledSlot,
      laborCost = laborCost,
      assignedTechUids = activeTechs.map { it.userId },
      assignedTechNames = activeTechs.map { it.displayName },
      actorName = actorName(),
    ).onSuccess { job ->
      profileRepo.sendNotification(
        request.customerId,
        "Work Order ${job.referenceCode} Created",
        "Scheduled for ${job.scheduledSlot}.",
        NotificationCategory.JOB,
        job.id,
      )
      activeTechs.forEach { tech ->
        profileRepo.sendNotification(
          tech.userId,
          "New Assignment: ${job.referenceCode}",
          "${job.serviceName} at ${job.serviceAddress} (${job.scheduledSlot})",
          NotificationCategory.JOB,
          job.id,
        )
      }
      profileRepo.recordAuditLog(actorName(), actorRole(), "CREATE_JOB", "JOB", job.id, "Converted ${request.referenceCode} to ${job.referenceCode}")
      _feedbackMessage.value = "Work order ${job.referenceCode} created."
    }.onFailure { _feedbackMessage.value = it.localizedMessage ?: "Conversion failed" }
  }

  fun assignJobTechnicians(job: WorkOrderJob, selectedTechs: List<TechnicianProfile>, slot: String) = viewModelScope.launch {
    val activeTechs = selectedTechs.filter { it.active }
    opsRepo.assignTechniciansToJob(
      job = job,
      technicianUids = activeTechs.map { it.userId },
      technicianNames = activeTechs.map { it.displayName },
      scheduledSlot = slot,
      actorName = actorName(),
    ).onSuccess {
      activeTechs.forEach { tech ->
        profileRepo.sendNotification(
          tech.userId,
          "Assigned Job ${job.referenceCode}",
          "${job.serviceName} scheduled for $slot",
          NotificationCategory.JOB,
          job.id,
        )
      }
      profileRepo.recordAuditLog(actorName(), actorRole(), "ASSIGN_JOB", "JOB", job.id, "Assigned ${job.referenceCode} to ${activeTechs.joinToString { it.displayName }}")
      _feedbackMessage.value = "Technicians assigned to ${job.referenceCode}."
    }.onFailure { _feedbackMessage.value = it.localizedMessage ?: "Assignment failed" }
  }

  fun updateJobExecution(
    job: WorkOrderJob,
    newStatus: JobStatus,
    acknowledge: Boolean,
    diagnosisNotes: String,
    workPerformed: String,
    holdReason: String,
    completionSummary: String,
    attachments: List<String>,
  ) = viewModelScope.launch {
    opsRepo.updateJobExecution(
      job = job,
      newStatus = newStatus,
      acknowledgeAssignment = acknowledge,
      diagnosisNotes = diagnosisNotes,
      workPerformed = workPerformed,
      holdReason = holdReason,
      completionSummary = completionSummary,
      attachmentLabels = attachments,
      actorName = actorName(),
    ).onSuccess {
      if (newStatus != job.statusEnum) {
        profileRepo.sendNotification(
          job.customerId,
          "Job ${job.referenceCode}: ${newStatus.label}",
          completionSummary.ifBlank { "Your service job status updated to ${newStatus.label}." },
          NotificationCategory.JOB,
          job.id,
        )
        profileRepo.recordAuditLog(actorName(), actorRole(), "UPDATE_JOB_STATUS", "JOB", job.id, "${job.referenceCode} -> ${newStatus.label}")
      }
      _feedbackMessage.value = "Job ${job.referenceCode} updated."
    }.onFailure { _feedbackMessage.value = it.localizedMessage ?: "Job update failed" }
  }

  fun consumePartOnJob(job: WorkOrderJob, part: SparePart, quantity: Long) = viewModelScope.launch {
    financeRepo.recordJobPartUsageTransaction(job, part.id, quantity)
      .onSuccess {
        profileRepo.recordAuditLog(actorName(), actorRole(), "USE_PART", "PART", part.id, "Used $quantity x ${part.name} on ${job.referenceCode}")
        _feedbackMessage.value = "Recorded $quantity x ${part.name} on ${job.referenceCode}."
      }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Stock deduction failed" }
  }

  fun createPart(
    sku: String,
    name: String,
    description: String,
    category: PartCategory,
    qty: Long,
    minStock: Long,
    cost: Double,
    price: Double,
    supplier: Supplier?,
  ) = viewModelScope.launch {
    financeRepo.createPart(sku, name, description, category, qty, minStock, cost, price, supplier?.id, supplier?.name)
      .onSuccess { _feedbackMessage.value = "Part $name added to inventory." }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to add part" }
  }

  fun adjustStock(part: SparePart, delta: Long, txType: InventoryTxType, note: String) = viewModelScope.launch {
    financeRepo.adjustStockTransaction(part.id, delta, txType, note)
      .onSuccess { _feedbackMessage.value = "Stock updated for ${part.name}." }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Stock adjustment failed" }
  }

  fun createSupplier(name: String, contact: String, phone: String, email: String, category: String) = viewModelScope.launch {
    financeRepo.createSupplier(name, contact, phone, email, category)
      .onSuccess { _feedbackMessage.value = "Supplier $name registered." }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to add supplier" }
  }

  fun issueInvoice(job: WorkOrderJob, taxRate: Double, discount: Double) = viewModelScope.launch {
    financeRepo.createInvoiceForJob(job, taxRate, discount, issueImmediately = true)
      .onSuccess { inv ->
        profileRepo.sendNotification(
          job.customerId,
          "Invoice ${inv.referenceCode} Issued",
          "Total due: ${SsmsFinancialCalculator.formatCurrency(inv.totalAmount)} for ${job.referenceCode}.",
          NotificationCategory.INVOICE,
          inv.id,
        )
        profileRepo.recordAuditLog(actorName(), actorRole(), "ISSUE_INVOICE", "INVOICE", inv.id, "Issued ${inv.referenceCode} (${SsmsFinancialCalculator.formatCurrency(inv.totalAmount)})")
        _feedbackMessage.value = "Invoice ${inv.referenceCode} issued."
      }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to issue invoice" }
  }

  fun recordPayment(invoice: Invoice, amount: Double, method: PaymentMethod, reference: String, note: String?) = viewModelScope.launch {
    val isAccountantActor = actorRole() in setOf(UserRole.ACCOUNTANT, UserRole.ADMINISTRATOR)
    financeRepo.recordPayment(invoice, amount, method, reference, note, isAccountantActor)
      .onSuccess { status ->
        profileRepo.recordAuditLog(actorName(), actorRole(), "RECORD_PAYMENT", "INVOICE", invoice.id, "${method.label} payment ${SsmsFinancialCalculator.formatCurrency(amount)} (${status.label})")
        _feedbackMessage.value =
          if (status == PaymentStatus.CONFIRMED) "Payment confirmed & balance updated."
          else "Payment logged as ${status.label} awaiting accountant verification."
      }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Payment failed" }
  }

  fun verifyPayment(payment: Payment, approve: Boolean) = viewModelScope.launch {
    financeRepo.verifyPendingPayment(payment, approve)
      .onSuccess {
        profileRepo.sendNotification(
          payment.customerId,
          "Payment ${if (approve) "Confirmed" else "Declined"}",
          "Payment ${payment.transactionReference} (${SsmsFinancialCalculator.formatCurrency(payment.amount)}) for ${payment.invoiceReference}.",
          NotificationCategory.PAYMENT,
          payment.invoiceId,
        )
        profileRepo.recordAuditLog(actorName(), actorRole(), "VERIFY_PAYMENT", "PAYMENT", payment.id, "${payment.transactionReference} -> ${if (approve) "CONFIRMED" else "FAILED"}")
        _feedbackMessage.value = if (approve) "Payment verified & invoice updated." else "Payment marked Failed."
      }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Verification failed" }
  }

  fun recordExpense(category: ExpenseCategory, amount: Double, date: String, description: String, receiptRef: String?) = viewModelScope.launch {
    financeRepo.recordExpense(category, amount, date, description, receiptRef)
      .onSuccess {
        profileRepo.recordAuditLog(actorName(), actorRole(), "RECORD_EXPENSE", "EXPENSE", currentUserId, "${category.label}: ${SsmsFinancialCalculator.formatCurrency(amount)}")
        _feedbackMessage.value = "Expense recorded."
      }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to record expense" }
  }

  fun createWarrantyClaim(job: WorkOrderJob, provider: String, details: String, amount: Double) = viewModelScope.launch {
    financeRepo.createWarrantyClaim(job, provider, details, amount)
      .onSuccess { _feedbackMessage.value = "Warranty claim submitted." }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to create claim" }
  }

  fun updateWarrantyStatus(claim: WarrantyClaim, status: WarrantyClaimStatus, approvedAmount: Double) = viewModelScope.launch {
    financeRepo.updateWarrantyClaimStatus(claim.id, status, approvedAmount)
      .onSuccess { _feedbackMessage.value = "Claim ${claim.referenceCode} updated to ${status.label}." }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to update claim" }
  }

  fun submitReview(job: WorkOrderJob, rating: Long, comment: String) = viewModelScope.launch {
    opsRepo.submitCustomerReview(job, rating, comment, actorName())
      .onSuccess { _feedbackMessage.value = "Thank you for your feedback!" }
      .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to submit review" }
  }

  fun markNotificationSeen(notificationId: String) = viewModelScope.launch {
    profileRepo.markNotificationSeen(notificationId)
  }

  fun refreshDeviceLocation() = viewModelScope.launch {
    _deviceLocationState.value = UiState.Loading
    aiLocationRepo.getCurrentDeviceLocation()
      .onSuccess { pt ->
        _deviceLocationState.value = UiState.Success(pt)
        _feedbackMessage.value = "Device location updated."
      }
      .onFailure { err ->
        _deviceLocationState.value = UiState.Error(err.localizedMessage ?: "Location unavailable.")
      }
  }

  fun geocodeAddressesForMap(items: List<Pair<String, String>>) = viewModelScope.launch {
    val existing = _geocodedPins.value
    val pending = items.filter { (key, addr) -> addr.isNotBlank() && !existing.containsKey(key) }
    if (pending.isEmpty()) return@launch
    val updated = existing.toMutableMap()
    pending.take(15).forEach { (key, addr) ->
      aiLocationRepo.geocodeAddress(addr, key)?.let { pt ->
        updated[key] = pt
      }
    }
    _geocodedPins.value = updated
  }

  fun runServiceTriage(
    category: ServiceCategory,
    symptomDescription: String,
    applianceSummary: String?,
  ) = viewModelScope.launch {
    _triageState.value = UiState.Loading
    aiLocationRepo.analyzeServiceIssue(
      role = actorRole(),
      category = category,
      symptomDescription = symptomDescription,
      applianceSummary = applianceSummary,
    )
      .onSuccess { advice -> _triageState.value = UiState.Success(advice) }
      .onFailure { err ->
        _triageState.value = UiState.Error(err.localizedMessage ?: "Diagnostic request failed.")
      }
  }

  fun runMapsGroundedQuery(
    query: String,
    anchorAddress: String?,
    useDeviceLocation: Boolean,
  ) = viewModelScope.launch {
    _mapsGroundedState.value = UiState.Loading
    val anchorPoint =
      when {
        useDeviceLocation -> {
          val current = (_deviceLocationState.value as? UiState.Success)?.data
          current ?: aiLocationRepo.getCurrentDeviceLocation().getOrNull()?.also {
            _deviceLocationState.value = UiState.Success(it)
          }
        }
        !anchorAddress.isNullOrBlank() -> {
          _geocodedPins.value[anchorAddress] ?: aiLocationRepo.geocodeAddress(anchorAddress, anchorAddress)
        }
        else -> null
      }

    aiLocationRepo.askMapsGroundedAssistant(
      query = query,
      role = actorRole(),
      anchorPoint = anchorPoint,
      anchorAddressHint = anchorAddress,
    )
      .onSuccess { answer -> _mapsGroundedState.value = UiState.Success(answer) }
      .onFailure { err ->
        _mapsGroundedState.value = UiState.Error(err.localizedMessage ?: "Maps-grounded search failed.")
      }
  }

  fun clearAiStates() {
    _triageState.value = null
    _mapsGroundedState.value = null
  }

  private companion object {
    const val TAG = "SsmsVM"
  }
}
