package com.example

import com.example.domain.DashboardTicketEngine
import com.example.domain.InvoiceStatus
import com.example.domain.JobStatus
import com.example.domain.RequestStatus
import com.example.domain.ServiceCategory
import com.example.domain.ServiceRequest
import com.example.domain.SsmsConflictChecker
import com.example.domain.SsmsFinancialCalculator
import com.example.domain.SsmsStateMachine
import com.example.domain.TicketQueueFilter
import com.example.domain.UrgencyLevel
import com.example.domain.UserRole
import com.example.domain.WorkOrderJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun invoiceTotals_useDecimalPrecisionAndClampDiscount() {
    val calc =
      SsmsFinancialCalculator.calculateInvoiceTotals(
        laborTotal = 120.555,
        partsTotal = 45.10,
        taxRatePercent = 8.25,
        discountAmount = 10.00,
        amountPaid = 50.00,
      )
    assertEquals(120.56, calc.laborTotal, 0.001)
    assertEquals(45.10, calc.partsTotal, 0.001)
    assertEquals(165.66, calc.subtotal, 0.001)
    // Taxable base = 155.66; tax = 155.66 * 0.0825 = 12.84195 -> 12.84
    assertEquals(12.84, calc.taxAmount, 0.001)
    assertEquals(168.50, calc.totalAmount, 0.001)
    assertEquals(118.50, calc.outstandingBalance, 0.001)
  }

  @Test
  fun invoiceStatus_transitionsCorrectlyAfterPayment() {
    assertEquals(
      InvoiceStatus.PARTIALLY_PAID,
      SsmsFinancialCalculator.deriveInvoiceStatusAfterPayment(
        currentStatus = InvoiceStatus.ISSUED,
        totalAmount = 200.0,
        newAmountPaid = 75.0,
      ),
    )
    assertEquals(
      InvoiceStatus.PAID,
      SsmsFinancialCalculator.deriveInvoiceStatusAfterPayment(
        currentStatus = InvoiceStatus.PARTIALLY_PAID,
        totalAmount = 200.0,
        newAmountPaid = 200.0,
      ),
    )
    assertEquals(
      InvoiceStatus.VOID,
      SsmsFinancialCalculator.deriveInvoiceStatusAfterPayment(
        currentStatus = InvoiceStatus.VOID,
        totalAmount = 200.0,
        newAmountPaid = 200.0,
      ),
    )
  }

  @Test
  fun stateMachine_enforcesRequestAndJobRules() {
    assertTrue(SsmsStateMachine.canTransitionRequest(RequestStatus.NEW, RequestStatus.UNDER_REVIEW))
    assertFalse(SsmsStateMachine.canTransitionRequest(RequestStatus.REJECTED, RequestStatus.APPROVED))

    val unassignedJob = WorkOrderJob(id = "j1", status = JobStatus.NEW.name)
    assertTrue(SsmsStateMachine.validateJobTransition(unassignedJob, JobStatus.ASSIGNED).isFailure)

    val activeJob =
      WorkOrderJob(
        id = "j2",
        status = JobStatus.IN_PROGRESS.name,
        assignedTechnicianUids = listOf("tech1"),
        diagnosisNotes = "Bad inlet valve",
        workPerformed = "Replaced inlet valve",
        completionSummary = "Tested cycle clean",
      )
    assertTrue(SsmsStateMachine.validateJobTransition(activeJob, JobStatus.COMPLETED).isSuccess)

    val invoicedJob = WorkOrderJob(id = "j3", status = JobStatus.INVOICED.name, assignedTechnicianUids = listOf("tech1"))
    assertTrue(SsmsStateMachine.validateJobTransition(invoicedJob, JobStatus.PAID, hasVerifiedFullPayment = false).isFailure)
    assertTrue(SsmsStateMachine.validateJobTransition(invoicedJob, JobStatus.PAID, hasVerifiedFullPayment = true).isSuccess)
  }

  @Test
  fun conflictChecker_detectsOverlappingTechnicianSlot() {
    val existing =
      listOf(
        WorkOrderJob(
          id = "job_1",
          status = JobStatus.SCHEDULED.name,
          scheduledSlot = "2026-12-01 10:00",
          assignedTechnicianUids = listOf("tech_a", "tech_b"),
        ),
        WorkOrderJob(
          id = "job_2",
          status = JobStatus.COMPLETED.name,
          scheduledSlot = "2026-12-01 10:00",
          assignedTechnicianUids = listOf("tech_c"),
        ),
      )

    val conflicts =
      SsmsConflictChecker.findSchedulingConflicts(
        technicianUids = listOf("tech_b"),
        scheduledSlot = " 2026-12-01 10:00 ",
        existingJobs = existing,
      )
    assertEquals(1, conflicts.size)
    assertEquals("job_1", conflicts.first().id)

    val noConflictExcludingSelf =
      SsmsConflictChecker.findSchedulingConflicts(
        technicianUids = listOf("tech_b"),
        scheduledSlot = "2026-12-01 10:00",
        existingJobs = existing,
        excludeJobId = "job_1",
      )
    assertTrue(noConflictExcludingSelf.isEmpty())
  }

  @Test
  fun dashboardTicketEngine_filtersActiveRepairAndPlumbingTicketsByRole() {
    val requests = listOf(
      ServiceRequest(
        id = "r1",
        referenceCode = "SR-2026-1001",
        customerId = "cust_1",
        customerName = "Alice",
        serviceCategory = ServiceCategory.PLUMBING.name,
        serviceName = "Burst Pipe Repair",
        urgency = UrgencyLevel.EMERGENCY.name,
        status = RequestStatus.NEW.name,
        serviceAddress = "101 Oak St",
      ),
      ServiceRequest(
        id = "r2",
        referenceCode = "SR-2026-1002",
        customerId = "cust_2",
        customerName = "Bob",
        serviceCategory = ServiceCategory.APPLIANCE_REPAIR.name,
        serviceName = "Dryer Heating Fix",
        urgency = UrgencyLevel.NORMAL.name,
        status = RequestStatus.CONVERTED_TO_JOB.name,
        serviceAddress = "202 Pine Ave",
      ),
      ServiceRequest(
        id = "r3",
        referenceCode = "SR-2026-1003",
        customerId = "cust_2",
        customerName = "Bob",
        serviceCategory = ServiceCategory.APPLIANCE_REPAIR.name,
        serviceName = "Washer Spin Diagnostic",
        urgency = UrgencyLevel.HIGH.name,
        status = RequestStatus.APPROVED.name,
        serviceAddress = "202 Pine Ave",
      ),
    )

    val jobs = listOf(
      WorkOrderJob(
        id = "j1",
        referenceCode = "JOB-2026-2001",
        customerId = "cust_1",
        customerName = "Alice",
        serviceCategory = ServiceCategory.APPLIANCE_REPAIR.name,
        serviceName = "Fridge Compressor",
        status = JobStatus.IN_PROGRESS.name,
        assignedTechnicianUids = listOf("tech_1"),
        assignedTechnicianNames = listOf("Sam"),
        assignmentAcknowledged = false,
      ),
      WorkOrderJob(
        id = "j2",
        referenceCode = "JOB-2026-2002",
        customerId = "cust_2",
        customerName = "Bob",
        serviceCategory = ServiceCategory.PLUMBING.name,
        serviceName = "Water Heater Flush",
        status = JobStatus.COMPLETED.name,
        assignedTechnicianUids = listOf("tech_2"),
        assignedTechnicianNames = listOf("Lee"),
      ),
      WorkOrderJob(
        id = "j3",
        referenceCode = "JOB-2026-2003",
        customerId = "cust_1",
        customerName = "Alice",
        serviceCategory = ServiceCategory.PLUMBING.name,
        serviceName = "Sink Trap Replace",
        status = JobStatus.PAID.name,
        assignedTechnicianUids = listOf("tech_1"),
      ),
    )

    // Customer cust_1 sees only own active request r1 & active job j1 (not paid j3, not cust_2)
    val custTickets = DashboardTicketEngine.buildActiveTicketsForRole(
      role = UserRole.CUSTOMER,
      currentUserId = "cust_1",
      requests = requests,
      jobs = jobs,
    )
    assertEquals(listOf("SR-2026-1001", "JOB-2026-2001"), custTickets.map { it.referenceCode })

    // Technician tech_1 sees only assigned active job j1 (not paid j3, not requests)
    val techTickets = DashboardTicketEngine.buildActiveTicketsForRole(
      role = UserRole.TECHNICIAN,
      currentUserId = "tech_1",
      requests = requests,
      jobs = jobs,
    )
    assertEquals(listOf("JOB-2026-2001"), techTickets.map { it.referenceCode })
    assertTrue(techTickets.first().needsAttention)

    // Manager sees unconverted active requests (r1, r3) + active operational job (j1), prioritized by Emergency r1 first
    val managerTickets = DashboardTicketEngine.buildActiveTicketsForRole(
      role = UserRole.MANAGER,
      currentUserId = "mgr_1",
      requests = requests,
      jobs = jobs,
    )
    assertEquals(listOf("SR-2026-1001", "SR-2026-1003", "JOB-2026-2001"), managerTickets.map { it.referenceCode })

    // Plumbing filter narrows manager tickets strictly to Plumbing
    val managerPlumbing = DashboardTicketEngine.buildActiveTicketsForRole(
      role = UserRole.MANAGER,
      currentUserId = "mgr_1",
      requests = requests,
      jobs = jobs,
      categoryFilter = ServiceCategory.PLUMBING,
    )
    assertEquals(listOf("SR-2026-1001"), managerPlumbing.map { it.referenceCode })

    // Accountant sees completed billing job j2 + in-progress j1, with Needs Action filtering to j2
    val acctActionTickets = DashboardTicketEngine.buildActiveTicketsForRole(
      role = UserRole.ACCOUNTANT,
      currentUserId = "acct_1",
      requests = requests,
      jobs = jobs,
      queueFilter = TicketQueueFilter.NEEDS_ACTION,
    )
    assertEquals(listOf("JOB-2026-2002"), acctActionTickets.map { it.referenceCode })
  }
}
