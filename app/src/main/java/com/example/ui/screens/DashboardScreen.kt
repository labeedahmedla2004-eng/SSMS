package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.Expense
import com.example.domain.Invoice
import com.example.domain.InvoiceStatus
import com.example.domain.JobStatus
import com.example.domain.Payment
import com.example.domain.PaymentStatus
import com.example.domain.RequestStatus
import com.example.domain.ServiceCategory
import com.example.domain.ServiceRequest
import com.example.domain.SparePart
import com.example.domain.SsmsFinancialCalculator
import com.example.domain.TechnicianProfile
import com.example.domain.UserProfile
import com.example.domain.UserRole
import com.example.domain.WorkOrderJob
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.StatusTone
import com.example.ui.components.toneForStatus
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.math.BigDecimal

private data class QuickNavTile(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val accent: Color,
  val testTag: String,
  val onClick: () -> Unit,
)

@Composable
fun DashboardScreen(
  profile: UserProfile?,
  effectiveRole: UserRole,
  currentUserId: String = "",
  requests: List<ServiceRequest>,
  jobs: List<WorkOrderJob>,
  invoices: List<Invoice>,
  payments: List<Payment>,
  expenses: List<Expense>,
  parts: List<SparePart>,
  technicians: List<TechnicianProfile>,
  onQuickBook: () -> Unit,
  onOpenJobs: () -> Unit,
  onOpenFinance: () -> Unit = {},
  onOpenDirectory: () -> Unit = {},
  onOpenAiAndMap: () -> Unit = {},
  onSeedStarterData: () -> Unit,
) {
  val context = LocalContext.current
  var categoryFilter by remember { mutableStateOf<ServiceCategory?>(null) }

  val filteredRequests = remember(requests, categoryFilter) {
    if (categoryFilter == null) requests else requests.filter { it.categoryEnum == categoryFilter }
  }
  val filteredJobs = remember(jobs, categoryFilter) {
    if (categoryFilter == null) jobs else jobs.filter { it.categoryEnum == categoryFilter }
  }

  val myTechnicianJobs = remember(filteredJobs, currentUserId) {
    if (currentUserId.isBlank()) filteredJobs
    else filteredJobs.filter { currentUserId in it.assignedTechnicianUids }
  }
  val roleJobs = if (effectiveRole == UserRole.TECHNICIAN) myTechnicianJobs else filteredJobs

  val activeJobStatuses = setOf(
    JobStatus.ASSIGNED,
    JobStatus.SCHEDULED,
    JobStatus.IN_PROGRESS,
    JobStatus.ON_HOLD,
    JobStatus.WAITING_FOR_PARTS,
  )
  val doneJobStatuses = setOf(JobStatus.COMPLETED, JobStatus.INVOICED, JobStatus.PAID)

  val pendingRequests = filteredRequests.count { it.statusEnum in setOf(RequestStatus.NEW, RequestStatus.UNDER_REVIEW) }
  val approvedRequests = filteredRequests.count { it.statusEnum == RequestStatus.APPROVED }
  val activeJobs = roleJobs.count { it.statusEnum in activeJobStatuses }
  val completedJobs = roleJobs.count { it.statusEnum in doneJobStatuses }
  val cancelledJobs = roleJobs.count { it.statusEnum == JobStatus.CANCELLED }

  val confirmedRevenue = remember(payments) {
    payments.filter { it.statusEnum == PaymentStatus.CONFIRMED }
      .fold(BigDecimal.ZERO) { acc, p -> acc.add(BigDecimal.valueOf(p.amount)) }
      .toDouble()
  }
  val approvedExpenses = remember(expenses) {
    expenses.filter { it.approved }
      .fold(BigDecimal.ZERO) { acc, e -> acc.add(BigDecimal.valueOf(e.amount)) }
      .toDouble()
  }
  val netProfit = SsmsFinancialCalculator.roundMoney(confirmedRevenue - approvedExpenses)
  val unpaidInvoices = invoices.filter {
    it.statusEnum in setOf(InvoiceStatus.ISSUED, InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.OVERDUE)
  }
  val totalOutstanding = remember(unpaidInvoices) {
    unpaidInvoices.fold(BigDecimal.ZERO) { acc, i -> acc.add(BigDecimal.valueOf(i.outstandingBalance)) }.toDouble()
  }
  val lowStockParts = parts.filter { it.lowStock }
  val availableTechs = technicians.count { it.active && it.available }

  val quickNavTiles = remember(
    effectiveRole,
    filteredRequests.size,
    pendingRequests,
    approvedRequests,
    activeJobs,
    unpaidInvoices.size,
    lowStockParts.size,
    technicians.size,
  ) {
    when (effectiveRole) {
      UserRole.CUSTOMER -> listOf(
        QuickNavTile("Book Service", "$pendingRequests open requests", Icons.Filled.CalendarMonth, StatusSuccess, "quick_nav_customer_book", onQuickBook),
        QuickNavTile("Track My Jobs", "$activeJobs in progress", Icons.Filled.Build, StatusWarning, "quick_nav_customer_jobs", onOpenJobs),
        QuickNavTile("My Invoices", "${unpaidInvoices.size} balance due", Icons.AutoMirrored.Filled.ReceiptLong, StatusDanger, "quick_nav_customer_invoices", onOpenFinance),
        QuickNavTile("My Appliances", "Addresses & units", Icons.Filled.HomeRepairService, StatusSuccess, "quick_nav_customer_assets", onOpenDirectory),
      )
      UserRole.TECHNICIAN -> listOf(
        QuickNavTile("Field Jobs", "$activeJobs active tasks", Icons.Filled.Engineering, StatusWarning, "quick_nav_tech_jobs", onOpenJobs),
        QuickNavTile("Spare Parts", "${parts.size} stocked • ${lowStockParts.size} low", Icons.Filled.Inventory2, StatusDanger, "quick_nav_tech_parts", onOpenFinance),
        QuickNavTile("My Availability", "Profile & alerts", Icons.Filled.ManageAccounts, StatusSuccess, "quick_nav_tech_profile", onOpenDirectory),
        QuickNavTile("Completed", "$completedJobs jobs closed", Icons.Filled.AssignmentTurnedIn, StatusSuccess, "quick_nav_tech_done", onOpenJobs),
      )
      UserRole.MANAGER -> listOf(
        QuickNavTile("Review Queue", "$pendingRequests pending • $approvedRequests ready", Icons.Filled.PendingActions, StatusWarning, "quick_nav_manager_requests", onQuickBook),
        QuickNavTile("Dispatch Board", "$activeJobs active work orders", Icons.Filled.Build, StatusSuccess, "quick_nav_manager_dispatch", onOpenJobs),
        QuickNavTile("Inventory Stock", "${lowStockParts.size} low-stock alerts", Icons.Filled.Inventory2, StatusDanger, "quick_nav_manager_inventory", onOpenFinance),
        QuickNavTile("Tech Roster", "$availableTechs / ${technicians.size} available", Icons.Filled.Groups, StatusSuccess, "quick_nav_manager_team", onOpenDirectory),
      )
      UserRole.ACCOUNTANT -> listOf(
        QuickNavTile("Billing & Pay", "${unpaidInvoices.size} unpaid invoices", Icons.Filled.AccountBalanceWallet, StatusWarning, "quick_nav_acct_billing", onOpenFinance),
        QuickNavTile("Completed Jobs", "$completedJobs ready to bill", Icons.Filled.AssignmentTurnedIn, StatusSuccess, "quick_nav_acct_jobs", onOpenJobs),
        QuickNavTile("Inventory Ledger", "${parts.size} SKUs tracked", Icons.Filled.Inventory2, StatusDanger, "quick_nav_acct_inventory", onOpenFinance),
        QuickNavTile("Directory", "Accounts & alerts", Icons.Filled.Groups, StatusSuccess, "quick_nav_acct_directory", onOpenDirectory),
      )
      UserRole.ADMINISTRATOR -> listOf(
        QuickNavTile("Service Requests", "$pendingRequests awaiting review", Icons.Filled.CalendarMonth, StatusWarning, "quick_nav_admin_requests", onQuickBook),
        QuickNavTile("Work Orders", "$activeJobs active jobs", Icons.Filled.Build, StatusSuccess, "quick_nav_admin_jobs", onOpenJobs),
        QuickNavTile("Finance & Stock", "${unpaidInvoices.size} open • ${lowStockParts.size} low", Icons.Filled.AccountBalanceWallet, StatusDanger, "quick_nav_admin_finance", onOpenFinance),
        QuickNavTile("Team & RBAC", "${technicians.size} techs • Roles", Icons.Filled.Groups, StatusSuccess, "quick_nav_admin_directory", onOpenDirectory),
      )
    }
  }

  val roleHeroSubtitle = when (effectiveRole) {
    UserRole.CUSTOMER -> "Customer Portal • Book repairs & track technician visits"
    UserRole.TECHNICIAN -> "Technician Field Hub • Execute jobs, log diagnosis & parts"
    UserRole.MANAGER -> "Manager Command Center • Review requests & dispatch technicians"
    UserRole.ACCOUNTANT -> "Finance & Billing Console • Invoicing, verification & P&L"
    UserRole.ADMINISTRATOR -> "Administrator Workspace • Full system operations & RBAC"
  }

  val primaryCtaLabel = when (effectiveRole) {
    UserRole.CUSTOMER -> "Book a Service"
    UserRole.TECHNICIAN -> "Open Field Jobs"
    UserRole.MANAGER -> "Review Requests ($pendingRequests)"
    UserRole.ACCOUNTANT -> "Manage Billing"
    UserRole.ADMINISTRATOR -> "New Booking"
  }

  val primaryCtaAction = when (effectiveRole) {
    UserRole.TECHNICIAN -> onOpenJobs
    UserRole.ACCOUNTANT -> onOpenFinance
    else -> onQuickBook
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dashboard_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                )
              )
              .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Welcome, ${profile?.displayName?.ifBlank { "SSMS User" } ?: "SSMS User"}",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
              )
              Text(
                text = roleHeroSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f),
              )
            }
            StatusBadge(label = effectiveRole.label, tone = StatusTone.INFO)
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = primaryCtaAction,
              colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier.testTag("dashboard_quick_book_button"),
            ) {
              Text(primaryCtaLabel)
            }
            OutlinedButton(
              onClick = if (effectiveRole == UserRole.TECHNICIAN) onOpenFinance else onOpenJobs,
              modifier = Modifier.testTag("dashboard_open_jobs_button"),
            ) {
              Text(
                text = if (effectiveRole == UserRole.TECHNICIAN) "Check Parts" else "View Jobs",
                color = Color.White,
              )
            }
          }
        }
      }
    }

    item {
      SectionHeader(
        title = "${effectiveRole.label} Navigation",
        subtitle = "Jump directly to your role tools",
      )
    }

    items(quickNavTiles.chunked(2)) { pair ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        pair.forEach { tile ->
          QuickNavTileCard(tile = tile, modifier = Modifier.weight(1f))
        }
        if (pair.size == 1) Spacer(Modifier.weight(1f))
      }
    }

    item {
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onOpenAiAndMap)
            .testTag("dashboard_ai_maps_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = "AI & Google Maps Hub",
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Dispatch Map & AI Locator",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text = "Live job pins, turn-by-turn directions, Gemini diagnostics & Google Maps supply search",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
            )
          }
          Icon(
            imageVector = Icons.Filled.Map,
            contentDescription = "Open Map",
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = categoryFilter == null,
            onClick = { categoryFilter = null },
            label = { Text("All Categories") },
            modifier = Modifier.testTag("filter_cat_all"),
          )
        }
        items(ServiceCategory.entries) { cat ->
          FilterChip(
            selected = categoryFilter == cat,
            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
            label = { Text(cat.label) },
            modifier = Modifier.testTag("filter_cat_${cat.name.lowercase()}"),
          )
        }
      }
    }

    item {
      SectionHeader(
        title = "Operational Overview",
        subtitle = when (effectiveRole) {
          UserRole.CUSTOMER -> "Your active bookings, work orders & billing summary"
          UserRole.TECHNICIAN -> "Your assigned field schedule & stock alerts"
          else -> "Real-time service requests, dispatch & financial metrics"
        },
        trailing = {
          if (effectiveRole in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT)) {
            OutlinedButton(
              onClick = {
                val report = buildString {
                  appendLine("SSMS Operational & Financial Report")
                  appendLine("Role: ${effectiveRole.label}")
                  appendLine("Total Requests: ${filteredRequests.size} (Pending: $pendingRequests)")
                  appendLine("Jobs Active: $activeJobs | Completed: $completedJobs | Cancelled: $cancelledJobs")
                  appendLine("Confirmed Revenue: ${SsmsFinancialCalculator.formatCurrency(confirmedRevenue)}")
                  appendLine("Approved Expenses: ${SsmsFinancialCalculator.formatCurrency(approvedExpenses)}")
                  appendLine("Net Profit/Loss: ${SsmsFinancialCalculator.formatCurrency(netProfit)}")
                  appendLine("Outstanding Receivables: ${SsmsFinancialCalculator.formatCurrency(totalOutstanding)} (${unpaidInvoices.size} unpaid)")
                  appendLine("Low Stock Parts: ${lowStockParts.size}")
                }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_SUBJECT, "SSMS Operational & Financial Report")
                  putExtra(Intent.EXTRA_TEXT, report)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Export SSMS Report"))
              },
              modifier = Modifier.testTag("export_report_button"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = "Export report")
              Text(" Export", modifier = Modifier.padding(start = 4.dp))
            }
          }
        },
      )
    }

    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (effectiveRole == UserRole.TECHNICIAN) {
          KpiStatCard(
            title = "Assigned Active",
            value = "$activeJobs",
            subtitle = "Field visits in queue",
            icon = Icons.Filled.Engineering,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          KpiStatCard(
            title = "Completed Jobs",
            value = "$completedJobs",
            subtitle = "$cancelledJobs cancelled",
            icon = Icons.Filled.AssignmentTurnedIn,
            accentColor = StatusSuccess,
            modifier = Modifier.weight(1f),
          )
        } else {
          KpiStatCard(
            title = "Service Requests",
            value = "${filteredRequests.size}",
            subtitle = "$pendingRequests awaiting review",
            icon = Icons.Filled.PendingActions,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          KpiStatCard(
            title = "Active Jobs",
            value = "$activeJobs",
            subtitle = "$completedJobs done • $cancelledJobs cancelled",
            icon = Icons.Filled.Build,
            accentColor = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    if (effectiveRole in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT)) {
      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          KpiStatCard(
            title = "Confirmed Revenue",
            value = SsmsFinancialCalculator.formatCurrency(confirmedRevenue),
            subtitle = "Net: ${SsmsFinancialCalculator.formatCurrency(netProfit)}",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            accentColor = StatusSuccess,
            modifier = Modifier.weight(1f),
          )
          KpiStatCard(
            title = "Unpaid Invoices",
            value = SsmsFinancialCalculator.formatCurrency(totalOutstanding),
            subtitle = "${unpaidInvoices.size} open • Exp ${SsmsFinancialCalculator.formatCurrency(approvedExpenses)}",
            icon = Icons.Filled.AccountBalanceWallet,
            accentColor = StatusWarning,
            modifier = Modifier.weight(1f),
          )
        }
      }
    } else if (effectiveRole == UserRole.CUSTOMER) {
      item {
        val myOpenBalance = unpaidInvoices.sumOf { it.outstandingBalance }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          KpiStatCard(
            title = "Completed Services",
            value = "$completedJobs",
            subtitle = "Appliance & plumbing history",
            icon = Icons.Filled.AssignmentTurnedIn,
            accentColor = StatusSuccess,
            modifier = Modifier.weight(1f),
          )
          KpiStatCard(
            title = "Balance Due",
            value = SsmsFinancialCalculator.formatCurrency(myOpenBalance),
            subtitle = "${unpaidInvoices.size} pending invoices",
            icon = Icons.AutoMirrored.Filled.ReceiptLong,
            accentColor = StatusWarning,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    if (effectiveRole == UserRole.TECHNICIAN) {
      item {
        SectionHeader(
          title = "My Active Field Queue",
          subtitle = "Tap to acknowledge, inspect parts, or record completion",
        )
      }
      val openTechJobs = roleJobs.filter { it.statusEnum in activeJobStatuses }
      if (openTechJobs.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Filled.Engineering,
            title = "No active field jobs assigned",
            tip = "Assigned work orders from your manager will appear here.",
          )
        }
      } else {
        items(openTechJobs.take(5), key = { it.id }) { job ->
          RoleJobPreviewCard(job = job, onClick = onOpenJobs)
        }
      }
    }

    if (effectiveRole == UserRole.CUSTOMER && roleJobs.isNotEmpty()) {
      item {
        SectionHeader(title = "Recent Work Orders", subtitle = "Live technician progress")
      }
      items(roleJobs.take(3), key = { it.id }) { job ->
        RoleJobPreviewCard(job = job, onClick = onOpenJobs)
      }
    }

    if (lowStockParts.isNotEmpty() && effectiveRole != UserRole.CUSTOMER) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenFinance),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Filled.WarningAmber, contentDescription = "Low stock alert", tint = StatusDanger)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${lowStockParts.size} Low-Stock Inventory Alert(s)",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = lowStockParts.joinToString { "${it.name} (${it.quantityOnHand}/${it.minimumStock})" },
                style = MaterialTheme.typography.bodySmall,
              )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Inventory")
          }
        }
      }
    }

    if (effectiveRole in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER) && technicians.isNotEmpty()) {
      item {
        SectionHeader(
          title = "Technician Roster & Performance",
          subtitle = "Employed & freelance assignment completion metrics",
        )
      }
      items(technicians, key = { it.id }) { tech ->
        val assigned = jobs.count { tech.userId in it.assignedTechnicianUids }
        val completed = jobs.count { tech.userId in it.assignedTechnicianUids && it.statusEnum in doneJobStatuses }
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(Icons.Filled.Engineering, contentDescription = "Technician", tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
              Text(tech.displayName, style = MaterialTheme.typography.titleSmall)
              Text(
                "${tech.typeEnum.label} • ${tech.skills.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("$completed / $assigned jobs", style = MaterialTheme.typography.labelLarge)
              StatusBadge(
                label = if (tech.available && tech.active) "Available" else "Busy",
                tone = toneForStatus(if (tech.available && tech.active) "AVAILABLE" else "PENDING"),
              )
            }
          }
        }
      }
    }

    if (effectiveRole == UserRole.ADMINISTRATOR && parts.isEmpty()) {
      item {
        Surface(shape = MaterialTheme.shapes.medium, tonalElevation = 2.dp) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.Inventory2, contentDescription = "Seed starter data")
              Text("Initialize starter services & parts", style = MaterialTheme.typography.bodyMedium)
            }
            Button(onClick = onSeedStarterData, modifier = Modifier.testTag("seed_starter_button")) {
              Text("Seed Data")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickNavTileCard(
  tile: QuickNavTile,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clickable(onClick = tile.onClick)
        .testTag(tile.testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        color = tile.accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.size(38.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = tile.icon,
            contentDescription = tile.title,
            tint = tile.accent,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = tile.title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = tile.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun RoleJobPreviewCard(
  job: WorkOrderJob,
  onClick: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("${job.referenceCode} • ${job.serviceName}", style = MaterialTheme.typography.titleSmall)
        Text(
          text = "${job.scheduledSlot} • ${job.serviceAddress}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(8.dp))
      StatusBadge(label = job.statusEnum.label, tone = toneForStatus(job.status))
    }
  }
}
