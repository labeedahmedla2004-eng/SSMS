package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CustomerType
import com.example.domain.TechnicianType
import com.example.domain.UserProfile
import com.example.domain.UserRole
import com.example.ui.components.StatusBadge
import com.example.ui.components.StatusTone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserProfilePanel(
  profile: UserProfile?,
  effectiveRole: UserRole,
  addressesCount: Int,
  appliancesCount: Int,
  onSaveProfile: (
    displayName: String,
    phone: String,
    customerType: CustomerType,
    companyName: String?,
    contactPerson: String?,
    available: Boolean,
    technicianType: TechnicianType?,
    skillsCsv: String,
  ) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var custType by remember { mutableStateOf(CustomerType.RESIDENTIAL) }
  var company by remember { mutableStateOf("") }
  var contact by remember { mutableStateOf("") }
  var available by remember { mutableStateOf(true) }
  var techType by remember { mutableStateOf(TechnicianType.EMPLOYED) }
  var skillsCsv by remember { mutableStateOf("") }

  fun syncFromProfile() {
    name = profile?.displayName ?: ""
    phone = profile?.phone ?: ""
    custType = profile?.customerTypeEnum ?: CustomerType.RESIDENTIAL
    company = profile?.companyName ?: ""
    contact = profile?.contactPerson ?: ""
    available = profile?.available ?: true
    techType = TechnicianType.fromRaw(profile?.technicianType)
    skillsCsv = profile?.skills?.joinToString(", ") ?: ""
  }

  LaunchedEffect(
    profile?.userId,
    profile?.updatedAt,
    profile?.displayName,
    profile?.phone,
    profile?.customerType,
    profile?.companyName,
    profile?.contactPerson,
    profile?.available,
    profile?.technicianType,
    profile?.skills,
  ) {
    syncFromProfile()
  }

  val initials = remember(profile?.displayName, profile?.email) {
    val source = profile?.displayName?.trim()?.ifBlank { profile.email } ?: "SS"
    source.split(" ")
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercase() }
      .ifBlank { "SS" }
  }

  Column(
    modifier = Modifier.fillMaxWidth().testTag("user_profile_panel"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Profile Identity Summary Header
    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .background(
              Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
              )
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(54.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = initials,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = profile?.displayName?.ifBlank { "SSMS Member" } ?: "SSMS Member",
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
            )
            Text(
              text = profile?.email ?: "",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.85f),
            )
          }
          StatusBadge(
            label = if (profile?.active != false) "Active" else "Inactive",
            tone = if (profile?.active != false) StatusTone.SUCCESS else StatusTone.DANGER,
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = Color.White.copy(alpha = 0.18f),
            shape = MaterialTheme.shapes.small,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = profileRoleIcon(effectiveRole),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "${effectiveRole.label} Workspace",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }
          Text(
            text = "$addressesCount addresses • $appliancesCount appliances",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
          )
        }
      }
    }

    // Personal Details Editor
    Card(
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Personal Details", style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Full Name") },
          leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
        )

        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Phone Number") },
          leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("profile_phone_input"),
        )

        OutlinedTextField(
          value = profile?.email ?: "",
          onValueChange = {},
          readOnly = true,
          enabled = false,
          label = { Text("Verified Google Email") },
          leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("profile_email_readonly"),
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        Text("${effectiveRole.label} Information", style = MaterialTheme.typography.titleMedium)

        when (effectiveRole) {
          UserRole.CUSTOMER -> {
            Text(
              text = "Account Classification",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CustomerType.entries.forEach { t ->
                FilterChip(
                  selected = custType == t,
                  onClick = { custType = t },
                  label = { Text(t.label) },
                  modifier = Modifier.testTag("profile_cust_type_${t.name.lowercase()}"),
                )
              }
            }
            if (custType == CustomerType.COMMERCIAL) {
              OutlinedTextField(
                value = company,
                onValueChange = { company = it },
                label = { Text("Organization / Company Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("profile_company_input"),
              )
              OutlinedTextField(
                value = contact,
                onValueChange = { contact = it },
                label = { Text("Primary Contact Person") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("profile_contact_input"),
              )
            }
          }

          UserRole.TECHNICIAN -> {
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Field Dispatch Availability", style = MaterialTheme.typography.titleSmall)
                  Text(
                    text = if (available) "Available for manager job assignments" else "Marked busy / off shift",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = available,
                  onCheckedChange = { available = it },
                  modifier = Modifier.testTag("profile_tech_available_switch"),
                )
              }
            }

            Text(
              text = "Employment Classification",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TechnicianType.entries.forEach { t ->
                FilterChip(
                  selected = techType == t,
                  onClick = { techType = t },
                  label = { Text(t.label) },
                  modifier = Modifier.testTag("profile_tech_type_${t.name.lowercase()}"),
                )
              }
            }

            OutlinedTextField(
              value = skillsCsv,
              onValueChange = { skillsCsv = it },
              label = { Text("Trade Specialties (comma-separated)") },
              placeholder = { Text("Refrigerator, Washer, Plumbing") },
              modifier = Modifier.fillMaxWidth().testTag("profile_tech_skills_input"),
            )

            val skillChips = skillsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
            if (skillChips.isNotEmpty()) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                skillChips.forEach { skill ->
                  AssistChip(
                    onClick = {},
                    label = { Text(skill) },
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    },
                  )
                }
              }
            }
          }

          UserRole.MANAGER, UserRole.ACCOUNTANT, UserRole.ADMINISTRATOR -> {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Badge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "${effectiveRole.label} Operational Scope",
                    style = MaterialTheme.typography.titleSmall,
                  )
                }
                Text(
                  text = roleResponsibilityText(effectiveRole),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("On-Duty Status", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = if (available) "Active on operational roster" else "Away / out of office",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = available,
                onCheckedChange = { available = it },
                modifier = Modifier.testTag("profile_staff_available_switch"),
              )
            }

            Text(
              text = "Personal Service Account Preference",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CustomerType.entries.forEach { t ->
                FilterChip(
                  selected = custType == t,
                  onClick = { custType = t },
                  label = { Text(t.label) },
                )
              }
            }
            if (custType == CustomerType.COMMERCIAL) {
              OutlinedTextField(
                value = company,
                onValueChange = { company = it },
                label = { Text("Organization / Company Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              OutlinedTextField(
                value = contact,
                onValueChange = { contact = it },
                label = { Text("Contact Person") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            enabled = name.trim().isNotBlank(),
            onClick = {
              onSaveProfile(
                name,
                phone,
                custType,
                if (custType == CustomerType.COMMERCIAL) company.ifBlank { null } else null,
                if (custType == CustomerType.COMMERCIAL) contact.ifBlank { null } else null,
                available,
                if (effectiveRole == UserRole.TECHNICIAN) techType else profile?.technicianType?.let { TechnicianType.fromRaw(it) },
                skillsCsv,
              )
            },
            modifier = Modifier.weight(1f).testTag("save_profile_button"),
          ) {
            Icon(Icons.Filled.Save, contentDescription = null)
            Text(" Save Profile", modifier = Modifier.padding(start = 6.dp))
          }
          OutlinedButton(
            onClick = { syncFromProfile() },
            modifier = Modifier.testTag("reset_profile_button"),
          ) {
            Text("Reset")
          }
        }
      }
    }
  }
}

private fun profileRoleIcon(role: UserRole): ImageVector =
  when (role) {
    UserRole.CUSTOMER -> Icons.Filled.Person
    UserRole.TECHNICIAN -> Icons.Filled.Engineering
    UserRole.MANAGER -> Icons.Filled.ManageAccounts
    UserRole.ACCOUNTANT -> Icons.Filled.AccountBalanceWallet
    UserRole.ADMINISTRATOR -> Icons.Filled.AdminPanelSettings
  }

private fun roleResponsibilityText(role: UserRole): String =
  when (role) {
    UserRole.MANAGER ->
      "Approve or reject incoming service requests, assign technicians with conflict checking, and oversee spare parts inventory."
    UserRole.ACCOUNTANT ->
      "Issue customer invoices, confirm bank/online payment transfers, log expenses, and manage warranty claims."
    UserRole.ADMINISTRATOR ->
      "Full platform governance: manage user RBAC roles, service catalogue, technician roster, audit logs, and all operational workspaces."
    else -> ""
  }
