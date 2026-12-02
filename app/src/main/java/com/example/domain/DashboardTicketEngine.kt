package com.example.domain

enum class TicketKind(val label: String) {
  REQUEST("Request"),
  WORK_ORDER("Work Order"),
}

enum class TicketQueueFilter(val label: String) {
  ALL("All Active"),
  NEEDS_ACTION("Needs Action"),
  REQUESTS("Requests"),
  WORK_ORDERS("Work Orders"),
}

data class DashboardTicket(
  val id: String,
  val kind: TicketKind,
  val referenceCode: String,
  val title: String,
  val category: ServiceCategory,
  val statusRaw: String,
  val statusLabel: String,
  val urgency: UrgencyLevel?,
  val customerName: String,
  val address: String,
  val scheduleSlot: String,
  val assignedTechNames: List<String>,
  val actionHint: String,
  val needsAttention: Boolean,
  val sortPriority: Int,
  val timestampSeconds: Long,
  val targetJobId: String? = null,
)

data class RoleTicketCounts(
  val totalActive: Int,
  val applianceCount: Int,
  val plumbingCount: Int,
  val needsActionCount: Int,
)

object DashboardTicketEngine {

  val ACTIVE_REQUEST_STATUSES = setOf(
    RequestStatus.NEW,
    RequestStatus.UNDER_REVIEW,
    RequestStatus.APPROVED,
  )

  val ACTIVE_OPERATIONAL_JOB_STATUSES = setOf(
    JobStatus.NEW,
    JobStatus.PENDING,
    JobStatus.ASSIGNED,
    JobStatus.SCHEDULED,
    JobStatus.IN_PROGRESS,
    JobStatus.ON_HOLD,
    JobStatus.WAITING_FOR_PARTS,
  )

  val ACTIVE_BILLING_JOB_STATUSES = setOf(
    JobStatus.COMPLETED,
    JobStatus.INVOICED,
  )

  fun buildActiveTicketsForRole(
    role: UserRole,
    currentUserId: String,
    requests: List<ServiceRequest>,
    jobs: List<WorkOrderJob>,
    invoices: List<Invoice> = emptyList(),
    categoryFilter: ServiceCategory? = null,
    queueFilter: TicketQueueFilter = TicketQueueFilter.ALL,
    searchQuery: String = "",
  ): List<DashboardTicket> {
    val unpaidJobIds =
      invoices
        .filter {
          it.statusEnum in setOf(InvoiceStatus.ISSUED, InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.OVERDUE)
        }
        .map { it.jobId }
        .toSet()

    val requestTickets =
      when (role) {
        UserRole.CUSTOMER ->
          requests
            .filter { req ->
              req.statusEnum in ACTIVE_REQUEST_STATUSES &&
                (currentUserId.isBlank() || req.customerId == currentUserId)
            }
            .map { mapRequestTicket(it, isStaff = false) }

        UserRole.MANAGER, UserRole.ADMINISTRATOR ->
          requests
            .filter { req -> req.statusEnum in ACTIVE_REQUEST_STATUSES }
            .map { mapRequestTicket(it, isStaff = true) }

        UserRole.TECHNICIAN, UserRole.ACCOUNTANT -> emptyList()
      }

    val jobTickets =
      when (role) {
        UserRole.CUSTOMER ->
          jobs
            .filter { job ->
              job.statusEnum in ACTIVE_OPERATIONAL_JOB_STATUSES &&
                (currentUserId.isBlank() || job.customerId == currentUserId)
            }
            .map { mapJobTicket(it, role, unpaidJobIds) }

        UserRole.TECHNICIAN ->
          jobs
            .filter { job ->
              job.statusEnum in ACTIVE_OPERATIONAL_JOB_STATUSES &&
                (currentUserId.isBlank() || currentUserId in job.assignedTechnicianUids)
            }
            .map { mapJobTicket(it, role, unpaidJobIds) }

        UserRole.MANAGER ->
          jobs
            .filter { job -> job.statusEnum in ACTIVE_OPERATIONAL_JOB_STATUSES }
            .map { mapJobTicket(it, role, unpaidJobIds) }

        UserRole.ACCOUNTANT ->
          jobs
            .filter { job ->
              job.statusEnum in ACTIVE_BILLING_JOB_STATUSES ||
                (job.statusEnum in setOf(JobStatus.IN_PROGRESS, JobStatus.WAITING_FOR_PARTS))
            }
            .map { mapJobTicket(it, role, unpaidJobIds) }

        UserRole.ADMINISTRATOR ->
          jobs
            .filter { job ->
              job.statusEnum in ACTIVE_OPERATIONAL_JOB_STATUSES || job.statusEnum == JobStatus.COMPLETED
            }
            .map { mapJobTicket(it, role, unpaidJobIds) }
      }

    val combined = (requestTickets + jobTickets)
      .filter { ticket ->
        val matchesCategory = categoryFilter == null || ticket.category == categoryFilter
        val matchesQueue =
          when (queueFilter) {
            TicketQueueFilter.ALL -> true
            TicketQueueFilter.NEEDS_ACTION -> ticket.needsAttention
            TicketQueueFilter.REQUESTS -> ticket.kind == TicketKind.REQUEST
            TicketQueueFilter.WORK_ORDERS -> ticket.kind == TicketKind.WORK_ORDER
          }
        val q = searchQuery.trim().lowercase()
        val matchesSearch =
          q.isBlank() ||
            ticket.referenceCode.lowercase().contains(q) ||
            ticket.title.lowercase().contains(q) ||
            ticket.customerName.lowercase().contains(q) ||
            ticket.address.lowercase().contains(q) ||
            ticket.statusLabel.lowercase().contains(q) ||
            ticket.assignedTechNames.any { it.lowercase().contains(q) }
        matchesCategory && matchesQueue && matchesSearch
      }

    return combined.sortedWith(
      compareBy<DashboardTicket> { it.sortPriority }
        .thenByDescending { it.needsAttention }
        .thenByDescending { it.timestampSeconds }
        .thenBy { it.referenceCode }
    )
  }

  fun summarizeCounts(tickets: List<DashboardTicket>): RoleTicketCounts =
    RoleTicketCounts(
      totalActive = tickets.size,
      applianceCount = tickets.count { it.category == ServiceCategory.APPLIANCE_REPAIR },
      plumbingCount = tickets.count { it.category == ServiceCategory.PLUMBING },
      needsActionCount = tickets.count { it.needsAttention },
    )

  private fun mapRequestTicket(req: ServiceRequest, isStaff: Boolean): DashboardTicket {
    val urgency = req.urgencyEnum
    val needsAction =
      if (isStaff) req.statusEnum in ACTIVE_REQUEST_STATUSES
      else req.statusEnum == RequestStatus.APPROVED

    val actionHint =
      if (isStaff) {
        when (req.statusEnum) {
          RequestStatus.NEW -> "Review intake request"
          RequestStatus.UNDER_REVIEW -> "Complete manager review"
          RequestStatus.APPROVED -> "Convert to work order"
          else -> "Inspect request"
        }
      } else {
        when (req.statusEnum) {
          RequestStatus.NEW -> "Submitted — awaiting triage"
          RequestStatus.UNDER_REVIEW -> "Under dispatcher review"
          RequestStatus.APPROVED -> "Approved — scheduling visit"
          else -> "View booking"
        }
      }

    val urgencyPriority =
      when (urgency) {
        UrgencyLevel.EMERGENCY -> 0
        UrgencyLevel.HIGH -> 1
        UrgencyLevel.NORMAL -> 3
        UrgencyLevel.LOW -> 4
      }

    return DashboardTicket(
      id = "req_${req.id}",
      kind = TicketKind.REQUEST,
      referenceCode = req.referenceCode,
      title = req.serviceName.ifBlank { req.categoryEnum.label },
      category = req.categoryEnum,
      statusRaw = req.status,
      statusLabel = req.statusEnum.label,
      urgency = urgency,
      customerName = req.customerName,
      address = req.serviceAddress,
      scheduleSlot = req.preferredSlot,
      assignedTechNames = emptyList(),
      actionHint = actionHint,
      needsAttention = needsAction,
      sortPriority = urgencyPriority,
      timestampSeconds = req.updatedAt?.seconds ?: req.createdAt?.seconds ?: 0L,
      targetJobId = null,
    )
  }

  private fun mapJobTicket(
    job: WorkOrderJob,
    role: UserRole,
    unpaidJobIds: Set<String>,
  ): DashboardTicket {
    val status = job.statusEnum
    val hasUnpaidInvoice = job.id in unpaidJobIds

    val (needsAction, hint, priority) =
      when (role) {
        UserRole.TECHNICIAN -> {
          val unack = !job.assignmentAcknowledged
          val onHoldOrParts = status in setOf(JobStatus.ON_HOLD, JobStatus.WAITING_FOR_PARTS)
          val actionLabel =
            when {
              unack -> "Acknowledge assignment"
              status == JobStatus.IN_PROGRESS -> "Log diagnosis, parts & close"
              onHoldOrParts -> "Resolve hold / parts wait"
              else -> "Open field work order"
            }
          Triple(unack || status in setOf(JobStatus.ASSIGNED, JobStatus.SCHEDULED), actionLabel, if (unack) 1 else 2)
        }

        UserRole.ACCOUNTANT -> {
          val readyToBill = status == JobStatus.COMPLETED
          val awaitingPay = status == JobStatus.INVOICED && hasUnpaidInvoice
          val actionLabel =
            when {
              readyToBill -> "Issue invoice (${SsmsFinancialCalculator.formatCurrency(job.laborCost + job.partsTotalCost)})"
              awaitingPay -> "Record / verify payment"
              status == JobStatus.INVOICED -> "Review issued invoice"
              else -> "Active job — accruing costs"
            }
          Triple(readyToBill || awaitingPay, actionLabel, if (readyToBill) 1 else if (awaitingPay) 2 else 4)
        }

        UserRole.CUSTOMER -> {
          val hold = status in setOf(JobStatus.ON_HOLD, JobStatus.WAITING_FOR_PARTS)
          val actionLabel =
            when (status) {
              JobStatus.IN_PROGRESS -> "Technician actively working"
              JobStatus.SCHEDULED, JobStatus.ASSIGNED -> "Visit scheduled (${job.scheduledSlot})"
              JobStatus.WAITING_FOR_PARTS -> "Waiting on replacement parts"
              JobStatus.ON_HOLD -> "Job on hold — check notes"
              else -> "Track work order"
            }
          Triple(hold || status == JobStatus.IN_PROGRESS, actionLabel, if (status == JobStatus.IN_PROGRESS) 2 else 3)
        }

        UserRole.MANAGER, UserRole.ADMINISTRATOR -> {
          val unassigned = job.assignedTechnicianUids.isEmpty()
          val stalled = status in setOf(JobStatus.ON_HOLD, JobStatus.WAITING_FOR_PARTS)
          val actionLabel =
            when {
              unassigned -> "Assign technician"
              stalled -> "Follow up: ${status.label}"
              status == JobStatus.COMPLETED -> "Ready for invoicing"
              else -> "Track dispatch & execution"
            }
          val p =
            when {
              unassigned -> 1
              stalled -> 2
              status == JobStatus.IN_PROGRESS -> 3
              else -> 4
            }
          Triple(unassigned || stalled || status == JobStatus.COMPLETED, actionLabel, p)
        }
      }

    return DashboardTicket(
      id = "job_${job.id}",
      kind = TicketKind.WORK_ORDER,
      referenceCode = job.referenceCode,
      title = job.serviceName.ifBlank { job.categoryEnum.label },
      category = job.categoryEnum,
      statusRaw = job.status,
      statusLabel = job.statusEnum.label,
      urgency = null,
      customerName = job.customerName,
      address = job.serviceAddress,
      scheduleSlot = job.scheduledSlot,
      assignedTechNames = job.assignedTechnicianNames,
      actionHint = hint,
      needsAttention = needsAction,
      sortPriority = priority,
      timestampSeconds = job.updatedAt?.seconds ?: job.createdAt?.seconds ?: 0L,
      targetJobId = job.id,
    )
  }
}
