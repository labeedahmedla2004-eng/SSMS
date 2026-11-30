package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.CustomerAddress
import com.example.domain.CustomerAppliance
import com.example.domain.CustomerRecord
import com.example.domain.CustomerType
import com.example.domain.RequestStatus
import com.example.domain.ServiceCategory
import com.example.domain.ServiceItem
import com.example.domain.ServiceRequest
import com.example.domain.SsmsFinancialCalculator
import com.example.domain.TechnicianProfile
import com.example.domain.UrgencyLevel
import com.example.domain.UserProfile
import com.example.domain.UserRole
import com.example.domain.WorkOrderJob
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SearchInputBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.toneForStatus

@Composable
fun BookingAndRequestsScreen(
  profile: UserProfile?,
  effectiveRole: UserRole,
  services: List<ServiceItem>,
  requests: List<ServiceRequest>,
  addresses: List<CustomerAddress>,
  appliances: List<CustomerAppliance>,
  customers: List<CustomerRecord>,
  technicians: List<TechnicianProfile>,
  onCheckConflicts: (List<String>, String) -> List<WorkOrderJob>,
  onSubmitBooking: (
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
  ) -> Unit,
  onReviewRequest: (ServiceRequest, RequestStatus, String) -> Unit,
  onConvertToJob: (ServiceRequest, String, String, Double, List<TechnicianProfile>) -> Unit,
) {
  val context = LocalContext.current
  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf<RequestStatus?>(null) }
  var showBookingDialog by remember { mutableStateOf(false) }
  var reviewTarget by remember { mutableStateOf<ServiceRequest?>(null) }
  var convertTarget by remember { mutableStateOf<ServiceRequest?>(null) }

  val isStaff = effectiveRole in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER)

  val filteredRequests = remember(requests, searchQuery, statusFilter) {
    requests.filter { req ->
      val matchesStatus = statusFilter == null || req.statusEnum == statusFilter
      val q = searchQuery.trim().lowercase()
      val matchesSearch = q.isBlank() ||
        req.referenceCode.lowercase().contains(q) ||
        req.serviceName.lowercase().contains(q) ||
        req.customerName.lowercase().contains(q) ||
        req.serviceAddress.lowercase().contains(q)
      matchesStatus && matchesSearch
    }
  }

  Scaffold(
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showBookingDialog = true },
        modifier = Modifier.testTag("new_booking_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Create Service Booking")
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("booking_requests_screen"),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        SectionHeader(
          title = "Service Bookings & Requests",
          subtitle = if (isStaff) "Create staff bookings, review requests & convert to work orders"
          else "Book appliance repair or plumbing and track request status",
        )
      }

      item {
        SearchInputBar(
          query = searchQuery,
          onQueryChange = { searchQuery = it },
          placeholder = "Search ref, customer, service, or address...",
          testTag = "request_search_input",
        )
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = statusFilter == null,
              onClick = { statusFilter = null },
              label = { Text("All (${requests.size})") },
            )
          }
          items(RequestStatus.entries) { st ->
            FilterChip(
              selected = statusFilter == st,
              onClick = { statusFilter = if (statusFilter == st) null else st },
              label = { Text(st.label) },
            )
          }
        }
      }

      if (filteredRequests.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Filled.Plumbing,
            title = "No service requests yet",
            tip = "Tap + to submit an appliance repair or plumbing booking.",
          )
        }
      } else {
        items(filteredRequests, key = { it.id }) { req ->
          Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth().testTag("request_card_${req.referenceCode}"),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(req.referenceCode, style = MaterialTheme.typography.titleMedium)
                StatusBadge(label = req.statusEnum.label, tone = toneForStatus(req.status))
              }
              Text(
                text = "${req.serviceName} (${req.categoryEnum.label})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "${req.customerName} (${req.customerType}) • Urgency: ${req.urgencyEnum.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (!req.applianceSummary.isNullOrBlank()) {
                Text("Appliance: ${req.applianceSummary}", style = MaterialTheme.typography.bodySmall)
              }
              if (!req.plumbingLocation.isNullOrBlank()) {
                Text(
                  "Location: ${req.plumbingLocation} • Fixture: ${req.plumbingFixtureType ?: "Standard"}",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
              Text(req.description, style = MaterialTheme.typography.bodyMedium)
              Text(
                text = "Address: ${req.serviceAddress} • Slot: ${req.preferredSlot}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (!req.reviewNotes.isNullOrBlank()) {
                Text(
                  text = "Review note: ${req.reviewNotes}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }

              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (req.serviceAddress.isNotBlank()) {
                  item {
                    OutlinedButton(
                      onClick = { openGoogleMapsQuery(context, req.serviceAddress) },
                      modifier = Modifier.testTag("map_request_btn_${req.referenceCode}"),
                    ) {
                      Icon(Icons.Filled.Directions, contentDescription = "View on Google Maps")
                      Text(" Map", modifier = Modifier.padding(start = 4.dp))
                    }
                  }
                }
                if (isStaff && req.statusEnum in setOf(RequestStatus.NEW, RequestStatus.UNDER_REVIEW)) {
                  item {
                    Button(
                      onClick = { reviewTarget = req },
                      modifier = Modifier.testTag("review_request_btn_${req.referenceCode}"),
                    ) {
                      Text("Review")
                    }
                  }
                }
                if (isStaff && req.statusEnum == RequestStatus.APPROVED) {
                  item {
                    Button(
                      onClick = { convertTarget = req },
                      modifier = Modifier.testTag("convert_job_btn_${req.referenceCode}"),
                    ) {
                      Icon(Icons.Filled.Build, contentDescription = null)
                      Text(" Convert to Job", modifier = Modifier.padding(start = 4.dp))
                    }
                  }
                }
                if (!isStaff && req.statusEnum in setOf(RequestStatus.NEW, RequestStatus.UNDER_REVIEW)) {
                  item {
                    OutlinedButton(
                      onClick = { onReviewRequest(req, RequestStatus.CANCELLED, "Cancelled by customer") },
                    ) {
                      Text("Cancel Request")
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

  if (showBookingDialog) {
    CreateBookingDialog(
      profile = profile,
      isStaff = isStaff,
      services = services.filter { it.active },
      addresses = addresses,
      appliances = appliances,
      customers = customers,
      onDismiss = { showBookingDialog = false },
      onSubmit = { custId, custName, custType, svc, appId, appSummary, plumbLoc, plumbFix, urg, desc, addr, slot ->
        onSubmitBooking(custId, custName, custType, svc, appId, appSummary, plumbLoc, plumbFix, urg, desc, addr, slot)
        showBookingDialog = false
      },
    )
  }

  reviewTarget?.let { target ->
    ReviewRequestDialog(
      request = target,
      onDismiss = { reviewTarget = null },
      onAction = { newStatus, notes ->
        onReviewRequest(target, newStatus, notes)
        reviewTarget = null
      },
    )
  }

  convertTarget?.let { target ->
    ConvertToJobDialog(
      request = target,
      services = services,
      technicians = technicians.filter { it.active },
      onCheckConflicts = onCheckConflicts,
      onDismiss = { convertTarget = null },
      onConfirm = { phone, slot, labor, techs ->
        onConvertToJob(target, phone, slot, labor, techs)
        convertTarget = null
      },
    )
  }
}

@Composable
private fun CreateBookingDialog(
  profile: UserProfile?,
  isStaff: Boolean,
  services: List<ServiceItem>,
  addresses: List<CustomerAddress>,
  appliances: List<CustomerAppliance>,
  customers: List<CustomerRecord>,
  onDismiss: () -> Unit,
  onSubmit: (
    String, String, CustomerType, ServiceItem, String?, String?, String?, String?, UrgencyLevel, String, String, String,
  ) -> Unit,
) {
  var selectedCategory by remember { mutableStateOf(ServiceCategory.APPLIANCE_REPAIR) }
  val categoryServices = remember(services, selectedCategory) {
    services.filter { it.categoryEnum == selectedCategory }
  }
  var selectedService by remember(categoryServices) { mutableStateOf(categoryServices.firstOrNull()) }
  var selectedCustomerRecord by remember { mutableStateOf<CustomerRecord?>(null) }
  var customerNameInput by remember { mutableStateOf(profile?.displayName ?: "") }
  var customerType by remember { mutableStateOf(profile?.customerTypeEnum ?: CustomerType.RESIDENTIAL) }
  var selectedAppliance by remember { mutableStateOf(appliances.firstOrNull()) }
  var plumbingLocation by remember { mutableStateOf("") }
  var plumbingFixture by remember { mutableStateOf("") }
  var urgency by remember { mutableStateOf(UrgencyLevel.NORMAL) }
  var description by remember { mutableStateOf("") }
  var serviceAddress by remember {
    mutableStateOf(addresses.firstOrNull()?.let { "${it.street}, ${it.city}" } ?: "")
  }
  var preferredSlot by remember { mutableStateOf("2026-12-02 10:00 AM") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (isStaff) "Staff / Customer Booking" else "Book a Service") },
    text = {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (isStaff && customers.isNotEmpty()) {
          item {
            Text("Book for Customer (optional pick):", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(customers) { cust ->
                FilterChip(
                  selected = selectedCustomerRecord?.id == cust.id,
                  onClick = {
                    selectedCustomerRecord = cust
                    customerNameInput = cust.displayName
                    customerType = cust.customerTypeEnum
                    serviceAddress = cust.primaryAddress
                  },
                  label = { Text(cust.displayName) },
                )
              }
            }
          }
        }
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ServiceCategory.entries.forEach { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = { Text(cat.label) },
                modifier = Modifier.testTag("book_cat_${cat.name.lowercase()}"),
              )
            }
          }
        }
        item {
          if (categoryServices.isEmpty()) {
            Text("No active services in ${selectedCategory.label}. Ask Admin to seed/activate catalogue.", color = MaterialTheme.colorScheme.error)
          } else {
            Text("Select Service:", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(categoryServices) { svc ->
                FilterChip(
                  selected = selectedService?.id == svc.id,
                  onClick = { selectedService = svc },
                  label = { Text("${svc.name} (${SsmsFinancialCalculator.formatCurrency(svc.baseFee)})") },
                )
              }
            }
          }
        }
        if (selectedCategory == ServiceCategory.APPLIANCE_REPAIR) {
          item {
            Text("Linked Appliance (FR-03.4):", style = MaterialTheme.typography.labelMedium)
            if (appliances.isEmpty()) {
              Text("No saved appliances — specify brand/model in issue description.", style = MaterialTheme.typography.bodySmall)
            } else {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(appliances) { app ->
                  FilterChip(
                    selected = selectedAppliance?.id == app.id,
                    onClick = { selectedAppliance = if (selectedAppliance?.id == app.id) null else app },
                    label = { Text("${app.brand} ${app.model}") },
                  )
                }
              }
            }
          }
        } else {
          item {
            OutlinedTextField(
              value = plumbingLocation,
              onValueChange = { plumbingLocation = it },
              label = { Text("Issue Location (e.g., Kitchen, Main Line)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          item {
            OutlinedTextField(
              value = plumbingFixture,
              onValueChange = { plumbingFixture = it },
              label = { Text("Pipe / Fixture Type (e.g., Copper 3/4\", Sink)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(UrgencyLevel.entries) { u ->
              FilterChip(
                selected = urgency == u,
                onClick = { urgency = u },
                label = { Text(u.label) },
              )
            }
          }
        }
        item {
          OutlinedTextField(
            value = customerNameInput,
            onValueChange = { customerNameInput = it },
            label = { Text("Customer Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          OutlinedTextField(
            value = serviceAddress,
            onValueChange = { serviceAddress = it },
            label = { Text("Service Address") },
            modifier = Modifier.fillMaxWidth().testTag("booking_address_input"),
          )
        }
        item {
          OutlinedTextField(
            value = preferredSlot,
            onValueChange = { preferredSlot = it },
            label = { Text("Preferred Appointment Time") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("booking_slot_input"),
          )
        }
        item {
          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Issue Description") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("booking_description_input"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        enabled = selectedService != null && description.trim().length >= 3 && serviceAddress.trim().length >= 3,
        onClick = {
          val svc = selectedService ?: return@Button
          val targetCustId = selectedCustomerRecord?.linkedUserId?.takeIf { it.isNotBlank() }
            ?: profile?.userId.orEmpty()
          onSubmit(
            targetCustId,
            customerNameInput.ifBlank { "Customer" },
            customerType,
            svc,
            selectedAppliance?.id,
            selectedAppliance?.let { "${it.categoryEnum.label}: ${it.brand} ${it.model} (${it.serialNumber})" },
            plumbingLocation.ifBlank { null },
            plumbingFixture.ifBlank { null },
            urgency,
            description,
            serviceAddress,
            preferredSlot,
          )
        },
        modifier = Modifier.testTag("submit_booking_button"),
      ) {
        Text("Submit Request")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun ReviewRequestDialog(
  request: ServiceRequest,
  onDismiss: () -> Unit,
  onAction: (RequestStatus, String) -> Unit,
) {
  var notes by remember { mutableStateOf(request.reviewNotes ?: "") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Review ${request.referenceCode}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("${request.serviceName} for ${request.customerName}", style = MaterialTheme.typography.titleSmall)
        Text(request.description, style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Review / Dispatch Notes") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (request.statusEnum == RequestStatus.NEW) {
          OutlinedButton(onClick = { onAction(RequestStatus.UNDER_REVIEW, notes) }) {
            Text("Mark Review")
          }
        }
        Button(
          onClick = { onAction(RequestStatus.APPROVED, notes) },
          modifier = Modifier.testTag("approve_request_button"),
        ) {
          Text("Approve")
        }
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(onClick = { onAction(RequestStatus.REJECTED, notes.ifBlank { "Rejected by manager" }) }) {
          Text("Reject", color = MaterialTheme.colorScheme.error)
        }
        TextButton(onClick = onDismiss) { Text("Close") }
      }
    },
  )
}

@Composable
private fun ConvertToJobDialog(
  request: ServiceRequest,
  services: List<ServiceItem>,
  technicians: List<TechnicianProfile>,
  onCheckConflicts: (List<String>, String) -> List<WorkOrderJob>,
  onDismiss: () -> Unit,
  onConfirm: (String, String, Double, List<TechnicianProfile>) -> Unit,
) {
  val baseFee = services.firstOrNull { it.id == request.serviceId }?.baseFee ?: 75.0
  var customerPhone by remember { mutableStateOf("555-0100") }
  var scheduledSlot by remember { mutableStateOf(request.preferredSlot) }
  var laborCostText by remember { mutableStateOf(baseFee.toString()) }
  val selectedTechIds = remember { mutableStateListOf<String>() }

  val selectedTechs = technicians.filter { it.id in selectedTechIds }
  val conflicts = remember(selectedTechs, scheduledSlot) {
    onCheckConflicts(selectedTechs.map { it.userId }, scheduledSlot)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Work Order (${request.referenceCode})") },
    text = {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
          OutlinedTextField(
            value = scheduledSlot,
            onValueChange = { scheduledSlot = it },
            label = { Text("Scheduled Appointment Slot") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          OutlinedTextField(
            value = customerPhone,
            onValueChange = { customerPhone = it },
            label = { Text("Customer Contact Phone") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          OutlinedTextField(
            value = laborCostText,
            onValueChange = { laborCostText = it },
            label = { Text("Estimated Labor Cost ($)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          Text("Assign Active Technicians (Employed / Freelance):", style = MaterialTheme.typography.labelMedium)
        }
        items(technicians) { tech ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = tech.id in selectedTechIds,
              onCheckedChange = { checked ->
                if (checked) selectedTechIds.add(tech.id) else selectedTechIds.remove(tech.id)
              },
            )
            Column(modifier = Modifier.weight(1f)) {
              Text("${tech.displayName} (${tech.typeEnum.label})", style = MaterialTheme.typography.bodyMedium)
              Text(tech.skills.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
        if (conflicts.isNotEmpty()) {
          item {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Filled.Warning, contentDescription = "Conflict warning", tint = MaterialTheme.colorScheme.error)
              Text(
                text = "Scheduling conflict with ${conflicts.joinToString { it.referenceCode }} at $scheduledSlot!",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(
            customerPhone,
            scheduledSlot,
            laborCostText.toDoubleOrNull() ?: baseFee,
            selectedTechs,
          )
        },
        modifier = Modifier.testTag("confirm_convert_job_button"),
      ) {
        Text("Create Work Order")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
