package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.Expense
import com.example.domain.ExpenseCategory
import com.example.domain.InventoryTransaction
import com.example.domain.InventoryTxType
import com.example.domain.Invoice
import com.example.domain.InvoiceStatus
import com.example.domain.JobStatus
import com.example.domain.PartCategory
import com.example.domain.Payment
import com.example.domain.PaymentMethod
import com.example.domain.PaymentStatus
import com.example.domain.ServiceCategory
import com.example.domain.ServiceItem
import com.example.domain.SparePart
import com.example.domain.SsmsFinancialCalculator
import com.example.domain.SsmsReferenceGenerator
import com.example.domain.Supplier
import com.example.domain.TechnicianProfile
import com.example.domain.TechnicianType
import com.example.domain.UserRole
import com.example.domain.WarrantyClaim
import com.example.domain.WarrantyClaimStatus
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

class InventoryAndFinanceRepository(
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

  fun observeParts(includeInactive: Boolean): Flow<List<SparePart>> {
    val query =
      if (includeInactive && isBootstrappedAdmin()) db.collection("parts")
      else db.collection("parts").whereEqualTo("active", true)
    return query.snapshots().map { snap ->
      snap.toObjects(SparePart::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedBy { it.name }
    }
  }

  fun observeInventoryTransactions(uid: String): Flow<List<InventoryTransaction>> {
    val query =
      if (isBootstrappedAdmin()) db.collection("inventory_transactions")
      else db.collection("inventory_transactions").whereArrayContains("staffUids", uid)
    return query.snapshots().map { snap ->
      snap.toObjects(InventoryTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
  }

  fun observeSuppliers(uid: String): Flow<List<Supplier>> {
    val query =
      if (isBootstrappedAdmin()) db.collection("suppliers")
      else db.collection("suppliers").whereArrayContains("staffUids", uid)
    return query.snapshots().map { snap ->
      snap.toObjects(Supplier::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedBy { it.name }
    }
  }

  fun observeInvoices(role: UserRole, uid: String): Flow<List<Invoice>> {
    val query =
      when {
        isBootstrappedAdmin() -> db.collection("invoices")
        role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT) ->
          db.collection("invoices").whereArrayContains("staffUids", uid)
        else -> db.collection("invoices").whereEqualTo("customerId", uid)
      }
    return query.snapshots().map { snap ->
      snap.toObjects(Invoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
  }

  fun observePayments(role: UserRole, uid: String): Flow<List<Payment>> {
    val query =
      when {
        isBootstrappedAdmin() -> db.collection("payments")
        role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT) ->
          db.collection("payments").whereArrayContains("staffUids", uid)
        else -> db.collection("payments").whereEqualTo("customerId", uid)
      }
    return query.snapshots().map { snap ->
      snap.toObjects(Payment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
  }

  fun observeExpenses(uid: String): Flow<List<Expense>> {
    val query =
      if (isBootstrappedAdmin()) db.collection("expenses")
      else db.collection("expenses").whereArrayContains("staffUids", uid)
    return query.snapshots().map { snap ->
      snap.toObjects(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
  }

  fun observeWarrantyClaims(role: UserRole, uid: String): Flow<List<WarrantyClaim>> {
    val query =
      when {
        isBootstrappedAdmin() -> db.collection("warranty_claims")
        role in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT) ->
          db.collection("warranty_claims").whereArrayContains("staffUids", uid)
        else -> db.collection("warranty_claims").whereEqualTo("customerId", uid)
      }
    return query.snapshots().map { snap ->
      snap.toObjects(WarrantyClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
  }

  suspend fun createPart(
    sku: String,
    name: String,
    description: String,
    category: PartCategory,
    initialQuantity: Long,
    minimumStock: Long,
    unitCost: Double,
    unitPrice: Double,
    supplierId: String?,
    supplierName: String?,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(sku.isNotBlank() && name.isNotBlank() && initialQuantity >= 0 && unitCost >= 0 && unitPrice >= 0) {
        "Invalid spare part details."
      }
      val partRef = db.collection("parts").document()
      val part =
        SparePart(
          sku = sku.trim().take(60),
          name = name.trim().take(120),
          description = description.trim().take(500),
          category = category.name,
          quantityOnHand = initialQuantity,
          minimumStock = minimumStock.coerceAtLeast(0L),
          unitCost = SsmsFinancialCalculator.roundMoney(unitCost),
          unitPrice = SsmsFinancialCalculator.roundMoney(unitPrice),
          supplierId = supplierId?.takeIf { it.isNotBlank() },
          supplierName = supplierName?.takeIf { it.isNotBlank() },
          active = true,
          staffUids = listOf(uid),
        )
      db.runBatch { batch ->
        batch.set(partRef, part.toCreateMap())
        if (initialQuantity > 0L) {
          val txRef = db.collection("inventory_transactions").document()
          batch.set(
            txRef,
            mapOf(
              "partId" to partRef.id,
              "partName" to part.name,
              "transactionType" to InventoryTxType.PURCHASE.name,
              "quantityDelta" to initialQuantity,
              "balanceAfter" to initialQuantity,
              "note" to "Initial stock registration",
              "actorUid" to uid,
              "staffUids" to listOf(uid),
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "parts")
      Result.failure(e)
    }

  suspend fun adjustStockTransaction(
    partId: String,
    delta: Long,
    txType: InventoryTxType,
    note: String,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(delta != 0L) { "Stock adjustment quantity must be non-zero." }
      val partRef = db.collection("parts").document(partId)
      val txRef = db.collection("inventory_transactions").document()

      db.runTransaction { tx ->
        val snap = tx.get(partRef)
        val currentQty = snap.getLong("quantityOnHand") ?: 0L
        val partName = snap.getString("name") ?: "Spare Part"
        val staffUids = (snap.get("staffUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        val newQty = currentQty + delta
        if (newQty < 0L) {
          throw IllegalStateException("BR-09: Insufficient stock ($currentQty available) for deduction.")
        }
        tx.update(
          partRef,
          mapOf(
            "quantityOnHand" to newQty,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.set(
          txRef,
          mapOf(
            "partId" to partId,
            "partName" to partName,
            "transactionType" to txType.name,
            "quantityDelta" to delta,
            "balanceAfter" to newQty,
            "note" to note.ifBlank { txType.label }.take(300),
            "actorUid" to uid,
            "staffUids" to (staffUids + uid).distinct().take(20),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "parts/$partId")
      Result.failure(e)
    }

  suspend fun recordJobPartUsageTransaction(
    job: WorkOrderJob,
    partId: String,
    quantity: Long,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(quantity > 0L) { "Quantity must be greater than zero." }
      val partRef = db.collection("parts").document(partId)
      val jobRef = db.collection("jobs").document(job.id)
      val jobPartRef = jobRef.collection("job_parts").document()
      val txRef = db.collection("inventory_transactions").document()

      db.runTransaction { tx ->
        val partSnap = tx.get(partRef)
        val jobSnap = tx.get(jobRef)
        val currentStock = partSnap.getLong("quantityOnHand") ?: 0L
        if (currentStock < quantity) {
          throw IllegalStateException("BR-09: Insufficient stock ($currentStock on hand, requested $quantity).")
        }
        val partName = partSnap.getString("name") ?: "Part"
        val unitPrice = SsmsFinancialCalculator.roundMoney(partSnap.getDouble("unitPrice") ?: 0.0)
        val lineTotal = SsmsFinancialCalculator.roundMoney(unitPrice * quantity)
        val currentPartsTotal = jobSnap.getDouble("partsTotalCost") ?: 0.0
        val newPartsTotal = SsmsFinancialCalculator.roundMoney(currentPartsTotal + lineTotal)
        val newStock = currentStock - quantity
        val staffUids = (job.staffUids + uid).distinct().take(20)

        tx.update(
          partRef,
          mapOf(
            "quantityOnHand" to newStock,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          jobRef,
          mapOf(
            "partsTotalCost" to newPartsTotal,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.set(
          jobPartRef,
          mapOf(
            "partId" to partId,
            "partName" to partName,
            "quantity" to quantity,
            "unitPrice" to unitPrice,
            "totalPrice" to lineTotal,
            "recordedByUid" to uid,
            "customerId" to job.customerId,
            "assignedTechnicianUids" to job.assignedTechnicianUids.take(10),
            "staffUids" to staffUids,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.set(
          txRef,
          mapOf(
            "partId" to partId,
            "partName" to partName,
            "transactionType" to InventoryTxType.JOB_USAGE.name,
            "quantityDelta" to -quantity,
            "balanceAfter" to newStock,
            "jobId" to job.id,
            "note" to "Used on ${job.referenceCode}",
            "actorUid" to uid,
            "staffUids" to staffUids,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "jobs/${job.id}/job_parts")
      Result.failure(e)
    }

  suspend fun createSupplier(
    name: String,
    contactPerson: String,
    phone: String,
    email: String,
    category: String,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(name.isNotBlank()) { "Supplier name is required." }
      val docRef = db.collection("suppliers").document()
      val supplier =
        Supplier(
          name = name.trim().take(120),
          contactPerson = contactPerson.trim().take(120),
          phone = phone.trim().take(40),
          email = email.trim().take(200),
          category = category.trim().take(80),
          active = true,
          staffUids = listOf(uid),
        )
      docRef.set(supplier.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "suppliers")
      Result.failure(e)
    }

  suspend fun createInvoiceForJob(
    job: WorkOrderJob,
    taxRatePercent: Double,
    discountAmount: Double,
    issueImmediately: Boolean,
  ): Result<Invoice> =
    try {
      val uid = requireUserId()
      check(job.statusEnum == JobStatus.COMPLETED || job.statusEnum == JobStatus.INVOICED) {
        "Invoices can only be issued for completed jobs."
      }
      val calc =
        SsmsFinancialCalculator.calculateInvoiceTotals(
          laborTotal = job.laborCost,
          partsTotal = job.partsTotalCost,
          taxRatePercent = taxRatePercent,
          discountAmount = discountAmount,
        )
      val status = if (issueImmediately) InvoiceStatus.ISSUED else InvoiceStatus.DRAFT
      val invRef = db.collection("invoices").document()
      val lines = buildList {
        add("${job.serviceName} Labor: ${SsmsFinancialCalculator.formatCurrency(calc.laborTotal)}")
        if (calc.partsTotal > 0.0) {
          add("Parts & Materials: ${SsmsFinancialCalculator.formatCurrency(calc.partsTotal)}")
        }
        if (calc.discountAmount > 0.0) {
          add("Discount: -${SsmsFinancialCalculator.formatCurrency(calc.discountAmount)}")
        }
        add("Tax (${taxRatePercent}%): ${SsmsFinancialCalculator.formatCurrency(calc.taxAmount)}")
      }
      val staffList = (job.staffUids + uid).distinct().take(20)
      val invoice =
        Invoice(
          id = invRef.id,
          referenceCode = SsmsReferenceGenerator.nextCode("INV"),
          jobId = job.id,
          jobReference = job.referenceCode,
          customerId = job.customerId,
          customerName = job.customerName,
          laborTotal = calc.laborTotal,
          partsTotal = calc.partsTotal,
          subtotal = calc.subtotal,
          taxRatePercent = taxRatePercent,
          taxAmount = calc.taxAmount,
          discountAmount = calc.discountAmount,
          totalAmount = calc.totalAmount,
          amountPaid = 0.0,
          outstandingBalance = calc.outstandingBalance,
          status = status.name,
          lineItemsSummary = lines,
          issuedByUid = uid,
          staffUids = staffList,
        )
      val jobRef = db.collection("jobs").document(job.id)
      db.runBatch { batch ->
        batch.set(invRef, invoice.toCreateMap())
        if (issueImmediately && job.statusEnum == JobStatus.COMPLETED) {
          batch.update(
            jobRef,
            mapOf(
              "status" to JobStatus.INVOICED.name,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }.await()
      Result.success(invoice)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "invoices")
      Result.failure(e)
    }

  suspend fun recordPayment(
    invoice: Invoice,
    amount: Double,
    method: PaymentMethod,
    transactionReference: String,
    note: String?,
    isAccountantActor: Boolean,
  ): Result<PaymentStatus> =
    try {
      val uid = requireUserId()
      val roundedAmount = SsmsFinancialCalculator.roundMoney(amount)
      require(roundedAmount > 0.0) { "Payment amount must be greater than zero." }
      require(roundedAmount <= invoice.outstandingBalance + 0.001) {
        "Payment exceeds outstanding balance (${SsmsFinancialCalculator.formatCurrency(invoice.outstandingBalance)})."
      }
      require(invoice.statusEnum != InvoiceStatus.VOID && invoice.statusEnum != InvoiceStatus.PAID) {
        "Invoice ${invoice.referenceCode} is already ${invoice.statusEnum.label}."
      }
      val initialStatus =
        when {
          method == PaymentMethod.CASH && isAccountantActor -> PaymentStatus.CONFIRMED
          method == PaymentMethod.BANK_TRANSFER -> PaymentStatus.PENDING_VERIFICATION
          else -> PaymentStatus.PENDING
        }

      val payRef = db.collection("payments").document()
      val invRef = db.collection("invoices").document(invoice.id)
      val jobRef = db.collection("jobs").document(invoice.jobId)
      val refCode = transactionReference.ifBlank { SsmsReferenceGenerator.nextCode("PAY") }.take(100)
      val staffList = (invoice.staffUids + uid).distinct().take(20)

      db.runTransaction { tx ->
        val invSnap = tx.get(invRef)
        val currentPaid = invSnap.getDouble("amountPaid") ?: 0.0
        val totalDue = invSnap.getDouble("totalAmount") ?: invoice.totalAmount
        val curStatus = InvoiceStatus.fromRaw(invSnap.getString("status"))

        val payment =
          Payment(
            invoiceId = invoice.id,
            invoiceReference = invoice.referenceCode,
            jobId = invoice.jobId,
            customerId = invoice.customerId,
            amount = roundedAmount,
            method = method.name,
            status = initialStatus.name,
            transactionReference = refCode,
            recordedByUid = uid,
            verifiedByUid = if (initialStatus == PaymentStatus.CONFIRMED) uid else null,
            note = note?.trim()?.take(300),
            staffUids = staffList,
          )
        tx.set(payRef, payment.toCreateMap())

        if (initialStatus == PaymentStatus.CONFIRMED) {
          val newPaid = SsmsFinancialCalculator.roundMoney(currentPaid + roundedAmount)
          val newBalance = SsmsFinancialCalculator.roundMoney((totalDue - newPaid).coerceAtLeast(0.0))
          val derivedStatus = SsmsFinancialCalculator.deriveInvoiceStatusAfterPayment(curStatus, totalDue, newPaid)
          tx.update(
            invRef,
            mapOf(
              "amountPaid" to newPaid,
              "outstandingBalance" to newBalance,
              "status" to derivedStatus.name,
              "staffUids" to staffList,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          if (derivedStatus == InvoiceStatus.PAID) {
            tx.update(
              jobRef,
              mapOf(
                "status" to JobStatus.PAID.name,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
      }.await()
      Result.success(initialStatus)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "payments")
      Result.failure(e)
    }

  suspend fun verifyPendingPayment(payment: Payment, approve: Boolean): Result<Unit> =
    try {
      val uid = requireUserId()
      val payRef = db.collection("payments").document(payment.id)
      val invRef = db.collection("invoices").document(payment.invoiceId)
      val jobRef = db.collection("jobs").document(payment.jobId)

      db.runTransaction { tx ->
        val invSnap = tx.get(invRef)
        val currentPaid = invSnap.getDouble("amountPaid") ?: 0.0
        val totalDue = invSnap.getDouble("totalAmount") ?: 0.0
        val curStatus = InvoiceStatus.fromRaw(invSnap.getString("status"))
        val newPayStatus = if (approve) PaymentStatus.CONFIRMED else PaymentStatus.FAILED
        val staffList = (payment.staffUids + uid).distinct().take(20)

        tx.update(
          payRef,
          mapOf(
            "status" to newPayStatus.name,
            "verifiedByUid" to uid,
            "staffUids" to staffList,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        if (approve) {
          val newPaid = SsmsFinancialCalculator.roundMoney(currentPaid + payment.amount)
          val newBalance = SsmsFinancialCalculator.roundMoney((totalDue - newPaid).coerceAtLeast(0.0))
          val derivedStatus = SsmsFinancialCalculator.deriveInvoiceStatusAfterPayment(curStatus, totalDue, newPaid)
          tx.update(
            invRef,
            mapOf(
              "amountPaid" to newPaid,
              "outstandingBalance" to newBalance,
              "status" to derivedStatus.name,
              "staffUids" to staffList,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          if (derivedStatus == InvoiceStatus.PAID) {
            tx.update(
              jobRef,
              mapOf(
                "status" to JobStatus.PAID.name,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "payments/${payment.id}")
      Result.failure(e)
    }

  suspend fun recordExpense(
    category: ExpenseCategory,
    amount: Double,
    expenseDate: String,
    description: String,
    receiptRef: String?,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      val rounded = SsmsFinancialCalculator.roundMoney(amount)
      require(rounded > 0.0 && description.isNotBlank() && expenseDate.isNotBlank()) {
        "Amount, date, and description are required."
      }
      val docRef = db.collection("expenses").document()
      val expense =
        Expense(
          category = category.name,
          amount = rounded,
          expenseDate = expenseDate.trim().take(40),
          description = description.trim().take(300),
          receiptRef = receiptRef?.trim()?.take(150),
          approved = true,
          recordedByUid = uid,
          staffUids = listOf(uid),
        )
      docRef.set(expense.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "expenses")
      Result.failure(e)
    }

  suspend fun createWarrantyClaim(
    job: WorkOrderJob,
    providerName: String,
    claimDetails: String,
    claimedAmount: Double,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      require(providerName.isNotBlank() && claimDetails.isNotBlank()) {
        "Provider and claim details are required."
      }
      val docRef = db.collection("warranty_claims").document()
      val claim =
        WarrantyClaim(
          referenceCode = SsmsReferenceGenerator.nextCode("CLM"),
          jobId = job.id,
          applianceId = job.applianceId,
          customerId = job.customerId,
          providerName = providerName.trim().take(120),
          claimDetails = claimDetails.trim().take(500),
          claimedAmount = SsmsFinancialCalculator.roundMoney(claimedAmount.coerceAtLeast(0.0)),
          approvedAmount = 0.0,
          status = WarrantyClaimStatus.SUBMITTED.name,
          staffUids = (job.staffUids + uid).distinct().take(20),
        )
      docRef.set(claim.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "warranty_claims")
      Result.failure(e)
    }

  suspend fun updateWarrantyClaimStatus(
    claimId: String,
    status: WarrantyClaimStatus,
    approvedAmount: Double,
  ): Result<Unit> =
    try {
      requireUserId()
      db.collection("warranty_claims").document(claimId).update(
        mapOf(
          "status" to status.name,
          "approvedAmount" to SsmsFinancialCalculator.roundMoney(approvedAmount.coerceAtLeast(0.0)),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "warranty_claims/$claimId")
      Result.failure(e)
    }

  suspend fun seedInitialCatalogueAndParts(): Result<Int> =
    try {
      val uid = requireUserId()
      val existingServices = db.collection("services").limit(1).get().await()
      var seededCount = 0
      val batch = db.batch()
      if (existingServices.isEmpty) {
        val services = listOf(
          ServiceItem(category = ServiceCategory.APPLIANCE_REPAIR.name, name = "Refrigerator Cooling Repair", description = "Compressor, thermostat, defrost heater & sealed-system diagnostics.", baseFee = 85.0, estimatedDurationMins = 90L, active = true, staffUids = listOf(uid)),
          ServiceItem(category = ServiceCategory.APPLIANCE_REPAIR.name, name = "Washing Machine Repair", description = "Drum bearing, drain pump, inlet valve & control board repair.", baseFee = 75.0, estimatedDurationMins = 75L, active = true, staffUids = listOf(uid)),
          ServiceItem(category = ServiceCategory.APPLIANCE_REPAIR.name, name = "Dryer Heating & Belt Service", description = "Heating element, thermal fuse, idler pulley & vent cleaning.", baseFee = 70.0, estimatedDurationMins = 60L, active = true, staffUids = listOf(uid)),
          ServiceItem(category = ServiceCategory.APPLIANCE_REPAIR.name, name = "Dishwasher & Oven Repair", description = "Circulation pump, igniter, bake element & sensor diagnostics.", baseFee = 80.0, estimatedDurationMins = 75L, active = true, staffUids = listOf(uid)),
          ServiceItem(category = ServiceCategory.PLUMBING.name, name = "Pipe Leakage Repair", description = "Copper, PEX, or PVC leak isolation, fitting replacement & pressure test.", baseFee = 90.0, estimatedDurationMins = 60L, active = true, staffUids = listOf(uid)),
          ServiceItem(category = ServiceCategory.PLUMBING.name, name = "Drain Cleaning & Hydro-Snaking", description = "Kitchen, bath, and main sewer line clog clearing & inspection.", baseFee = 65.0, estimatedDurationMins = 60L, active = true, staffUids = listOf(uid)),
          ServiceItem(category = ServiceCategory.PLUMBING.name, name = "Water Heater Repair & Flush", description = "Thermostat, anode rod, relief valve & tankless descaling.", baseFee = 110.0, estimatedDurationMins = 90L, active = true, staffUids = listOf(uid)),
          ServiceItem(category = ServiceCategory.PLUMBING.name, name = "Faucet & Toilet Installation", description = "Fixture replacement, cartridge rebuild, wax ring & supply lines.", baseFee = 60.0, estimatedDurationMins = 45L, active = true, staffUids = listOf(uid)),
        )
        services.forEach { item ->
          batch.set(db.collection("services").document(), item.toCreateMap())
          seededCount++
        }
      }

      val existingParts = db.collection("parts").limit(1).get().await()
      if (existingParts.isEmpty) {
        val parts = listOf(
          SparePart(sku = "APL-RLY-101", name = "Compressor Start Relay", description = "Universal overload & start relay kit", category = PartCategory.APPLIANCE_PART.name, quantityOnHand = 14L, minimumStock = 4L, unitCost = 12.0, unitPrice = 28.0, supplierName = "Apex Appliance Supply", active = true, staffUids = listOf(uid)),
          SparePart(sku = "APL-PMP-204", name = "Washer Drain Pump Assembly", description = "Direct-drive drain pump 120V", category = PartCategory.APPLIANCE_PART.name, quantityOnHand = 6L, minimumStock = 3L, unitCost = 29.0, unitPrice = 64.0, supplierName = "Apex Appliance Supply", active = true, staffUids = listOf(uid)),
          SparePart(sku = "PLM-VLV-302", name = "Brass Quarter-Turn Ball Valve 3/4\"", description = "Lead-free forged brass shutoff valve", category = PartCategory.PLUMBING_PART.name, quantityOnHand = 18L, minimumStock = 5L, unitCost = 8.5, unitPrice = 22.0, supplierName = "Metro Pipe & Fittings", active = true, staffUids = listOf(uid)),
          SparePart(sku = "PLM-CRT-410", name = "Ceramic Faucet Cartridge", description = "Universal 35mm pressure-balance cartridge", category = PartCategory.PLUMBING_PART.name, quantityOnHand = 3L, minimumStock = 4L, unitCost = 11.0, unitPrice = 29.0, supplierName = "Metro Pipe & Fittings", active = true, staffUids = listOf(uid)),
        )
        parts.forEach { part ->
          batch.set(db.collection("parts").document(), part.toCreateMap())
          seededCount++
        }
      }

      val existingTechs = db.collection("technicians").limit(1).get().await()
      if (existingTechs.isEmpty) {
        val techs = listOf(
          TechnicianProfile(userId = uid, displayName = "Alex Mercer (Lead Tech)", technicianType = TechnicianType.EMPLOYED.name, skills = listOf("Refrigerator", "Washer", "Pipe Leakage"), phone = "555-0142", available = true, active = true, staffUids = listOf(uid)),
          TechnicianProfile(userId = "freelance_tech_01", displayName = "Samir Patel (Freelance)", technicianType = TechnicianType.FREELANCE.name, skills = listOf("Water Heater", "Drain Cleaning", "Faucet"), phone = "555-0188", available = true, active = true, staffUids = listOf(uid)),
        )
        techs.forEach { t ->
          batch.set(db.collection("technicians").document(), t.toCreateMap())
          seededCount++
        }
      }

      if (seededCount > 0) batch.commit().await()
      Result.success(seededCount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "seed")
      Result.failure(e)
    }
}
