package com.example.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.domain.CustomerType
import com.example.domain.TechnicianType
import com.example.domain.UserRole
import com.example.ui.viewmodel.OnboardingDraft

@Composable
fun AuthScreen(
  onAuthSuccess: (OnboardingDraft) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  var selectedRole by remember { mutableStateOf(UserRole.CUSTOMER) }
  var customerType by remember { mutableStateOf(CustomerType.RESIDENTIAL) }
  var fullName by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var companyName by remember { mutableStateOf("") }
  var technicianType by remember { mutableStateOf(TechnicianType.EMPLOYED) }
  var skillsCsv by remember { mutableStateOf("Refrigerator, Washer, Plumbing") }

  fun currentDraft(): OnboardingDraft =
    OnboardingDraft(
      selectedRole = selectedRole,
      customerType = customerType,
      fullName = fullName,
      phone = phone,
      companyName = companyName,
      technicianType = technicianType,
      skillsCsv = skillsCsv,
    )

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = { onAuthSuccess(currentDraft()) },
      onUnauthenticated = {},
      scope = scope,
    )
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              MaterialTheme.colorScheme.primary,
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
              MaterialTheme.colorScheme.background,
            )
          )
        )
        .systemBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = 560.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Build,
              contentDescription = "SSMS Brand Emblem",
              tint = Color.White,
              modifier = Modifier.size(26.dp),
            )
          }
        }
        Column {
          Text(
            text = "Smart Service Manager",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
          )
          Text(
            text = "Appliance Repair & Plumbing Platform",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
          )
        }
      }

      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Image(
            painter = painterResource(id = R.drawable.img_service_hero),
            contentDescription = "Appliance repair and plumbing operations illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(165.dp).clip(MaterialTheme.shapes.medium),
          )

          Text(
            text = "Role Onboarding & Sign-In",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Select your workspace role to tailor onboarding, then authenticate securely with your Google account.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(UserRole.entries) { role ->
              FilterChip(
                selected = selectedRole == role,
                onClick = { selectedRole = role },
                leadingIcon = {
                  Icon(
                    imageVector = roleIcon(role),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                },
                label = { Text(role.label) },
                modifier = Modifier.testTag("onboarding_role_${role.name.lowercase()}"),
              )
            }
          }

          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = roleOnboardingSummary(selectedRole),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input"),
              )
              OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_phone_input"),
              )

              when (selectedRole) {
                UserRole.CUSTOMER -> {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomerType.entries.forEach { type ->
                      FilterChip(
                        selected = customerType == type,
                        onClick = { customerType = type },
                        label = { Text(type.label) },
                        modifier = Modifier.testTag("onboarding_cust_${type.name.lowercase()}"),
                      )
                    }
                  }
                  if (customerType == CustomerType.COMMERCIAL) {
                    OutlinedTextField(
                      value = companyName,
                      onValueChange = { companyName = it },
                      label = { Text("Business / Organization Name") },
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth().testTag("onboarding_company_input"),
                    )
                  }
                }
                UserRole.TECHNICIAN -> {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TechnicianType.entries.forEach { tType ->
                      FilterChip(
                        selected = technicianType == tType,
                        onClick = { technicianType = tType },
                        label = { Text(tType.label) },
                        modifier = Modifier.testTag("onboarding_tech_${tType.name.lowercase()}"),
                      )
                    }
                  }
                  OutlinedTextField(
                    value = skillsCsv,
                    onValueChange = { skillsCsv = it },
                    label = { Text("Trade Specialties (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_skills_input"),
                  )
                }
                else -> Unit
              }
            }
          }

          HorizontalDivider()

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FeatureRow(Icons.Filled.Plumbing, "Self-service & staff booking for appliance repair and plumbing")
            FeatureRow(Icons.Filled.CheckCircle, "Work order dispatch, parts stock transactions & field notes")
            FeatureRow(Icons.AutoMirrored.Filled.ReceiptLong, "Decimal-safe invoicing, payment verification & financial reports")
            FeatureRow(Icons.Filled.Security, "Zero-trust RBAC authentication backed by Google Sign-In")
          }

          if (errorMessage != null) {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = errorMessage ?: "",
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          Button(
            onClick = {
              errorMessage = null
              isLoading = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  isLoading = false
                  onAuthSuccess(currentDraft())
                },
                onAuthError = { msg ->
                  isLoading = false
                  errorMessage = msg
                },
                scope = scope,
                onAuthCancelled = { isLoading = false },
              )
            },
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier =
              Modifier.fillMaxWidth()
                .height(54.dp)
                .testTag("google_sign_in_button"),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp,
              )
              Spacer(Modifier.width(10.dp))
              Text("Signing in...")
            } else {
              Text(
                text = "Sign in with Google (${selectedRole.label})",
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }
}

private fun roleIcon(role: UserRole): ImageVector =
  when (role) {
    UserRole.CUSTOMER -> Icons.Filled.Person
    UserRole.TECHNICIAN -> Icons.Filled.Engineering
    UserRole.MANAGER -> Icons.Filled.ManageAccounts
    UserRole.ACCOUNTANT -> Icons.Filled.AccountBalanceWallet
    UserRole.ADMINISTRATOR -> Icons.Filled.AdminPanelSettings
  }

private fun roleOnboardingSummary(role: UserRole): String =
  when (role) {
    UserRole.CUSTOMER ->
      "Customer onboarding: Instant self-service access to book repairs, save addresses/appliances, and pay invoices."
    UserRole.TECHNICIAN ->
      "Technician onboarding: New accounts start as Customer until an Administrator activates Technician field dispatch access."
    UserRole.MANAGER ->
      "Manager onboarding: Request review, technician dispatch, and inventory control (activated by Administrator)."
    UserRole.ACCOUNTANT ->
      "Accountant onboarding: Invoicing, payment verification, and expense ledger (activated by Administrator)."
    UserRole.ADMINISTRATOR ->
      "Administrator workspace: Full RBAC user management, starter catalogue seeding, and multi-role workspace preview."
  }

@Composable
private fun FeatureRow(icon: ImageVector, text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.secondary,
      modifier = Modifier.size(20.dp),
    )
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
