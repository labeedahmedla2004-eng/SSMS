package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
import com.example.domain.SparePart
import com.example.domain.SsmsFinancialCalculator
import com.example.domain.Supplier
import com.example.domain.UserRole
import com.example.domain.WarrantyClaim
import com.example.domain.WarrantyClaimStatus
import com.example.domain.WorkOrderJob
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.StatusTone
import com.example.ui.components.toneForStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryAndFinanceScreen(
  effectiveRole: UserRole,
  jobs: List<WorkOrderJob>,
  invoices: List<Invoice>,
  payments: List<Payment>,
  parts: List<SparePart>,
  inventoryTx: List<InventoryTransaction>,
  suppliers: List<Supplier>,
  expenses: List<Expense>,
  warrantyClaims: List<WarrantyClaim>,
  onIssueInvoice: (WorkOrderJob, Double, Double) -> Unit,
  onRecordPayment: (Invoice, Double, PaymentMethod, String, String?) -> Unit,
  onVerifyPayment: (Payment, Boolean) -> Unit,
  onCreatePart: (String, String, String, PartCategory, Long, Long, Double, Double, Supplier?) -> Unit,
  onAdjustStock: (SparePart, Long, InventoryTxType, String) -> Unit,
  onCreateSupplier: (String, String, String, String, String) -> Unit,
  onRecordExpense: (ExpenseCategory, Double, String, String, String?) -> Unit,
  onCreateWarrantyClaim: (WorkOrderJob, String, String, Double) -> Unit,
  onUpdateWarrantyStatus: (WarrantyClaim, WarrantyClaimStatus, Double) -> Unit,
) {
  val context = LocalContext.current
  var selectedTab by remember { mutableIntStateOf(0) }

  var showIssueInvoiceDialog by remember { mutableStateOf(false) }
  var paymentInvoiceTarget by remember { mutableStateOf<Invoice?>(null) }
  var showAddPartDialog by remember { mutableStateOf(false) }
  var adjustPartTarget by remember { mutableStateOf<SparePart?>(null) }
  var showAddSupplierDialog by remember { mutableStateOf(false) }
  var showAddExpenseDialog by remember { mutableStateOf(false) }
  var showWarrantyDialog by remember { mutableStateOf(false) }

  val isAccountantOrAdmin = effectiveRole in setOf(UserRole.ACCOUNTANT, UserRole.ADMINISTRATOR)
  val isInventoryManager = effectiveRole in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT)

  Column(modifier = Modifier.fillMaxSize().testTag("finance_inventory_screen")) {
    PrimaryTabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text("Invoices & Pay") },
        modifier = Modifier.testTag("tab_invoices_pay"),
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text("Inventory") },
        modifier = Modifier.testTag("tab_inventory"),
      )
      Tab(
        selected = selectedTab == 2,
        onClick = { selectedTab = 2 },
        text = { Text("Expenses & Claims") },
        modifier = Modifier.testTag("tab_expenses_claims"),
      )
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      when (selectedTab) {
        0 -> {
          item {
            SectionHeader(
              title = "Invoices & Payments",
              subtitle = "Decimal-safe billing, partial payments & bank/online verification",
              trailing = {
                if (isAccountantOrAdmin) {
                  Button(
                    onClick = { showIssueInvoiceDialog = true },
                    modifier = Modifier.testTag("issue_invoice_button"),
                  ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(" Invoice")
                  }
                }
              },
            )
          }
          if (invoices.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Filled.ReceiptLong,
                title = "No invoices yet",
                tip = "Completed jobs can be invoiced by an Accountant or Administrator.",
              )
            }
          } else {
            items(invoices, key = { it.id }) { inv ->
              Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("invoice_card_${inv.referenceCode}"),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("${inv.referenceCode} (${inv.jobReference})", style = MaterialTheme.typography.titleMedium)
                    StatusBadge(label = inv.statusEnum.label, tone = toneForStatus(inv.status))
                  }
                  Text("Customer: ${inv.customerName}", style = MaterialTheme.typography.bodySmall)
                  inv.lineItemsSummary.forEach { line ->
                    Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Text(
                    text = "Total: ${SsmsFinancialCalculator.formatCurrency(inv.totalAmount)} • Paid: ${SsmsFinancialCalculator.formatCurrency(inv.amountPaid)} • Due: ${SsmsFinancialCalculator.formatCurrency(inv.outstandingBalance)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (inv.statusEnum !in setOf(InvoiceStatus.PAID, InvoiceStatus.VOID) && inv.outstandingBalance > 0.0) {
                      Button(
                        onClick = { paymentInvoiceTarget = inv },
                        modifier = Modifier.testTag("pay_invoice_btn_${inv.referenceCode}"),
                      ) {
                        Icon(Icons.Filled.Payments, contentDescription = null)
                        Text(" Pay / Record", modifier = Modifier.padding(start = 4.dp))
                      }
                    }
                    OutlinedButton(
                      onClick = {
                        val text = buildString {
                          appendLine("INVOICE ${inv.referenceCode}")
                          appendLine("Job: ${inv.jobReference} | Customer: ${inv.customerName}")
                          inv.lineItemsSummary.forEach { appendLine("- $it") }
                          appendLine("Total: ${SsmsFinancialCalculator.formatCurrency(inv.totalAmount)}")
                          appendLine("Paid: ${SsmsFinancialCalculator.formatCurrency(inv.amountPaid)}")
                          appendLine("Balance Due: ${SsmsFinancialCalculator.formatCurrency(inv.outstandingBalance)}")
                          appendLine("Status: ${inv.statusEnum.label}")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                          type = "text/plain"
                          putExtra(Intent.EXTRA_SUBJECT, "Invoice ${inv.referenceCode}")
                          putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share / Print Invoice"))
                      },
                    ) {
                      Icon(Icons.Filled.Share, contentDescription = "Share invoice")
                      Text(" Share", modifier = Modifier.padding(start = 4.dp))
                    }
                  }
                }
              }
            }
          }

          if (payments.isNotEmpty()) {
            item {
              SectionHeader(title = "Payment Ledger & Verification", subtitle = "Cash, bank transfer & online transactions")
            }
            items(payments, key = { it.id }) { pay ->
              Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("${pay.invoiceReference} • ${SsmsFinancialCalculator.formatCurrency(pay.amount)}", style = MaterialTheme.typography.titleSmall)
                    StatusBadge(label = pay.statusEnum.label, tone = toneForStatus(pay.status))
                  }
                  Text(
                    "${pay.methodEnum.label} • Ref: ${pay.transactionReference}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (isAccountantOrAdmin && pay.statusEnum in setOf(PaymentStatus.PENDING, PaymentStatus.PENDING_VERIFICATION)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      Button(
                        onClick = { onVerifyPayment(pay, true) },
                        modifier = Modifier.testTag("verify_payment_btn_${pay.transactionReference}"),
                      ) {
                        Text("Confirm Payment")
                      }
                      OutlinedButton(onClick = { onVerifyPayment(pay, false) }) {
                        Text("Reject")
                      }
                    }
                  }
                }
              }
            }
          }
        }

        1 -> {
          item {
            SectionHeader(
              title = "Spare Parts & Inventory",
              subtitle = "Transaction-safe stock levels & suppliers",
              trailing = {
                if (isInventoryManager) {
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { showAddSupplierDialog = true }) { Text("Supplier") }
                    Button(
                      onClick = { showAddPartDialog = true },
                      modifier = Modifier.testTag("add_part_button"),
                    ) {
                      Text("+ Part")
                    }
                  }
                }
              },
            )
          }
          if (parts.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Filled.Inventory2,
                title = "Inventory is empty",
                tip = "Add spare parts or seed starter data from the Admin dashboard.",
              )
            }
          } else {
            items(parts, key = { it.id }) { part ->
              Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${part.name} (${part.sku})", style = MaterialTheme.typography.titleSmall)
                    Text(
                      "${part.categoryEnum.label} • Price ${SsmsFinancialCalculator.formatCurrency(part.unitPrice)} (Cost ${SsmsFinancialCalculator.formatCurrency(part.unitCost)})",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                      StatusBadge(
                        label = "Stock: ${part.quantityOnHand} (Min ${part.minimumStock})",
                        tone = if (part.lowStock) StatusTone.DANGER else StatusTone.SUCCESS,
                      )
                    }
                  }
                  if (isInventoryManager) {
                    OutlinedButton(onClick = { adjustPartTarget = part }) {
                      Text("Adjust")
                    }
                  }
                }
              }
            }
          }

          if (suppliers.isNotEmpty()) {
            item { SectionHeader(title = "Suppliers", subtitle = "${suppliers.size} registered") }
            items(suppliers, key = { it.id }) { sup ->
              Card(shape = MaterialTheme.shapes.small) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                  Text(sup.name, style = MaterialTheme.typography.titleSmall)
                  Text("${sup.contactPerson} • ${sup.phone} • ${sup.category}", style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }

          if (inventoryTx.isNotEmpty()) {
            item { SectionHeader(title = "Stock Movement History", subtitle = "Immutable audit trail") }
            items(inventoryTx.take(20), key = { it.id }) { tx ->
              Text(
                "• ${tx.partName}: ${tx.typeEnum.label} (${if (tx.quantityDelta > 0) "+${tx.quantityDelta}" else tx.quantityDelta}) -> Bal ${tx.balanceAfter} | ${tx.note}",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }

        2 -> {
          if (isAccountantOrAdmin || effectiveRole == UserRole.MANAGER) {
            item {
              SectionHeader(
                title = "Business Expenses",
                subtitle = "Approved expenses included in P&L reports",
                trailing = {
                  if (isAccountantOrAdmin) {
                    Button(
                      onClick = { showAddExpenseDialog = true },
                      modifier = Modifier.testTag("add_expense_button"),
                    ) {
                      Text("+ Expense")
                    }
                  }
                },
              )
            }
            items(expenses, key = { it.id }) { exp ->
              Card(shape = MaterialTheme.shapes.medium) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("${exp.categoryEnum.label} • ${exp.expenseDate}", style = MaterialTheme.typography.titleSmall)
                    Text(exp.description, style = MaterialTheme.typography.bodySmall)
                  }
                  Text(
                    SsmsFinancialCalculator.formatCurrency(exp.amount),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }

          item {
            SectionHeader(
              title = "Warranty Claims",
              subtitle = "Appliance & service warranty submissions",
              trailing = {
                if (isInventoryManager) {
                  Button(
                    onClick = { showWarrantyDialog = true },
                    modifier = Modifier.testTag("add_warranty_button"),
                  ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                    Text(" + Claim")
                  }
                }
              },
            )
          }
          if (warrantyClaims.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Filled.VerifiedUser,
                title = "No warranty claims",
                tip = "Staff can file warranty claims linked to completed jobs.",
              )
            }
          } else {
            items(warrantyClaims, key = { it.id }) { claim ->
              Card(shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${claim.referenceCode} • ${claim.providerName}", style = MaterialTheme.typography.titleSmall)
                    StatusBadge(label = claim.statusEnum.label, tone = toneForStatus(claim.status))
                  }
                  Text(claim.claimDetails, style = MaterialTheme.typography.bodySmall)
                  Text(
                    "Claimed: ${SsmsFinancialCalculator.formatCurrency(claim.claimedAmount)} • Approved: ${SsmsFinancialCalculator.formatCurrency(claim.approvedAmount)}",
                    style = MaterialTheme.typography.labelMedium,
                  )
                  if (isInventoryManager && claim.statusEnum !in setOf(WarrantyClaimStatus.PAID, WarrantyClaimStatus.CANCELLED)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      Button(onClick = { onUpdateWarrantyStatus(claim, WarrantyClaimStatus.APPROVED, claim.claimedAmount) }) {
                        Text("Approve")
                      }
                      OutlinedButton(onClick = { onUpdateWarrantyStatus(claim, WarrantyClaimStatus.PAID, claim.claimedAmount) }) {
                        Text("Mark Paid")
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
  }

  if (showIssueInvoiceDialog) {
    IssueInvoiceDialog(
      eligibleJobs = jobs.filter { it.statusEnum == JobStatus.COMPLETED },
      onDismiss = { showIssueInvoiceDialog = false },
      onIssue = { job, tax, discount ->
        onIssueInvoice(job, tax, discount)
        showIssueInvoiceDialog = false
      },
    )
  }

  paymentInvoiceTarget?.let { inv ->
    RecordPaymentDialog(
      invoice = inv,
      isAccountantOrAdmin = isAccountantOrAdmin,
      onDismiss = { paymentInvoiceTarget = null },
      onSubmit = { amount, method, ref, note ->
        onRecordPayment(inv, amount, method, ref, note)
        paymentInvoiceTarget = null
      },
    )
  }

  if (showAddPartDialog) {
    AddPartDialog(
      suppliers = suppliers,
      onDismiss = { showAddPartDialog = false },
      onAdd = { sku, name, desc, cat, qty, min, cost, price, sup ->
        onCreatePart(sku, name, desc, cat, qty, min, cost, price, sup)
        showAddPartDialog = false
      },
    )
  }

  adjustPartTarget?.let { part ->
    AdjustStockDialog(
      part = part,
      onDismiss = { adjustPartTarget = null },
      onConfirm = { delta, type, note ->
        onAdjustStock(part, delta, type, note)
        adjustPartTarget = null
      },
    )
  }

  if (showAddSupplierDialog) {
    AddSupplierDialog(
      onDismiss = { showAddSupplierDialog = false },
      onAdd = { name, contact, phone, email, cat ->
        onCreateSupplier(name, contact, phone, email, cat)
        showAddSupplierDialog = false
      },
    )
  }

  if (showAddExpenseDialog) {
    AddExpenseDialog(
      onDismiss = { showAddExpenseDialog = false },
      onAdd = { cat, amt, date, desc, rec ->
        onRecordExpense(cat, amt, date, desc, rec)
        showAddExpenseDialog = false
      },
    )
  }

  if (showWarrantyDialog) {
    CreateWarrantyDialog(
      jobs = jobs,
      onDismiss = { showWarrantyDialog = false },
      onCreate = { job, prov, det, amt ->
        onCreateWarrantyClaim(job, prov, det, amt)
        showWarrantyDialog = false
      },
    )
  }
}

@Composable
private fun IssueInvoiceDialog(
  eligibleJobs: List<WorkOrderJob>,
  onDismiss: () -> Unit,
  onIssue: (WorkOrderJob, Double, Double) -> Unit,
) {
  var selectedJob by remember(eligibleJobs) { mutableStateOf(eligibleJobs.firstOrNull()) }
  var taxText by remember { mutableStateOf("10.0") }
  var discountText by remember { mutableStateOf("0.0") }
  val preview = selectedJob?.let {
    SsmsFinancialCalculator.calculateInvoiceTotals(
      laborTotal = it.laborCost,
      partsTotal = it.partsTotalCost,
      taxRatePercent = taxText.toDoubleOrNull() ?: 10.0,
      discountAmount = discountText.toDoubleOrNull() ?: 0.0,
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Issue Invoice for Completed Job") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (eligibleJobs.isEmpty()) {
          Text("No completed jobs ready to invoice. Complete a work order first.")
        } else {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(eligibleJobs) { j ->
              FilterChip(
                selected = selectedJob?.id == j.id,
                onClick = { selectedJob = j },
                label = { Text("${j.referenceCode} (${j.customerName})") },
              )
            }
          }
          OutlinedTextField(
            value = taxText,
            onValueChange = { taxText = it },
            label = { Text("Tax Rate (%)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = discountText,
            onValueChange = { discountText = it },
            label = { Text("Discount Amount ($)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          if (preview != null) {
            Text(
              "Subtotal: ${SsmsFinancialCalculator.formatCurrency(preview.subtotal)} • Tax: ${SsmsFinancialCalculator.formatCurrency(preview.taxAmount)} • Total: ${SsmsFinancialCalculator.formatCurrency(preview.totalAmount)}",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        enabled = selectedJob != null,
        onClick = {
          val job = selectedJob ?: return@Button
          onIssue(job, taxText.toDoubleOrNull() ?: 10.0, discountText.toDoubleOrNull() ?: 0.0)
        },
        modifier = Modifier.testTag("confirm_issue_invoice_button"),
      ) {
        Text("Issue Invoice")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun RecordPaymentDialog(
  invoice: Invoice,
  isAccountantOrAdmin: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (Double, PaymentMethod, String, String?) -> Unit,
) {
  val methods = if (isAccountantOrAdmin) PaymentMethod.entries else listOf(PaymentMethod.ONLINE, PaymentMethod.BANK_TRANSFER)
  var selectedMethod by remember { mutableStateOf(methods.first()) }
  var amountText by remember { mutableStateOf(invoice.outstandingBalance.toString()) }
  var refText by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Payment for ${invoice.referenceCode}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Outstanding Balance: ${SsmsFinancialCalculator.formatCurrency(invoice.outstandingBalance)}")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(methods) { m ->
            FilterChip(
              selected = selectedMethod == m,
              onClick = { selectedMethod = m },
              label = { Text(m.label) },
            )
          }
        }
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it },
          label = { Text("Amount (supports partial payments)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("payment_amount_input"),
        )
        OutlinedTextField(
          value = refText,
          onValueChange = { refText = it },
          label = { Text("Transaction / Receipt Reference") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Notes (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSubmit(amountText.toDoubleOrNull() ?: 0.0, selectedMethod, refText, note.ifBlank { null })
        },
        modifier = Modifier.testTag("submit_payment_button"),
      ) {
        Text(if (selectedMethod == PaymentMethod.CASH && isAccountantOrAdmin) "Confirm Cash Payment" else "Submit for Verification")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun AddPartDialog(
  suppliers: List<Supplier>,
  onDismiss: () -> Unit,
  onAdd: (String, String, String, PartCategory, Long, Long, Double, Double, Supplier?) -> Unit,
) {
  var sku by remember { mutableStateOf("") }
  var name by remember { mutableStateOf("") }
  var desc by remember { mutableStateOf("") }
  var cat by remember { mutableStateOf(PartCategory.APPLIANCE_PART) }
  var qty by remember { mutableStateOf("10") }
  var min by remember { mutableStateOf("3") }
  var cost by remember { mutableStateOf("15.0") }
  var price by remember { mutableStateOf("32.0") }
  var sup by remember { mutableStateOf<Supplier?>(suppliers.firstOrNull()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Spare Part") },
    text = {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PartCategory.entries) { c ->
              FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) })
            }
          }
        }
        item { OutlinedTextField(sku, { sku = it }, label = { Text("SKU") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(name, { name = it }, label = { Text("Part Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth()) }
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(qty, { qty = it }, label = { Text("Qty") }, modifier = Modifier.weight(1f))
            OutlinedTextField(min, { min = it }, label = { Text("Min") }, modifier = Modifier.weight(1f))
          }
        }
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(cost, { cost = it }, label = { Text("Unit Cost") }, modifier = Modifier.weight(1f))
            OutlinedTextField(price, { price = it }, label = { Text("Unit Price") }, modifier = Modifier.weight(1f))
          }
        }
        if (suppliers.isNotEmpty()) {
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(suppliers) { s ->
                FilterChip(selected = sup?.id == s.id, onClick = { sup = s }, label = { Text(s.name) })
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        enabled = sku.isNotBlank() && name.isNotBlank(),
        onClick = {
          onAdd(sku, name, desc, cat, qty.toLongOrNull() ?: 0L, min.toLongOrNull() ?: 2L, cost.toDoubleOrNull() ?: 0.0, price.toDoubleOrNull() ?: 0.0, sup)
        },
      ) { Text("Save Part") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun AdjustStockDialog(
  part: SparePart,
  onDismiss: () -> Unit,
  onConfirm: (Long, InventoryTxType, String) -> Unit,
) {
  var txType by remember { mutableStateOf(InventoryTxType.PURCHASE) }
  var qtyText by remember { mutableStateOf("5") }
  var note by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Adjust Stock: ${part.name}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Current Stock: ${part.quantityOnHand}")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf(InventoryTxType.PURCHASE, InventoryTxType.ADJUSTMENT_IN, InventoryTxType.ADJUSTMENT_OUT)) { t ->
            FilterChip(selected = txType == t, onClick = { txType = t }, label = { Text(t.label) })
          }
        }
        OutlinedTextField(qtyText, { qtyText = it }, label = { Text("Quantity") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(note, { note = it }, label = { Text("Reason / PO Reference") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(onClick = {
        val raw = qtyText.toLongOrNull() ?: 0L
        val delta = if (txType == InventoryTxType.ADJUSTMENT_OUT) -kotlin.math.abs(raw) else kotlin.math.abs(raw)
        onConfirm(delta, txType, note)
      }) { Text("Apply") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun AddSupplierDialog(onDismiss: () -> Unit, onAdd: (String, String, String, String, String) -> Unit) {
  var name by remember { mutableStateOf("") }
  var contact by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("Appliance & Plumbing") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Register Supplier") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(name, { name = it }, label = { Text("Supplier Name") }, singleLine = true)
        OutlinedTextField(contact, { contact = it }, label = { Text("Contact Person") }, singleLine = true)
        OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true)
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true)
        OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true)
      }
    },
    confirmButton = {
      Button(enabled = name.isNotBlank(), onClick = { onAdd(name, contact, phone, email, category) }) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun AddExpenseDialog(onDismiss: () -> Unit, onAdd: (ExpenseCategory, Double, String, String, String?) -> Unit) {
  var cat by remember { mutableStateOf(ExpenseCategory.PARTS_PURCHASE) }
  var amount by remember { mutableStateOf("") }
  var date by remember { mutableStateOf("2026-11-30") }
  var desc by remember { mutableStateOf("") }
  var receipt by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Record Business Expense") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(ExpenseCategory.entries) { c ->
            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) })
          }
        }
        OutlinedTextField(amount, { amount = it }, label = { Text("Amount ($)") }, singleLine = true)
        OutlinedTextField(date, { date = it }, label = { Text("Expense Date") }, singleLine = true)
        OutlinedTextField(desc, { desc = it }, label = { Text("Description") })
        OutlinedTextField(receipt, { receipt = it }, label = { Text("Receipt Reference (optional)") }, singleLine = true)
      }
    },
    confirmButton = {
      Button(enabled = (amount.toDoubleOrNull() ?: 0.0) > 0 && desc.isNotBlank(), onClick = {
        onAdd(cat, amount.toDoubleOrNull() ?: 0.0, date, desc, receipt.ifBlank { null })
      }) { Text("Save Expense") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun CreateWarrantyDialog(
  jobs: List<WorkOrderJob>,
  onDismiss: () -> Unit,
  onCreate: (WorkOrderJob, String, String, Double) -> Unit,
) {
  var selectedJob by remember(jobs) { mutableStateOf(jobs.firstOrNull()) }
  var provider by remember { mutableStateOf("") }
  var details by remember { mutableStateOf("") }
  var amount by remember { mutableStateOf("0.0") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Warranty Claim") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (jobs.isEmpty()) {
          Text("No jobs available to link.")
        } else {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(jobs) { j ->
              FilterChip(selected = selectedJob?.id == j.id, onClick = { selectedJob = j }, label = { Text(j.referenceCode) })
            }
          }
          OutlinedTextField(provider, { provider = it }, label = { Text("Warranty Provider") }, singleLine = true)
          OutlinedTextField(details, { details = it }, label = { Text("Claim Details") })
          OutlinedTextField(amount, { amount = it }, label = { Text("Claimed Amount ($)") }, singleLine = true)
        }
      }
    },
    confirmButton = {
      Button(enabled = selectedJob != null && provider.isNotBlank() && details.isNotBlank(), onClick = {
        val j = selectedJob ?: return@Button
        onCreate(j, provider, details, amount.toDoubleOrNull() ?: 0.0)
      }) { Text("Submit Claim") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
