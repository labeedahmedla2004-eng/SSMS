package com.example

import com.example.domain.InvoiceStatus
import com.example.domain.JobStatus
import com.example.domain.RequestStatus
import com.example.domain.SsmsConflictChecker
import com.example.domain.SsmsFinancialCalculator
import com.example.domain.SsmsStateMachine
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
}
