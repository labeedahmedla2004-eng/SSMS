package com.example.domain

enum class UserRole(val label: String) {
  CUSTOMER("Customer"),
  TECHNICIAN("Technician"),
  MANAGER("Manager"),
  ACCOUNTANT("Accountant"),
  ADMINISTRATOR("Administrator");

  companion object {
    fun fromRaw(raw: String?): UserRole =
      entries.firstOrNull { it.name == raw } ?: CUSTOMER
  }
}

enum class CustomerType(val label: String) {
  RESIDENTIAL("Residential"),
  COMMERCIAL("Commercial");

  companion object {
    fun fromRaw(raw: String?): CustomerType =
      entries.firstOrNull { it.name == raw } ?: RESIDENTIAL
  }
}

enum class TechnicianType(val label: String) {
  EMPLOYED("Employed"),
  FREELANCE("Freelance");

  companion object {
    fun fromRaw(raw: String?): TechnicianType =
      entries.firstOrNull { it.name == raw } ?: EMPLOYED
  }
}

enum class ServiceCategory(val label: String) {
  APPLIANCE_REPAIR("Appliance Repair"),
  PLUMBING("Plumbing");

  companion object {
    fun fromRaw(raw: String?): ServiceCategory =
      entries.firstOrNull { it.name == raw } ?: APPLIANCE_REPAIR
  }
}

enum class ApplianceCategory(val label: String) {
  REFRIGERATOR("Refrigerator"),
  WASHING_MACHINE("Washing Machine"),
  DRYER("Dryer"),
  DISHWASHER("Dishwasher"),
  OVEN("Oven"),
  MICROWAVE("Microwave"),
  OTHER("Other Appliance");

  companion object {
    fun fromRaw(raw: String?): ApplianceCategory =
      entries.firstOrNull { it.name == raw } ?: OTHER
  }
}

enum class UrgencyLevel(val label: String) {
  LOW("Low"),
  NORMAL("Normal"),
  HIGH("High"),
  EMERGENCY("Emergency");

  companion object {
    fun fromRaw(raw: String?): UrgencyLevel =
      entries.firstOrNull { it.name == raw } ?: NORMAL
  }
}

enum class RequestStatus(val label: String) {
  NEW("New"),
  UNDER_REVIEW("Under Review"),
  APPROVED("Approved"),
  CONVERTED_TO_JOB("Converted to Job"),
  REJECTED("Rejected"),
  CANCELLED("Cancelled");

  companion object {
    fun fromRaw(raw: String?): RequestStatus =
      entries.firstOrNull { it.name == raw } ?: NEW
  }
}

enum class JobStatus(val label: String) {
  NEW("New"),
  PENDING("Pending"),
  ASSIGNED("Assigned"),
  SCHEDULED("Scheduled"),
  IN_PROGRESS("In Progress"),
  ON_HOLD("On Hold"),
  WAITING_FOR_PARTS("Waiting for Parts"),
  COMPLETED("Completed"),
  INVOICED("Invoiced"),
  PAID("Paid"),
  CANCELLED("Cancelled");

  companion object {
    fun fromRaw(raw: String?): JobStatus =
      entries.firstOrNull { it.name == raw } ?: NEW
  }
}

enum class PartCategory(val label: String) {
  APPLIANCE_PART("Appliance Part"),
  PLUMBING_PART("Plumbing Part"),
  CONSUMABLE("Consumable");

  companion object {
    fun fromRaw(raw: String?): PartCategory =
      entries.firstOrNull { it.name == raw } ?: APPLIANCE_PART
  }
}

enum class InventoryTxType(val label: String) {
  PURCHASE("Purchase"),
  JOB_USAGE("Job Usage"),
  ADJUSTMENT_IN("Adjustment (+)"),
  ADJUSTMENT_OUT("Adjustment (-)");

  companion object {
    fun fromRaw(raw: String?): InventoryTxType =
      entries.firstOrNull { it.name == raw } ?: PURCHASE
  }
}

enum class InvoiceStatus(val label: String) {
  DRAFT("Draft"),
  ISSUED("Issued"),
  PARTIALLY_PAID("Partially Paid"),
  PAID("Paid"),
  OVERDUE("Overdue"),
  VOID("Void");

  companion object {
    fun fromRaw(raw: String?): InvoiceStatus =
      entries.firstOrNull { it.name == raw } ?: DRAFT
  }
}

enum class PaymentMethod(val label: String) {
  CASH("Cash"),
  BANK_TRANSFER("Bank Transfer"),
  ONLINE("Online Payment");

  companion object {
    fun fromRaw(raw: String?): PaymentMethod =
      entries.firstOrNull { it.name == raw } ?: CASH
  }
}

enum class PaymentStatus(val label: String) {
  PENDING("Pending"),
  PENDING_VERIFICATION("Pending Verification"),
  CONFIRMED("Confirmed"),
  FAILED("Failed"),
  REFUNDED("Refunded");

  companion object {
    fun fromRaw(raw: String?): PaymentStatus =
      entries.firstOrNull { it.name == raw } ?: PENDING
  }
}

enum class ExpenseCategory(val label: String) {
  PARTS_PURCHASE("Parts Purchase"),
  FUEL_TRAVEL("Fuel & Travel"),
  TOOLS("Tools & Equipment"),
  FREELANCE_PAYOUT("Freelance Payout"),
  UTILITIES("Utilities"),
  OTHER("Other Expense");

  companion object {
    fun fromRaw(raw: String?): ExpenseCategory =
      entries.firstOrNull { it.name == raw } ?: OTHER
  }
}

enum class WarrantyClaimStatus(val label: String) {
  DRAFT("Draft"),
  READY_TO_SUBMIT("Ready to Submit"),
  SUBMITTED("Submitted"),
  PENDING("Pending"),
  APPROVED("Approved"),
  PARTIALLY_APPROVED("Partially Approved"),
  REJECTED("Rejected"),
  PAID("Paid"),
  CANCELLED("Cancelled");

  companion object {
    fun fromRaw(raw: String?): WarrantyClaimStatus =
      entries.firstOrNull { it.name == raw } ?: DRAFT
  }
}

enum class NotificationCategory(val label: String) {
  REQUEST("Request"),
  JOB("Job"),
  INVOICE("Invoice"),
  PAYMENT("Payment"),
  SYSTEM("System");

  companion object {
    fun fromRaw(raw: String?): NotificationCategory =
      entries.firstOrNull { it.name == raw } ?: SYSTEM
  }
}
