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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.AppNotification
import com.example.domain.ApplianceCategory
import com.example.domain.AuditLog
import com.example.domain.CustomerAddress
import com.example.domain.CustomerAppliance
import com.example.domain.CustomerRecord
import com.example.domain.CustomerType
import com.example.domain.ServiceCategory
import com.example.domain.ServiceItem
import com.example.domain.ServiceReview
import com.example.domain.SsmsFinancialCalculator
import com.example.domain.TechnicianProfile
import com.example.domain.TechnicianType
import com.example.domain.UserProfile
import com.example.domain.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.StatusTone
import com.example.ui.components.toneForStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryAndSettingsScreen(
  profile: UserProfile?,
  effectiveRole: UserRole,
  addresses: List<CustomerAddress>,
  appliances: List<CustomerAppliance>,
  customers: List<CustomerRecord>,
  technicians: List<TechnicianProfile>,
  services: List<ServiceItem>,
  reviews: List<ServiceReview>,
  allUsers: List<UserProfile>,
  auditLogs: List<AuditLog>,
  notifications: List<AppNotification>,
  onUpdateProfile: (String, String, CustomerType, String?, String?) -> Unit,
  onAddAddress: (String, String, String, String?, Boolean) -> Unit,
  onAddAppliance: (ApplianceCategory, String, String, String, String?, String?, String?, String?) -> Unit,
  onSaveCustomerRecord: (String, CustomerType, String?, String?, String, String?, String) -> Unit,
  onSaveTechnician: (String, String, TechnicianType, String, String) -> Unit,
  onToggleTechAvailable: (TechnicianProfile) -> Unit,
  onToggleTechActive: (TechnicianProfile) -> Unit,
  onCreateService: (ServiceCategory, String, String, Double, Long) -> Unit,
  onToggleServiceActive: (ServiceItem) -> Unit,
  onUpdateUserRole: (String, UserRole, Boolean) -> Unit,
  onMarkNotificationSeen: (String) -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var showAddressDialog by remember { mutableStateOf(false) }
  var showApplianceDialog by remember { mutableStateOf(false) }
  var showCustomerDialog by remember { mutableStateOf(false) }
  var showTechDialog by remember { mutableStateOf(false) }
  var showServiceDialog by remember { mutableStateOf(false) }

  val isStaff = effectiveRole in setOf(UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.ACCOUNTANT)
  val isAdmin = effectiveRole == UserRole.ADMINISTRATOR

  Column(modifier = Modifier.fillMaxSize().testTag("directory_settings_screen")) {
    PrimaryTabRow(selectedTabIndex = selectedTab) {
      Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Profile & Assets") })
      Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Directory & Alerts") })
      Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Catalogue & Admin") })
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      when (selectedTab) {
        0 -> {
          item {
            ProfileEditorCard(profile = profile, onSave = onUpdateProfile)
          }
          item {
            SectionHeader(
              title = "Service Addresses",
              subtitle = "Saved residential & commercial locations",
              trailing = {
                Button(onClick = { showAddressDialog = true }, modifier = Modifier.testTag("add_address_button")) {
                  Icon(Icons.Filled.Add, contentDescription = null)
                  Text(" Address")
                }
              },
            )
          }
          if (addresses.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Filled.Home,
                title = "No saved addresses",
                tip = "Add your home or business service locations for faster booking.",
              )
            }
          } else {
            items(addresses, key = { it.id }) { addr ->
              Card(shape = MaterialTheme.shapes.medium) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.Business, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                  Column(modifier = Modifier.padding(start = 10.dp).weight(1f)) {
                    Text(addr.label, style = MaterialTheme.typography.titleSmall)
                    Text("${addr.street}, ${addr.city}", style = MaterialTheme.typography.bodySmall)
                  }
                }
              }
            }
          }

          item {
            SectionHeader(
              title = "My Appliances",
              subtitle = "Brand, model, serial number & warranty records",
              trailing = {
                Button(onClick = { showApplianceDialog = true }, modifier = Modifier.testTag("add_appliance_button")) {
                  Icon(Icons.Filled.Add, contentDescription = null)
                  Text(" Appliance")
                }
              },
            )
          }
          if (appliances.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Filled.Kitchen,
                title = "No appliances registered",
                tip = "Register appliances to link warranty & repair history.",
              )
            }
          } else {
            items(appliances, key = { it.id }) { app ->
              Card(shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text("${app.brand} ${app.model} (${app.categoryEnum.label})", style = MaterialTheme.typography.titleSmall)
                  Text("Serial: ${app.serialNumber}", style = MaterialTheme.typography.bodySmall)
                  if (!app.warrantyProvider.isNullOrBlank()) {
                    Text("Warranty: ${app.warrantyProvider} (Exp: ${app.warrantyExpiry ?: "N/A"})", style = MaterialTheme.typography.bodySmall)
                  }
                }
              }
            }
          }
        }

        1 -> {
          item {
            SectionHeader(
              title = "In-App Notifications",
              subtitle = "Request, job, invoice & payment updates",
            )
          }
          if (notifications.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Filled.Notifications,
                title = "No notifications yet",
                tip = "Updates appear here when bookings, jobs, or invoices change.",
              )
            }
          } else {
            items(notifications, key = { it.id }) { notif ->
              Card(
                colors = CardDefaults.cardColors(
                  containerColor = if (notif.seen) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                ),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(notif.title, style = MaterialTheme.typography.titleSmall)
                    Text(notif.message, style = MaterialTheme.typography.bodySmall)
                  }
                  if (!notif.seen) {
                    TextButton(onClick = { onMarkNotificationSeen(notif.id) }) { Text("Read") }
                  }
                }
              }
            }
          }

          if (isStaff) {
            item {
              SectionHeader(
                title = "Customer Directory",
                subtitle = "Residential & commercial accounts",
                trailing = {
                  Button(onClick = { showCustomerDialog = true }) { Text("+ Customer") }
                },
              )
            }
            items(customers, key = { it.id }) { cust ->
              Card(shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(cust.displayName, style = MaterialTheme.typography.titleSmall)
                    StatusBadge(label = cust.customerTypeEnum.label, tone = StatusTone.INFO)
                  }
                  if (!cust.companyName.isNullOrBlank()) {
                    Text("Org: ${cust.companyName} (${cust.contactPerson ?: "Primary"})", style = MaterialTheme.typography.bodySmall)
                  }
                  Text("${cust.phone} • ${cust.primaryAddress}", style = MaterialTheme.typography.bodySmall)
                }
              }
            }

            item {
              SectionHeader(
                title = "Technicians (Employed & Freelance)",
                subtitle = "Skills, availability & profile status",
                trailing = {
                  if (isAdmin) {
                    Button(onClick = { showTechDialog = true }) { Text("+ Tech") }
                  }
                },
              )
            }
            items(technicians, key = { it.id }) { tech ->
              Card(shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tech.displayName, style = MaterialTheme.typography.titleSmall)
                    StatusBadge(label = tech.typeEnum.label, tone = StatusTone.INFO)
                  }
                  Text("Skills: ${tech.skills.joinToString(", ")} • ${tech.phone}", style = MaterialTheme.typography.bodySmall)
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onToggleTechAvailable(tech) }) {
                      Text(if (tech.available) "Mark Busy" else "Mark Available")
                    }
                    if (isAdmin) {
                      OutlinedButton(onClick = { onToggleTechActive(tech) }) {
                        Text(if (tech.active) "Deactivate" else "Activate")
                      }
                    }
                  }
                }
              }
            }
          }

          if (reviews.isNotEmpty()) {
            item { SectionHeader(title = "Customer Feedback", subtitle = "Service ratings & reviews") }
            items(reviews, key = { it.id }) { rev ->
              Card(shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Text("${rev.rating}/5 • ${rev.jobReference} (${rev.customerName})", style = MaterialTheme.typography.titleSmall)
                  }
                  Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
        }

        2 -> {
          item {
            SectionHeader(
              title = "Service Catalogue",
              subtitle = "Appliance repair & plumbing services",
              trailing = {
                if (isAdmin) {
                  Button(onClick = { showServiceDialog = true }) { Text("+ Service") }
                }
              },
            )
          }
          items(services, key = { it.id }) { svc ->
            Card(shape = MaterialTheme.shapes.medium) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${svc.name} (${svc.categoryEnum.label})", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "${SsmsFinancialCalculator.formatCurrency(svc.baseFee)} • ~${svc.estimatedDurationMins} mins",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                  )
                  Text(svc.description, style = MaterialTheme.typography.bodySmall)
                }
                if (isAdmin) {
                  Switch(checked = svc.active, onCheckedChange = { onToggleServiceActive(svc) })
                } else {
                  StatusBadge(
                    label = if (svc.active) "Active" else "Inactive",
                    tone = toneForStatus(if (svc.active) "ACTIVE" else "INACTIVE"),
                  )
                }
              }
            }
          }

          if (isAdmin) {
            item {
              SectionHeader(title = "User Accounts & Roles", subtitle = "RBAC access control management")
            }
            items(allUsers, key = { it.userId }) { user ->
              Card(shape = MaterialTheme.shapes.medium) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${user.displayName} (${user.email})", style = MaterialTheme.typography.titleSmall)
                    StatusBadge(label = user.roleEnum.label, tone = StatusTone.INFO)
                  }
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(UserRole.entries) { role ->
                      FilterChip(
                        selected = user.roleEnum == role,
                        onClick = { onUpdateUserRole(user.userId, role, user.active) },
                        label = { Text(role.label) },
                      )
                    }
                  }
                }
              }
            }

            item {
              SectionHeader(title = "System Audit Logs", subtitle = "Actor, action & operational history")
            }
            if (auditLogs.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Filled.AdminPanelSettings,
                  title = "No audit events yet",
                  tip = "Operational and financial actions are logged automatically.",
                )
              }
            } else {
              items(auditLogs.take(30), key = { it.id }) { log ->
                Text(
                  "• [${log.actorRole}] ${log.actorName}: ${log.action} on ${log.entityType} — ${log.summary}",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }
        }
      }
    }
  }

  if (showAddressDialog) {
    AddAddressDialog(
      onDismiss = { showAddressDialog = false },
      onAdd = { l, s, c, n ->
        onAddAddress(l, s, c, n, addresses.isEmpty())
        showAddressDialog = false
      },
    )
  }

  if (showApplianceDialog) {
    AddApplianceDialog(
      onDismiss = { showApplianceDialog = false },
      onAdd = { cat, brand, model, serial, prov, exp ->
        onAddAppliance(cat, brand, model, serial, null, prov, exp, null)
        showApplianceDialog = false
      },
    )
  }

  if (showCustomerDialog) {
    AddCustomerRecordDialog(
      onDismiss = { showCustomerDialog = false },
      onSave = { name, type, comp, contact, phone, email, addr ->
        onSaveCustomerRecord(name, type, comp, contact, phone, email, addr)
        showCustomerDialog = false
      },
    )
  }

  if (showTechDialog) {
    AddTechnicianDialog(
      onDismiss = { showTechDialog = false },
      onSave = { uid, name, type, skills, phone ->
        onSaveTechnician(uid, name, type, skills, phone)
        showTechDialog = false
      },
    )
  }

  if (showServiceDialog) {
    AddServiceDialog(
      onDismiss = { showServiceDialog = false },
      onSave = { cat, name, desc, fee, dur ->
        onCreateService(cat, name, desc, fee, dur)
        showServiceDialog = false
      },
    )
  }
}

@Composable
private fun ProfileEditorCard(
  profile: UserProfile?,
  onSave: (String, String, CustomerType, String?, String?) -> Unit,
) {
  var name by remember(profile?.userId) { mutableStateOf(profile?.displayName ?: "") }
  var phone by remember(profile?.userId) { mutableStateOf(profile?.phone ?: "") }
  var custType by remember(profile?.userId) { mutableStateOf(profile?.customerTypeEnum ?: CustomerType.RESIDENTIAL) }
  var company by remember(profile?.userId) { mutableStateOf(profile?.companyName ?: "") }
  var contact by remember(profile?.userId) { mutableStateOf(profile?.contactPerson ?: "") }

  Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("My Profile (${profile?.roleEnum?.label ?: "Customer"})", style = MaterialTheme.typography.titleMedium)
      Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CustomerType.entries.forEach { t ->
          FilterChip(selected = custType == t, onClick = { custType = t }, label = { Text(t.label) })
        }
      }
      OutlinedTextField(name, { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(phone, { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      if (custType == CustomerType.COMMERCIAL) {
        OutlinedTextField(company, { company = it }, label = { Text("Organization / Company Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(contact, { contact = it }, label = { Text("Contact Person") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      }
      Button(
        onClick = { onSave(name, phone, custType, company.ifBlank { null }, contact.ifBlank { null }) },
        modifier = Modifier.testTag("save_profile_button"),
      ) {
        Text("Save Profile")
      }
    }
  }
}

@Composable
private fun AddAddressDialog(onDismiss: () -> Unit, onAdd: (String, String, String, String?) -> Unit) {
  var label by remember { mutableStateOf("Home") }
  var street by remember { mutableStateOf("") }
  var city by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Service Address") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(label, { label = it }, label = { Text("Label (Home / Office)") }, singleLine = true)
        OutlinedTextField(street, { street = it }, label = { Text("Street Address") })
        OutlinedTextField(city, { city = it }, label = { Text("City") }, singleLine = true)
        OutlinedTextField(notes, { notes = it }, label = { Text("Gate / Access Notes") })
      }
    },
    confirmButton = {
      Button(enabled = label.isNotBlank() && street.length >= 2 && city.isNotBlank(), onClick = {
        onAdd(label, street, city, notes.ifBlank { null })
      }) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun AddApplianceDialog(onDismiss: () -> Unit, onAdd: (ApplianceCategory, String, String, String, String?, String?) -> Unit) {
  var cat by remember { mutableStateOf(ApplianceCategory.REFRIGERATOR) }
  var brand by remember { mutableStateOf("") }
  var model by remember { mutableStateOf("") }
  var serial by remember { mutableStateOf("") }
  var prov by remember { mutableStateOf("") }
  var exp by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Register Appliance") },
    text = {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ApplianceCategory.entries) { c ->
              FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) })
            }
          }
        }
        item { OutlinedTextField(brand, { brand = it }, label = { Text("Brand (e.g. LG, Bosch)") }, singleLine = true) }
        item { OutlinedTextField(model, { model = it }, label = { Text("Model") }, singleLine = true) }
        item { OutlinedTextField(serial, { serial = it }, label = { Text("Serial Number") }, singleLine = true) }
        item { OutlinedTextField(prov, { prov = it }, label = { Text("Warranty Provider (optional)") }, singleLine = true) }
        item { OutlinedTextField(exp, { exp = it }, label = { Text("Warranty Expiry (optional)") }, singleLine = true) }
      }
    },
    confirmButton = {
      Button(enabled = brand.isNotBlank() && model.isNotBlank() && serial.isNotBlank(), onClick = {
        onAdd(cat, brand, model, serial, prov.ifBlank { null }, exp.ifBlank { null })
      }) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun AddCustomerRecordDialog(
  onDismiss: () -> Unit,
  onSave: (String, CustomerType, String?, String?, String, String?, String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var type by remember { mutableStateOf(CustomerType.RESIDENTIAL) }
  var company by remember { mutableStateOf("") }
  var contact by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var addr by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Customer Record") },
    text = {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CustomerType.entries.forEach { t ->
              FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
            }
          }
        }
        item { OutlinedTextField(name, { name = it }, label = { Text("Customer Name") }, singleLine = true) }
        if (type == CustomerType.COMMERCIAL) {
          item { OutlinedTextField(company, { company = it }, label = { Text("Organization Name") }, singleLine = true) }
          item { OutlinedTextField(contact, { contact = it }, label = { Text("Contact Person") }, singleLine = true) }
        }
        item { OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true) }
        item { OutlinedTextField(email, { email = it }, label = { Text("Email (optional)") }, singleLine = true) }
        item { OutlinedTextField(addr, { addr = it }, label = { Text("Primary Service Address") }) }
      }
    },
    confirmButton = {
      Button(enabled = name.isNotBlank() && phone.isNotBlank() && addr.length >= 2, onClick = {
        onSave(name, type, company.ifBlank { null }, contact.ifBlank { null }, phone, email.ifBlank { null }, addr)
      }) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun AddTechnicianDialog(
  onDismiss: () -> Unit,
  onSave: (String, String, TechnicianType, String, String) -> Unit,
) {
  var uid by remember { mutableStateOf("") }
  var name by remember { mutableStateOf("") }
  var type by remember { mutableStateOf(TechnicianType.EMPLOYED) }
  var skills by remember { mutableStateOf("Refrigerator, Washer, Plumbing") }
  var phone by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Register Technician") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TechnicianType.entries.forEach { t ->
            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
          }
        }
        OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, singleLine = true)
        OutlinedTextField(uid, { uid = it }, label = { Text("User UID (optional for login link)") }, singleLine = true)
        OutlinedTextField(skills, { skills = it }, label = { Text("Skills (comma separated)") })
        OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true)
      }
    },
    confirmButton = {
      Button(enabled = name.isNotBlank(), onClick = { onSave(uid, name, type, skills, phone) }) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun AddServiceDialog(
  onDismiss: () -> Unit,
  onSave: (ServiceCategory, String, String, Double, Long) -> Unit,
) {
  var cat by remember { mutableStateOf(ServiceCategory.APPLIANCE_REPAIR) }
  var name by remember { mutableStateOf("") }
  var desc by remember { mutableStateOf("") }
  var fee by remember { mutableStateOf("75.0") }
  var dur by remember { mutableStateOf("60") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Service to Catalogue") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ServiceCategory.entries.forEach { c ->
            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) })
          }
        }
        OutlinedTextField(name, { name = it }, label = { Text("Service Name") }, singleLine = true)
        OutlinedTextField(desc, { desc = it }, label = { Text("Description") })
        OutlinedTextField(fee, { fee = it }, label = { Text("Base Fee ($)") }, singleLine = true)
        OutlinedTextField(dur, { dur = it }, label = { Text("Est. Duration (mins)") }, singleLine = true)
      }
    },
    confirmButton = {
      Button(enabled = name.length >= 2 && desc.isNotBlank(), onClick = {
        onSave(cat, name, desc, fee.toDoubleOrNull() ?: 75.0, dur.toLongOrNull() ?: 60L)
      }) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
