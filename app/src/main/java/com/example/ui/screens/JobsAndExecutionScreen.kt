package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.JobPartUsage
import com.example.domain.JobStatus
import com.example.domain.JobStatusHistory
import com.example.domain.SparePart
import com.example.domain.SsmsFinancialCalculator
import com.example.domain.TechnicianProfile
import com.example.domain.UserRole
import com.example.domain.WorkOrderJob
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SearchInputBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.toneForStatus

@Composable
fun JobsAndExecutionScreen(
  effectiveRole: UserRole,
  currentUserId: String,
  jobs: List<WorkOrderJob>,
  technicians: List<TechnicianProfile>,
  parts: List<SparePart>,
  selectedJobId: String?,
  selectedJobHistory: List<JobStatusHistory>,
  selectedJobParts: List<JobPartUsage>,
  onSelectJob: (String?) -> Unit,
  onCheckConflicts: (List<String>, String, String?) -> List<WorkOrderJob>,
  onAssignTechnicians: (WorkOrderJob, List<TechnicianProfile>, String) -> Unit,
  onUpdateJobExecution: (WorkOrderJob, JobStatus, Boolean, String, String, String, String, List<String>) -> Unit,
  onConsumePart: (WorkOrderJob, SparePart, Long) -> Unit,
  onSubmitReview: (WorkOrderJob, Long, String) -> Unit,
  onFindNearbySupply: (String) -> Unit = {},
) {
  val context = LocalContext.current
  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf<JobStatus?>(null) }
  var assignTarget by remember { mutableStateOf<WorkOrderJob?>(null) }
  var reviewTarget by remember { mutableStateOf<WorkOrderJob?>(null) }

  val visibleJobs = remember(jobs, effectiveRole, currentUserId, searchQuery, statusFilter) {
    jobs.filter { job ->
      val roleMatches =
        if (effectiveRole == UserRole.TECHNICIAN) currentUserId in job.assignedTechnicianUids || job.assignedTechnicianUids.isEmpty()
        else true
      val matchesStatus = statusFilter == null || job.statusEnum == statusFilter
      val q = searchQuery.trim().lowercase()
      val matchesSearch = q.isBlank() ||
        job.referenceCode.lowercase().contains(q) ||
        job.serviceName.lowercase().contains(q) ||
        job.customerName.lowercase().contains(q) ||
        job.assignedTechnicianNames.any { it.lowercase().contains(q) }
      roleMatches && matchesStatus && matchesSearch
    }
  }

  val selectedJob = remember(jobs, selectedJobId) { jobs.firstOrNull { it.id == selectedJobId } }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("jobs_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(
        title = if (effectiveRole == UserRole.TECHNICIAN) "Technician Field Jobs" else "Work Orders & Scheduling",
        subtitle = "Track status timeline, technician assignments, diagnosis & parts usage",
      )
    }

    item {
      SearchInputBar(
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        placeholder = "Search job ref, customer, service, or technician...",
        testTag = "job_search_input",
      )
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = statusFilter == null,
            onClick = { statusFilter = null },
            label = { Text("All (${visibleJobs.size})") },
          )
        }
        items(JobStatus.entries) { st ->
          FilterChip(
            selected = statusFilter == st,
            onClick = { statusFilter = if (statusFilter == st) null else st },
            label = { Text(st.label) },
          )
        }
      }
    }

    if (visibleJobs.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Filled.Build,
          title = "No work orders found",
          tip = "Approved service requests convert into work orders here.",
        )
      }
    } else {
      items(visibleJobs, key = { it.id }) { job ->
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          modifier =
            Modifier.fillMaxWidth()
              .clickable { onSelectJob(job.id) }
              .testTag("job_card_${job.referenceCode}"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(job.referenceCode, style = MaterialTheme.typography.titleMedium)
              StatusBadge(label = job.statusEnum.label, tone = toneForStatus(job.status))
            }
            Text(
              text = "${job.serviceName} (${job.categoryEnum.label})",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Customer: ${job.customerName} • ${job.serviceAddress}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "Slot: ${job.scheduledSlot} • Techs: ${job.assignedTechnicianNames.ifEmpty { listOf("Unassigned") }.joinToString(", ")}",
              style = MaterialTheme.typography.bodySmall,
            )
            Text(
              text = "Labor ${SsmsFinancialCalculator.formatCurrency(job.laborCost)} • Parts ${SsmsFinancialCalculator.formatCurrency(job.partsTotalCost)}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.secondary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              item {
                OutlinedButton(
                  onClick = { onSelectJob(job.id) },
                  modifier = Modifier.testTag("open_job_detail_${job.referenceCode}"),
                ) {
                  Text("Open Job")
                }
              }
              if (job.serviceAddress.isNotBlank()) {
                item {
                  OutlinedButton(
                    onClick = { openGoogleMapsQuery(context, job.serviceAddress) },
                    modifier = Modifier.testTag("directions_job_${job.referenceCode}"),
                  ) {
                    Icon(Icons.Filled.Directions, contentDescription = "Directions")
                    Text(" Map", modifier = Modifier.padding(start = 4.dp))
                  }
                }
                if (effectiveRole != UserRole.CUSTOMER) {
                  item {
                    OutlinedButton(
                      onClick = { onFindNearbySupply(job.serviceAddress) },
                      modifier = Modifier.testTag("supply_job_${job.referenceCode}"),
                    ) {
                      Icon(Icons.Filled.Storefront, contentDescription = "Nearby supply")
                      Text(" Supply", modifier = Modifier.padding(start = 4.dp))
                    }
                  }
                }
              }
              if (effectiveRole in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER) &&
                job.statusEnum !in setOf(JobStatus.PAID, JobStatus.CANCELLED, JobStatus.INVOICED)
              ) {
                item {
                  Button(
                    onClick = { assignTarget = job },
                    modifier = Modifier.testTag("assign_tech_btn_${job.referenceCode}"),
                  ) {
                    Icon(Icons.Filled.Engineering, contentDescription = null)
                    Text(" Assign", modifier = Modifier.padding(start = 4.dp))
                  }
                }
              }
              if (effectiveRole == UserRole.CUSTOMER &&
                job.statusEnum in setOf(JobStatus.COMPLETED, JobStatus.INVOICED, JobStatus.PAID)
              ) {
                item {
                  Button(onClick = { reviewTarget = job }) {
                    Icon(Icons.Filled.Star, contentDescription = null)
                    Text(" Rate Service", modifier = Modifier.padding(start = 4.dp))
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  selectedJob?.let { job ->
    JobExecutionDetailDialog(
      job = job,
      effectiveRole = effectiveRole,
      parts = parts.filter { it.active && it.quantityOnHand > 0L },
      history = selectedJobHistory,
      usedParts = selectedJobParts,
      onDismiss = { onSelectJob(null) },
      onUpdateExecution = { st, ack, diag, work, hold, comp, atts ->
        onUpdateJobExecution(job, st, ack, diag, work, hold, comp, atts)
      },
      onConsumePart = { part, qty -> onConsumePart(job, part, qty) },
    )
  }

  assignTarget?.let { job ->
    AssignTechnicianDialog(
      job = job,
      technicians = technicians.filter { it.active },
      onCheckConflicts = onCheckConflicts,
      onDismiss = { assignTarget = null },
      onConfirm = { techs, slot ->
        onAssignTechnicians(job, techs, slot)
        assignTarget = null
      },
    )
  }

  reviewTarget?.let { job ->
    SubmitReviewDialog(
      job = job,
      onDismiss = { reviewTarget = null },
      onSubmit = { rating, comment ->
        onSubmitReview(job, rating, comment)
        reviewTarget = null
      },
    )
  }
}

@Composable
private fun JobExecutionDetailDialog(
  job: WorkOrderJob,
  effectiveRole: UserRole,
  parts: List<SparePart>,
  history: List<JobStatusHistory>,
  usedParts: List<JobPartUsage>,
  onDismiss: () -> Unit,
  onUpdateExecution: (JobStatus, Boolean, String, String, String, String, List<String>) -> Unit,
  onConsumePart: (SparePart, Long) -> Unit,
) {
  val canExecute = effectiveRole in setOf(UserRole.TECHNICIAN, UserRole.ADMINISTRATOR, UserRole.MANAGER) &&
    job.statusEnum !in setOf(JobStatus.INVOICED, JobStatus.PAID, JobStatus.CANCELLED)

  var selectedStatus by remember(job.id, job.status) { mutableStateOf(job.statusEnum) }
  var acknowledged by remember(job.id) { mutableStateOf(job.assignmentAcknowledged) }
  var diagnosis by remember(job.id) { mutableStateOf(job.diagnosisNotes ?: "") }
  var workPerformed by remember(job.id) { mutableStateOf(job.workPerformed ?: "") }
  var holdReason by remember(job.id) { mutableStateOf(job.holdReason ?: "") }
  var completionSummary by remember(job.id) { mutableStateOf(job.completionSummary ?: "") }
  val attachments = remember(job.id) { mutableStateListOf<String>().apply { addAll(job.attachmentLabels) } }

  var selectedPart by remember(parts) { mutableStateOf(parts.firstOrNull()) }
  var partQtyText by remember { mutableStateOf("1") }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        attachments.add("Photo_${attachments.size + 1}:${uri.lastPathSegment ?: "image"}")
      }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${job.referenceCode} • ${job.serviceName}") },
    text = {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusBadge(label = job.statusEnum.label, tone = toneForStatus(job.status))
            Text(job.scheduledSlot, style = MaterialTheme.typography.bodySmall)
          }
          Text("Customer: ${job.customerName} (${job.customerPhone})", style = MaterialTheme.typography.bodySmall)
          Text("Address: ${job.serviceAddress}", style = MaterialTheme.typography.bodySmall)
          if (!job.applianceSummary.isNullOrBlank()) {
            Text("Appliance: ${job.applianceSummary}", style = MaterialTheme.typography.bodySmall)
          }
          Text("Issue: ${job.description}", style = MaterialTheme.typography.bodyMedium)
        }

        if (canExecute) {
          item {
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
              Checkbox(checked = acknowledged, onCheckedChange = { acknowledged = it })
              Text("Acknowledge Assignment", style = MaterialTheme.typography.bodyMedium)
            }
          }
          item {
            Text("Update Job Status:", style = MaterialTheme.typography.labelMedium)
            val options = listOf(
              JobStatus.IN_PROGRESS,
              JobStatus.ON_HOLD,
              JobStatus.WAITING_FOR_PARTS,
              JobStatus.COMPLETED,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(options) { st ->
                FilterChip(
                  selected = selectedStatus == st,
                  onClick = { selectedStatus = st },
                  label = { Text(st.label) },
                )
              }
            }
          }
          item {
            OutlinedTextField(
              value = diagnosis,
              onValueChange = { diagnosis = it },
              label = { Text("Diagnosis Notes") },
              minLines = 2,
              modifier = Modifier.fillMaxWidth().testTag("job_diagnosis_input"),
            )
          }
          item {
            OutlinedTextField(
              value = workPerformed,
              onValueChange = { workPerformed = it },
              label = { Text("Work Performed") },
              minLines = 2,
              modifier = Modifier.fillMaxWidth().testTag("job_work_input"),
            )
          }
          if (selectedStatus in setOf(JobStatus.ON_HOLD, JobStatus.WAITING_FOR_PARTS)) {
            item {
              OutlinedTextField(
                value = holdReason,
                onValueChange = { holdReason = it },
                label = { Text("Hold / Waiting for Parts Reason") },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
          item {
            OutlinedTextField(
              value = completionSummary,
              onValueChange = { completionSummary = it },
              label = { Text("Completion Summary (required to Complete)") },
              minLines = 2,
              modifier = Modifier.fillMaxWidth().testTag("job_completion_input"),
            )
          }
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Attachments (${attachments.size})", style = MaterialTheme.typography.labelMedium)
              OutlinedButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                modifier = Modifier.testTag("attach_job_photo_button"),
              ) {
                Icon(Icons.Filled.AddAPhoto, contentDescription = "Attach photo")
                Text(" Add Photo", modifier = Modifier.padding(start = 4.dp))
              }
            }
            if (attachments.isNotEmpty()) {
              Text(attachments.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
            }
          }

          if (parts.isNotEmpty()) {
            item {
              HorizontalDivider()
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Inventory, contentDescription = null)
                Text("Record Parts Used (Stock Transaction)", style = MaterialTheme.typography.titleSmall)
              }
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(parts) { part ->
                  FilterChip(
                    selected = selectedPart?.id == part.id,
                    onClick = { selectedPart = part },
                    label = { Text("${part.name} (${part.quantityOnHand})") },
                  )
                }
              }
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedTextField(
                  value = partQtyText,
                  onValueChange = { partQtyText = it },
                  label = { Text("Qty") },
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
                Button(
                  onClick = {
                    val p = selectedPart ?: return@Button
                    val qty = partQtyText.toLongOrNull() ?: 1L
                    if (qty > 0L) onConsumePart(p, qty)
                  },
                  modifier = Modifier.testTag("consume_part_button"),
                ) {
                  Text("Use Part")
                }
              }
            }
          }
        }

        if (usedParts.isNotEmpty()) {
          item {
            HorizontalDivider()
            Text("Parts Consumed (${usedParts.size})", style = MaterialTheme.typography.titleSmall)
          }
          items(usedParts) { up ->
            Text(
              "• ${up.partName} x${up.quantity} (${SsmsFinancialCalculator.formatCurrency(up.totalPrice)})",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }

        if (history.isNotEmpty()) {
          item {
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.History, contentDescription = null)
              Text("Status History", style = MaterialTheme.typography.titleSmall)
            }
          }
          items(history) { entry ->
            Text(
              "• ${entry.toStatus} by ${entry.actorName}: ${entry.note}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    },
    confirmButton = {
      if (canExecute) {
        Button(
          onClick = {
            onUpdateExecution(
              selectedStatus,
              acknowledged,
              diagnosis,
              workPerformed,
              holdReason,
              completionSummary,
              attachments.toList(),
            )
          },
          modifier = Modifier.testTag("save_job_execution_button"),
        ) {
          Text("Save Update")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
private fun AssignTechnicianDialog(
  job: WorkOrderJob,
  technicians: List<TechnicianProfile>,
  onCheckConflicts: (List<String>, String, String?) -> List<WorkOrderJob>,
  onDismiss: () -> Unit,
  onConfirm: (List<TechnicianProfile>, String) -> Unit,
) {
  var slot by remember { mutableStateOf(job.scheduledSlot) }
  val selectedIds = remember {
    mutableStateListOf<String>().apply {
      technicians.filter { it.userId in job.assignedTechnicianUids }.forEach { add(it.id) }
    }
  }
  val selectedTechs = technicians.filter { it.id in selectedIds }
  val conflicts = remember(selectedTechs, slot) {
    onCheckConflicts(selectedTechs.map { it.userId }, slot, job.id)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Assign & Schedule ${job.referenceCode}") },
    text = {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          OutlinedTextField(
            value = slot,
            onValueChange = { slot = it },
            label = { Text("Appointment Date & Time") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        items(technicians) { tech ->
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
              checked = tech.id in selectedIds,
              onCheckedChange = { checked ->
                if (checked) selectedIds.add(tech.id) else selectedIds.remove(tech.id)
              },
            )
            Column {
              Text("${tech.displayName} (${tech.typeEnum.label})", style = MaterialTheme.typography.bodyMedium)
              Text(
                "${if (tech.available) "Available" else "Busy"} • ${tech.skills.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        if (conflicts.isNotEmpty()) {
          item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.Warning, contentDescription = "Conflict", tint = MaterialTheme.colorScheme.error)
              Text(
                "Conflict: ${conflicts.joinToString { it.referenceCode }} already scheduled at $slot",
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
        enabled = selectedTechs.isNotEmpty(),
        onClick = { onConfirm(selectedTechs, slot) },
        modifier = Modifier.testTag("confirm_assign_tech_button"),
      ) {
        Text("Confirm Assignment")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun SubmitReviewDialog(
  job: WorkOrderJob,
  onDismiss: () -> Unit,
  onSubmit: (Long, String) -> Unit,
) {
  var rating by remember { mutableLongStateOf(5L) }
  var comment by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Rate ${job.referenceCode}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Service: ${job.serviceName}", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          (1L..5L).forEach { stars ->
            FilterChip(
              selected = rating == stars,
              onClick = { rating = stars },
              label = { Text("$stars★") },
            )
          }
        }
        OutlinedTextField(
          value = comment,
          onValueChange = { comment = it },
          label = { Text("Your Feedback") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onSubmit(rating, comment) }) { Text("Submit Rating") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
