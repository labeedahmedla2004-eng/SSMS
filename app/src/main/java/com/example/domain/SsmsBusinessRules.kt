package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

data class InvoiceCalculation(
  val laborTotal: Double,
  val partsTotal: Double,
  val subtotal: Double,
  val taxAmount: Double,
  val discountAmount: Double,
  val totalAmount: Double,
  val outstandingBalance: Double,
)

object SsmsFinancialCalculator {
  private val HUNDRED = BigDecimal("100")

  fun roundMoney(value: Double): Double =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()

  fun calculateInvoiceTotals(
    laborTotal: Double,
    partsTotal: Double,
    taxRatePercent: Double,
    discountAmount: Double,
    amountPaid: Double = 0.0,
  ): InvoiceCalculation {
    val labor = BigDecimal.valueOf(laborTotal).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    val parts = BigDecimal.valueOf(partsTotal).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    val subtotal = labor.add(parts).setScale(2, RoundingMode.HALF_UP)

    val discount = BigDecimal.valueOf(discountAmount).max(BigDecimal.ZERO).min(subtotal).setScale(2, RoundingMode.HALF_UP)
    val taxableBase = subtotal.subtract(discount).max(BigDecimal.ZERO)
    val taxRate = BigDecimal.valueOf(taxRatePercent).max(BigDecimal.ZERO).min(HUNDRED)
    val taxAmount = taxableBase.multiply(taxRate).divide(HUNDRED, 2, RoundingMode.HALF_UP)
    val total = taxableBase.add(taxAmount).setScale(2, RoundingMode.HALF_UP)
    val paid = BigDecimal.valueOf(amountPaid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    val outstanding = total.subtract(paid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)

    return InvoiceCalculation(
      laborTotal = labor.toDouble(),
      partsTotal = parts.toDouble(),
      subtotal = subtotal.toDouble(),
      taxAmount = taxAmount.toDouble(),
      discountAmount = discount.toDouble(),
      totalAmount = total.toDouble(),
      outstandingBalance = outstanding.toDouble(),
    )
  }

  fun deriveInvoiceStatusAfterPayment(
    currentStatus: InvoiceStatus,
    totalAmount: Double,
    newAmountPaid: Double,
  ): InvoiceStatus {
    if (currentStatus == InvoiceStatus.VOID) return InvoiceStatus.VOID
    val total = BigDecimal.valueOf(totalAmount).setScale(2, RoundingMode.HALF_UP)
    val paid = BigDecimal.valueOf(newAmountPaid).setScale(2, RoundingMode.HALF_UP)
    return when {
      paid >= total && total > BigDecimal.ZERO -> InvoiceStatus.PAID
      paid > BigDecimal.ZERO -> InvoiceStatus.PARTIALLY_PAID
      currentStatus == InvoiceStatus.DRAFT -> InvoiceStatus.ISSUED
      else -> currentStatus
    }
  }

  fun formatCurrency(amount: Double): String =
    String.format(Locale.US, "$%,.2f", roundMoney(amount))
}

object SsmsStateMachine {
  fun canTransitionRequest(from: RequestStatus, to: RequestStatus): Boolean {
    if (from == to) return false
    return when (from) {
      RequestStatus.NEW -> to in setOf(
        RequestStatus.UNDER_REVIEW,
        RequestStatus.APPROVED,
        RequestStatus.REJECTED,
        RequestStatus.CANCELLED,
      )
      RequestStatus.UNDER_REVIEW -> to in setOf(
        RequestStatus.APPROVED,
        RequestStatus.REJECTED,
        RequestStatus.CANCELLED,
      )
      RequestStatus.APPROVED -> to in setOf(
        RequestStatus.CONVERTED_TO_JOB,
        RequestStatus.CANCELLED,
      )
      RequestStatus.CONVERTED_TO_JOB,
      RequestStatus.REJECTED,
      RequestStatus.CANCELLED -> false
    }
  }

  fun validateJobTransition(
    job: WorkOrderJob,
    to: JobStatus,
    hasVerifiedFullPayment: Boolean = false,
  ): Result<Unit> {
    val from = job.statusEnum
    if (from == JobStatus.CANCELLED || from == JobStatus.PAID) {
      return Result.failure(IllegalStateException("Terminal job status ${from.label} cannot transition."))
    }
    if (to == JobStatus.PAID && !hasVerifiedFullPayment) {
      return Result.failure(
        IllegalStateException("BR-12: Job cannot be marked Paid without verified invoice payment covering amount due.")
      )
    }
    if (to in setOf(JobStatus.ASSIGNED, JobStatus.SCHEDULED, JobStatus.IN_PROGRESS) &&
      job.assignedTechnicianUids.isEmpty()
    ) {
      return Result.failure(
        IllegalStateException("BR-04: Assign at least one active technician before moving job to ${to.label}.")
      )
    }
    if (to == JobStatus.COMPLETED &&
      (job.diagnosisNotes.isNullOrBlank() || job.workPerformed.isNullOrBlank() || job.completionSummary.isNullOrBlank())
    ) {
      return Result.failure(
        IllegalStateException("BR-07: Diagnosis, work performed, and completion summary are required before Completed.")
      )
    }
    if ((to == JobStatus.ON_HOLD || to == JobStatus.WAITING_FOR_PARTS) && job.holdReason.isNullOrBlank()) {
      return Result.failure(
        IllegalStateException("Please provide a reason before putting job on ${to.label}.")
      )
    }
    val allowedTargets = when (from) {
      JobStatus.NEW -> setOf(JobStatus.PENDING, JobStatus.ASSIGNED, JobStatus.SCHEDULED, JobStatus.CANCELLED)
      JobStatus.PENDING -> setOf(JobStatus.ASSIGNED, JobStatus.SCHEDULED, JobStatus.CANCELLED)
      JobStatus.ASSIGNED -> setOf(JobStatus.SCHEDULED, JobStatus.IN_PROGRESS, JobStatus.ON_HOLD, JobStatus.CANCELLED)
      JobStatus.SCHEDULED -> setOf(JobStatus.ASSIGNED, JobStatus.IN_PROGRESS, JobStatus.ON_HOLD, JobStatus.CANCELLED)
      JobStatus.IN_PROGRESS -> setOf(JobStatus.ON_HOLD, JobStatus.WAITING_FOR_PARTS, JobStatus.COMPLETED, JobStatus.CANCELLED)
      JobStatus.ON_HOLD -> setOf(JobStatus.SCHEDULED, JobStatus.IN_PROGRESS, JobStatus.WAITING_FOR_PARTS, JobStatus.CANCELLED)
      JobStatus.WAITING_FOR_PARTS -> setOf(JobStatus.IN_PROGRESS, JobStatus.ON_HOLD, JobStatus.CANCELLED)
      JobStatus.COMPLETED -> setOf(JobStatus.INVOICED)
      JobStatus.INVOICED -> setOf(JobStatus.PAID)
      JobStatus.PAID, JobStatus.CANCELLED -> emptySet()
    }
    return if (to in allowedTargets) {
      Result.success(Unit)
    } else {
      Result.failure(IllegalStateException("Invalid job transition from ${from.label} to ${to.label}."))
    }
  }
}

object SsmsConflictChecker {
  fun findSchedulingConflicts(
    technicianUids: List<String>,
    scheduledSlot: String,
    existingJobs: List<WorkOrderJob>,
    excludeJobId: String? = null,
  ): List<WorkOrderJob> {
    val normalizedSlot = scheduledSlot.trim().lowercase()
    if (normalizedSlot.isBlank() || technicianUids.isEmpty()) return emptyList()
    val techSet = technicianUids.toSet()
    val activeStatuses = setOf(
      JobStatus.ASSIGNED,
      JobStatus.SCHEDULED,
      JobStatus.IN_PROGRESS,
      JobStatus.ON_HOLD,
      JobStatus.WAITING_FOR_PARTS,
    )
    return existingJobs.filter { job ->
      job.id != excludeJobId &&
        job.statusEnum in activeStatuses &&
        job.scheduledSlot.trim().lowercase() == normalizedSlot &&
        job.assignedTechnicianUids.any { it in techSet }
    }
  }
}

object SsmsReferenceGenerator {
  fun nextCode(prefix: String): String {
    val year = Calendar.getInstance().get(Calendar.YEAR)
    val suffix = Random.nextInt(1000, 9999)
    return "$prefix-$year-$suffix"
  }
}
