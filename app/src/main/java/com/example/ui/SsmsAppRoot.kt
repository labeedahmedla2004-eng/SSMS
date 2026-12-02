package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiAndLocationRepository
import com.example.data.AuthAndProfileRepository
import com.example.data.InventoryAndFinanceRepository
import com.example.data.OperationsRepository
import com.example.domain.InvoiceStatus
import com.example.domain.JobStatus
import com.example.domain.PaymentStatus
import com.example.domain.RequestStatus
import com.example.domain.UserRole
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.AiAndMapsScreen
import com.example.ui.screens.BookingAndRequestsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DirectoryAndSettingsScreen
import com.example.ui.screens.InventoryAndFinanceScreen
import com.example.ui.screens.JobsAndExecutionScreen
import com.example.ui.viewmodel.OnboardingDraft
import com.example.ui.viewmodel.SsmsViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

private enum class SsmsDestination {
  DASHBOARD,
  BOOKINGS,
  JOBS,
  FINANCE,
  DIRECTORY,
  ASSISTANT,
}

private data class RoleNavItem(
  val destination: SsmsDestination,
  val label: String,
  val icon: ImageVector,
  val testTag: String,
  val badgeCount: Int = 0,
)

private fun navigationItemsForRole(
  role: UserRole,
  pendingRequests: Int,
  activeJobs: Int,
  unpaidInvoices: Int,
  lowStockParts: Int,
  pendingPayments: Int,
  unreadNotifications: Int,
): List<RoleNavItem> =
  when (role) {
    UserRole.CUSTOMER -> listOf(
      RoleNavItem(SsmsDestination.DASHBOARD, "Home", Icons.Filled.Dashboard, "nav_dashboard"),
      RoleNavItem(SsmsDestination.BOOKINGS, "Book", Icons.Filled.CalendarMonth, "nav_bookings", pendingRequests),
      RoleNavItem(SsmsDestination.JOBS, "My Jobs", Icons.Filled.Build, "nav_jobs", activeJobs),
      RoleNavItem(SsmsDestination.FINANCE, "Invoices", Icons.AutoMirrored.Filled.ReceiptLong, "nav_finance", unpaidInvoices),
      RoleNavItem(SsmsDestination.DIRECTORY, "Assets", Icons.Filled.HomeRepairService, "nav_directory", unreadNotifications),
    )
    UserRole.TECHNICIAN -> listOf(
      RoleNavItem(SsmsDestination.DASHBOARD, "Field Hub", Icons.Filled.Dashboard, "nav_dashboard"),
      RoleNavItem(SsmsDestination.JOBS, "My Jobs", Icons.Filled.Engineering, "nav_jobs", activeJobs),
      RoleNavItem(SsmsDestination.FINANCE, "Parts", Icons.Filled.Inventory2, "nav_finance", lowStockParts),
      RoleNavItem(SsmsDestination.DIRECTORY, "Profile", Icons.Filled.ManageAccounts, "nav_directory", unreadNotifications),
    )
    UserRole.MANAGER -> listOf(
      RoleNavItem(SsmsDestination.DASHBOARD, "Command", Icons.Filled.Dashboard, "nav_dashboard"),
      RoleNavItem(SsmsDestination.BOOKINGS, "Requests", Icons.Filled.PendingActions, "nav_bookings", pendingRequests),
      RoleNavItem(SsmsDestination.JOBS, "Dispatch", Icons.Filled.Build, "nav_jobs", activeJobs),
      RoleNavItem(SsmsDestination.FINANCE, "Inventory", Icons.Filled.Inventory2, "nav_finance", lowStockParts),
      RoleNavItem(SsmsDestination.DIRECTORY, "Team", Icons.Filled.Groups, "nav_directory"),
    )
    UserRole.ACCOUNTANT -> listOf(
      RoleNavItem(SsmsDestination.DASHBOARD, "Overview", Icons.Filled.Dashboard, "nav_dashboard"),
      RoleNavItem(SsmsDestination.JOBS, "Completed", Icons.Filled.AssignmentTurnedIn, "nav_jobs"),
      RoleNavItem(SsmsDestination.FINANCE, "Billing", Icons.Filled.AccountBalanceWallet, "nav_finance", pendingPayments + unpaidInvoices),
      RoleNavItem(SsmsDestination.DIRECTORY, "Directory", Icons.Filled.ManageAccounts, "nav_directory"),
    )
    UserRole.ADMINISTRATOR -> listOf(
      RoleNavItem(SsmsDestination.DASHBOARD, "Dashboard", Icons.Filled.Dashboard, "nav_dashboard"),
      RoleNavItem(SsmsDestination.BOOKINGS, "Bookings", Icons.Filled.CalendarMonth, "nav_bookings", pendingRequests),
      RoleNavItem(SsmsDestination.JOBS, "Jobs", Icons.Filled.Build, "nav_jobs", activeJobs),
      RoleNavItem(SsmsDestination.FINANCE, "Finance", Icons.Filled.AccountBalanceWallet, "nav_finance", pendingPayments),
      RoleNavItem(SsmsDestination.DIRECTORY, "Directory", Icons.Filled.ManageAccounts, "nav_directory"),
    )
  }

@Composable
fun AppContent() {
  var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
  var onboardingDraft by remember { mutableStateOf<OnboardingDraft?>(null) }

  DisposableEffect(Unit) {
    val auth = Firebase.auth
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      currentUser = firebaseAuth.currentUser
    }
    auth.addAuthStateListener(listener)
    onDispose {
      auth.removeAuthStateListener(listener)
    }
  }

  val signedInUser = currentUser
  if (signedInUser == null) {
    AuthScreen(
      onAuthSuccess = { draft ->
        onboardingDraft = draft
        currentUser = Firebase.auth.currentUser
      }
    )
  } else {
    key(signedInUser.uid) {
      SsmsAuthenticatedShell(
        uid = signedInUser.uid,
        onboardingDraft = onboardingDraft,
        onSignedOut = {
          onboardingDraft = null
          currentUser = null
        },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SsmsAuthenticatedShell(
  uid: String,
  onboardingDraft: OnboardingDraft?,
  onSignedOut: () -> Unit,
) {
  val context = LocalContext.current.applicationContext
  val uiContext = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(uiContext) { CredentialManager.create(uiContext) }

  val viewModel: SsmsViewModel =
    viewModel(
      key = uid,
      factory = viewModelFactory {
        initializer {
          SsmsViewModel(
            profileRepo = AuthAndProfileRepository(context),
            opsRepo = OperationsRepository(context),
            financeRepo = InventoryAndFinanceRepository(context),
            aiLocationRepo = AiAndLocationRepository(context),
            currentUserId = uid,
            onboardingDraft = onboardingDraft,
          )
        }
      },
    )

  val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
  val servicesState by viewModel.services.collectAsStateWithLifecycle()
  val requestsState by viewModel.requests.collectAsStateWithLifecycle()
  val jobsState by viewModel.jobs.collectAsStateWithLifecycle()
  val selectedJobId by viewModel.selectedJobId.collectAsStateWithLifecycle()
  val selectedJobHistory by viewModel.selectedJobHistory.collectAsStateWithLifecycle()
  val selectedJobParts by viewModel.selectedJobParts.collectAsStateWithLifecycle()
  val addresses by viewModel.addresses.collectAsStateWithLifecycle()
  val appliances by viewModel.appliances.collectAsStateWithLifecycle()
  val notifications by viewModel.notifications.collectAsStateWithLifecycle()
  val customers by viewModel.customers.collectAsStateWithLifecycle()
  val technicians by viewModel.technicians.collectAsStateWithLifecycle()
  val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
  val parts by viewModel.parts.collectAsStateWithLifecycle()
  val inventoryTx by viewModel.inventoryTransactions.collectAsStateWithLifecycle()
  val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
  val invoices by viewModel.invoices.collectAsStateWithLifecycle()
  val payments by viewModel.payments.collectAsStateWithLifecycle()
  val expenses by viewModel.expenses.collectAsStateWithLifecycle()
  val warrantyClaims by viewModel.warrantyClaims.collectAsStateWithLifecycle()
  val reviews by viewModel.reviews.collectAsStateWithLifecycle()
  val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
  val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
  val workspaceOverride by viewModel.workspaceRoleOverride.collectAsStateWithLifecycle()
  val deviceLocationState by viewModel.deviceLocationState.collectAsStateWithLifecycle()
  val geocodedPins by viewModel.geocodedPins.collectAsStateWithLifecycle()
  val triageState by viewModel.triageState.collectAsStateWithLifecycle()
  val mapsGroundedState by viewModel.mapsGroundedState.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(feedbackMessage) {
    val msg = feedbackMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearFeedback()
    }
  }

  var currentDestination by rememberSaveable { mutableStateOf(SsmsDestination.DASHBOARD) }
  var requestedDirectoryTab by rememberSaveable { mutableIntStateOf(0) }
  var requestedDirectoryTabNonce by rememberSaveable { mutableIntStateOf(0) }
  var prefilledAnchorAddress by rememberSaveable { mutableStateOf<String?>(null) }
  var prefilledAssistantNonce by rememberSaveable { mutableIntStateOf(0) }
  var roleMenuExpanded by remember { mutableStateOf(false) }

  if (currentDestination != SsmsDestination.DASHBOARD) {
    BackHandler {
      currentDestination = SsmsDestination.DASHBOARD
    }
  }

  val profile = (profileState as? UiState.Success)?.data
  val effectiveRole = viewModel.effectiveRole(profile)
  val canSwitchRoles = viewModel.canSwitchWorkspaces(profile)
  val unreadNotifications = remember(notifications) { notifications.count { !it.seen } }

  val servicesList = (servicesState as? UiState.Success)?.data.orEmpty()
  val requestsList = (requestsState as? UiState.Success)?.data.orEmpty()
  val jobsList = (jobsState as? UiState.Success)?.data.orEmpty()

  val pendingRequestCount = remember(requestsList) {
    requestsList.count { it.statusEnum in setOf(RequestStatus.NEW, RequestStatus.UNDER_REVIEW) }
  }
  val activeJobCount = remember(jobsList, effectiveRole, uid) {
    val activeStatuses = setOf(
      JobStatus.ASSIGNED,
      JobStatus.SCHEDULED,
      JobStatus.IN_PROGRESS,
      JobStatus.ON_HOLD,
      JobStatus.WAITING_FOR_PARTS,
    )
    jobsList.count { job ->
      job.statusEnum in activeStatuses &&
        (effectiveRole != UserRole.TECHNICIAN || uid in job.assignedTechnicianUids)
    }
  }
  val unpaidInvoiceCount = remember(invoices) {
    invoices.count { it.statusEnum in setOf(InvoiceStatus.ISSUED, InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.OVERDUE) }
  }
  val pendingPaymentCount = remember(payments) {
    payments.count { it.statusEnum in setOf(PaymentStatus.PENDING, PaymentStatus.PENDING_VERIFICATION) }
  }
  val lowStockCount = remember(parts) { parts.count { it.lowStock } }

  val roleNavItems = remember(
    effectiveRole,
    pendingRequestCount,
    activeJobCount,
    unpaidInvoiceCount,
    lowStockCount,
    pendingPaymentCount,
    unreadNotifications,
  ) {
    navigationItemsForRole(
      role = effectiveRole,
      pendingRequests = pendingRequestCount,
      activeJobs = activeJobCount,
      unpaidInvoices = unpaidInvoiceCount,
      lowStockParts = lowStockCount,
      pendingPayments = pendingPaymentCount,
      unreadNotifications = unreadNotifications,
    )
  }

  LaunchedEffect(effectiveRole, roleNavItems) {
    if (currentDestination != SsmsDestination.ASSISTANT && roleNavItems.none { it.destination == currentDestination }) {
      currentDestination = SsmsDestination.DASHBOARD
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      contentWindowInsets = WindowInsets.navigationBars,
      topBar = {
        TopAppBar(
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
              titleContentColor = MaterialTheme.colorScheme.onSurface,
            ),
          title = {
            Column {
              Text(
                text = "Smart Service Manager",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Surface(
                  shape = MaterialTheme.shapes.small,
                  color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                  Text(
                    text =
                      if (workspaceOverride != null) "${effectiveRole.label} View"
                      else effectiveRole.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
                val displayName = profile?.displayName?.takeIf { it.isNotBlank() }
                if (displayName != null) {
                  Text(
                    text = displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          },
          actions = {
            if (canSwitchRoles) {
              Box {
                IconButton(
                  onClick = { roleMenuExpanded = true },
                  modifier = Modifier.testTag("workspace_role_switcher_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = "Switch workspace role preview",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                DropdownMenu(
                  expanded = roleMenuExpanded,
                  onDismissRequest = { roleMenuExpanded = false },
                ) {
                  DropdownMenuItem(
                    text = { Text("Administrator (Default)") },
                    onClick = {
                      viewModel.setWorkspaceRoleOverride(null)
                      roleMenuExpanded = false
                    },
                  )
                  listOf(
                    UserRole.CUSTOMER,
                    UserRole.TECHNICIAN,
                    UserRole.MANAGER,
                    UserRole.ACCOUNTANT,
                  ).forEach { roleOption ->
                    DropdownMenuItem(
                      text = { Text("Switch to ${roleOption.label} View") },
                      onClick = {
                        viewModel.setWorkspaceRoleOverride(roleOption)
                        roleMenuExpanded = false
                      },
                    )
                  }
                }
              }
            }

            IconButton(
              onClick = { currentDestination = SsmsDestination.ASSISTANT },
              modifier = Modifier.testTag("assistant_top_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "AI Assistant & Dispatch Map",
                tint =
                  if (currentDestination == SsmsDestination.ASSISTANT) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            IconButton(
              onClick = {
                requestedDirectoryTab = 0
                requestedDirectoryTabNonce++
                currentDestination = SsmsDestination.DIRECTORY
              },
              modifier = Modifier.testTag("profile_top_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.AccountCircle,
                contentDescription = "My Profile",
              )
            }

            IconButton(
              onClick = {
                requestedDirectoryTab = 1
                requestedDirectoryTabNonce++
                currentDestination = SsmsDestination.DIRECTORY
              },
              modifier = Modifier.testTag("notifications_bell_button"),
            ) {
              BadgedBox(
                badge = {
                  if (unreadNotifications > 0) {
                    Badge { Text(unreadNotifications.toString()) }
                  }
                }
              ) {
                Icon(
                  imageVector =
                    if (unreadNotifications > 0) Icons.Filled.NotificationsActive
                    else Icons.Filled.Notifications,
                  contentDescription = "Notifications and alerts",
                )
              }
            }

            IconButton(
              onClick = {
                signOut(
                  credentialManager = credentialManager,
                  scope = scope,
                  onSignOutComplete = onSignedOut,
                )
              },
              modifier = Modifier.testTag("sign_out_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = "Sign out",
              )
            }
          },
        )
      },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar {
            roleNavItems.forEach { item ->
              NavigationBarItem(
                selected = currentDestination == item.destination,
                onClick = { currentDestination = item.destination },
                icon = {
                  BadgedBox(
                    badge = {
                      if (item.badgeCount > 0) {
                        Badge { Text(item.badgeCount.toString()) }
                      }
                    }
                  ) {
                    Icon(
                      imageVector = item.icon,
                      contentDescription = item.label,
                    )
                  }
                },
                label = {
                  Text(
                    text = item.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        if (useNavigationRail) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            Spacer(Modifier.height(12.dp))
            roleNavItems.forEach { item ->
              NavigationRailItem(
                selected = currentDestination == item.destination,
                onClick = { currentDestination = item.destination },
                icon = {
                  BadgedBox(
                    badge = {
                      if (item.badgeCount > 0) {
                        Badge { Text(item.badgeCount.toString()) }
                      }
                    }
                  ) {
                    Icon(
                      imageVector = item.icon,
                      contentDescription = item.label,
                    )
                  }
                },
                label = { Text(item.label) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }

        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          Box(
            modifier =
              Modifier.fillMaxSize()
                .widthIn(max = 960.dp),
          ) {
            when (val pState = profileState) {
              is UiState.Loading -> {
                Box(
                  modifier = Modifier.fillMaxSize(),
                  contentAlignment = Alignment.Center,
                ) {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    CircularProgressIndicator(modifier = Modifier.size(36.dp))
                    Text(
                      text = "Loading SSMS workspace...",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              is UiState.Error -> {
                Box(
                  modifier = Modifier.fillMaxSize().padding(24.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Text(
                      text = "Unable to load profile",
                      style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                      text = pState.message,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                      onClick = {
                        signOut(
                          credentialManager = credentialManager,
                          scope = scope,
                          onSignOutComplete = onSignedOut,
                        )
                      },
                      modifier = Modifier.testTag("error_sign_out_button"),
                    ) {
                      Text("Switch Account")
                    }
                  }
                }
              }

              is UiState.Success -> {
                when (currentDestination) {
                  SsmsDestination.DASHBOARD -> {
                    DashboardScreen(
                      profile = profile,
                      effectiveRole = effectiveRole,
                      currentUserId = uid,
                      requests = requestsList,
                      jobs = jobsList,
                      invoices = invoices,
                      payments = payments,
                      expenses = expenses,
                      parts = parts,
                      technicians = technicians,
                      onQuickBook = { currentDestination = SsmsDestination.BOOKINGS },
                      onOpenJobs = { currentDestination = SsmsDestination.JOBS },
                      onOpenJobDetail = { jobId ->
                        viewModel.selectJob(jobId)
                        currentDestination = SsmsDestination.JOBS
                      },
                      onOpenFinance = { currentDestination = SsmsDestination.FINANCE },
                      onOpenDirectory = {
                        requestedDirectoryTab = 0
                        requestedDirectoryTabNonce++
                        currentDestination = SsmsDestination.DIRECTORY
                      },
                      onOpenAiAndMap = { currentDestination = SsmsDestination.ASSISTANT },
                      onSeedStarterData = { viewModel.seedStarterData() },
                    )
                  }

                  SsmsDestination.BOOKINGS -> {
                    BookingAndRequestsScreen(
                      profile = profile,
                      effectiveRole = effectiveRole,
                      services = servicesList,
                      requests = requestsList,
                      addresses = addresses,
                      appliances = appliances,
                      customers = customers,
                      technicians = technicians,
                      onCheckConflicts = { techUids, slot ->
                        viewModel.checkSchedulingConflicts(techUids, slot)
                      },
                      onSubmitBooking = { customerId, customerName, customerType, service, applianceId, applianceSummary, plumbingLocation, plumbingFixtureType, urgency, description, serviceAddress, preferredSlot ->
                        viewModel.submitBooking(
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
                        )
                      },
                      onReviewRequest = { req, status, notes ->
                        viewModel.reviewRequest(req, status, notes)
                      },
                      onConvertToJob = { req, phone, slot, labor, techs ->
                        viewModel.convertToJob(req, phone, slot, labor, techs)
                      },
                    )
                  }

                  SsmsDestination.JOBS -> {
                    JobsAndExecutionScreen(
                      effectiveRole = effectiveRole,
                      currentUserId = uid,
                      jobs = jobsList,
                      technicians = technicians,
                      parts = parts,
                      selectedJobId = selectedJobId,
                      selectedJobHistory = selectedJobHistory,
                      selectedJobParts = selectedJobParts,
                      onSelectJob = { id -> viewModel.selectJob(id) },
                      onCheckConflicts = { techUids, slot, excludeId ->
                        viewModel.checkSchedulingConflicts(techUids, slot, excludeId)
                      },
                      onAssignTechnicians = { job, techs, slot ->
                        viewModel.assignJobTechnicians(job, techs, slot)
                      },
                      onUpdateJobExecution = { job, status, ack, diag, work, hold, summary, attachments ->
                        viewModel.updateJobExecution(job, status, ack, diag, work, hold, summary, attachments)
                      },
                      onConsumePart = { job, part, qty ->
                        viewModel.consumePartOnJob(job, part, qty)
                      },
                      onSubmitReview = { job, rating, comment ->
                        viewModel.submitReview(job, rating, comment)
                      },
                      onFindNearbySupply = { address ->
                        prefilledAnchorAddress = address
                        prefilledAssistantNonce++
                        currentDestination = SsmsDestination.ASSISTANT
                      },
                    )
                  }

                  SsmsDestination.FINANCE -> {
                    InventoryAndFinanceScreen(
                      effectiveRole = effectiveRole,
                      jobs = jobsList,
                      invoices = invoices,
                      payments = payments,
                      parts = parts,
                      inventoryTx = inventoryTx,
                      suppliers = suppliers,
                      expenses = expenses,
                      warrantyClaims = warrantyClaims,
                      onIssueInvoice = { job, taxRate, discount ->
                        viewModel.issueInvoice(job, taxRate, discount)
                      },
                      onRecordPayment = { invoice, amount, method, reference, note ->
                        viewModel.recordPayment(invoice, amount, method, reference, note)
                      },
                      onVerifyPayment = { payment, approve ->
                        viewModel.verifyPayment(payment, approve)
                      },
                      onCreatePart = { sku, name, desc, cat, qty, minStock, cost, price, supplier ->
                        viewModel.createPart(sku, name, desc, cat, qty, minStock, cost, price, supplier)
                      },
                      onAdjustStock = { part, delta, txType, note ->
                        viewModel.adjustStock(part, delta, txType, note)
                      },
                      onCreateSupplier = { name, contact, phone, email, category ->
                        viewModel.createSupplier(name, contact, phone, email, category)
                      },
                      onRecordExpense = { cat, amount, date, desc, receiptRef ->
                        viewModel.recordExpense(cat, amount, date, desc, receiptRef)
                      },
                      onCreateWarrantyClaim = { job, provider, details, amount ->
                        viewModel.createWarrantyClaim(job, provider, details, amount)
                      },
                      onUpdateWarrantyStatus = { claim, status, approvedAmt ->
                        viewModel.updateWarrantyStatus(claim, status, approvedAmt)
                      },
                    )
                  }

                  SsmsDestination.DIRECTORY -> {
                    DirectoryAndSettingsScreen(
                      profile = profile,
                      effectiveRole = effectiveRole,
                      addresses = addresses,
                      appliances = appliances,
                      customers = customers,
                      technicians = technicians,
                      services = servicesList,
                      reviews = reviews,
                      allUsers = allUsers,
                      auditLogs = auditLogs,
                      notifications = notifications,
                      requestedTab = requestedDirectoryTab,
                      requestedTabNonce = requestedDirectoryTabNonce,
                      onUpdateProfile = { name, phone, type, company, contact, available, techType, skillsCsv ->
                        viewModel.updateProfile(name, phone, type, company, contact, available, techType, skillsCsv)
                      },
                      onAddAddress = { label, street, city, notes, isDefault ->
                        viewModel.addAddress(label, street, city, notes, isDefault)
                      },
                      onAddAppliance = { cat, brand, model, serial, purchase, provider, expiry, notes ->
                        viewModel.addAppliance(cat, brand, model, serial, purchase, provider, expiry, notes)
                      },
                      onSaveCustomerRecord = { name, type, company, contact, phone, email, address ->
                        viewModel.saveCustomerRecord(name, type, company, contact, phone, email, address)
                      },
                      onSaveTechnician = { linkedUid, name, techType, skills, phone ->
                        viewModel.saveTechnician(linkedUid, name, techType, skills, phone)
                      },
                      onToggleTechAvailable = { tech -> viewModel.toggleTechnicianAvailable(tech) },
                      onToggleTechActive = { tech -> viewModel.toggleTechnicianActive(tech) },
                      onCreateService = { cat, name, desc, fee, mins ->
                        viewModel.createServiceItem(cat, name, desc, fee, mins)
                      },
                      onToggleServiceActive = { svc -> viewModel.toggleServiceActive(svc) },
                      onUpdateUserRole = { targetUid, role, active ->
                        viewModel.updateUserRole(targetUid, role, active)
                      },
                      onMarkNotificationSeen = { notifId ->
                        viewModel.markNotificationSeen(notifId)
                      },
                    )
                  }

                  SsmsDestination.ASSISTANT -> {
                    AiAndMapsScreen(
                      effectiveRole = effectiveRole,
                      jobs = jobsList,
                      requests = requestsList,
                      addresses = addresses,
                      appliances = appliances,
                      isMapsSdkConfigured = viewModel.isMapsSdkConfigured,
                      deviceLocationState = deviceLocationState,
                      geocodedPins = geocodedPins,
                      triageState = triageState,
                      mapsGroundedState = mapsGroundedState,
                      prefilledAnchorAddress = prefilledAnchorAddress,
                      prefilledQueryNonce = prefilledAssistantNonce,
                      onRequestDeviceLocation = { viewModel.refreshDeviceLocation() },
                      onGeocodeAddresses = { items -> viewModel.geocodeAddressesForMap(items) },
                      onRunTriage = { cat, desc, app -> viewModel.runServiceTriage(cat, desc, app) },
                      onRunMapsGroundedQuery = { q, addr, useGps ->
                        viewModel.runMapsGroundedQuery(q, addr, useGps)
                      },
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
