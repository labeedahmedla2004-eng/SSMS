package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DashboardTicket
import com.example.domain.ServiceCategory
import com.example.domain.TicketKind
import com.example.domain.UrgencyLevel
import com.example.domain.UserRole
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveTicketCard(
  ticket: DashboardTicket,
  effectiveRole: UserRole,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isPlumbing = ticket.category == ServiceCategory.PLUMBING
  val categoryIcon =
    if (isPlumbing) Icons.Filled.Plumbing else Icons.Filled.HomeRepairService
  val categoryTint =
    if (isPlumbing) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
  val categoryContainer =
    if (isPlumbing) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer

  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = if (ticket.needsAttention) 2.dp else 1.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clickable(onClick = onClick)
        .testTag("dashboard_ticket_card_${ticket.referenceCode}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            color = categoryContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(38.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = categoryIcon,
                contentDescription = ticket.category.label,
                tint = categoryTint,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = ticket.referenceCode,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = if (ticket.kind == TicketKind.REQUEST) "Request" else "Job",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            Text(
              text = "${ticket.title} • ${ticket.category.label}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(Modifier.width(8.dp))
        StatusBadge(
          label = ticket.statusLabel,
          tone = toneForStatus(ticket.statusRaw),
        )
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (ticket.urgency == UrgencyLevel.EMERGENCY || ticket.urgency == UrgencyLevel.HIGH) {
          val isEmergency = ticket.urgency == UrgencyLevel.EMERGENCY
          Surface(
            color = if (isEmergency) StatusDangerBg else StatusWarningBg,
            shape = RoundedCornerShape(999.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.PriorityHigh,
                contentDescription = ticket.urgency.label,
                tint = if (isEmergency) StatusDanger else StatusWarning,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = ticket.urgency.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isEmergency) StatusDanger else StatusWarning,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        if (effectiveRole != UserRole.CUSTOMER && ticket.customerName.isNotBlank()) {
          TicketMetaTag(
            icon = null,
            text = ticket.customerName,
          )
        }
        if (ticket.scheduleSlot.isNotBlank()) {
          TicketMetaTag(
            icon = Icons.Filled.Schedule,
            text = ticket.scheduleSlot,
          )
        }
        if (ticket.kind == TicketKind.WORK_ORDER && effectiveRole != UserRole.TECHNICIAN) {
          val techLabel =
            if (ticket.assignedTechNames.isEmpty()) "Unassigned"
            else ticket.assignedTechNames.joinToString(", ")
          TicketMetaTag(
            icon = Icons.Filled.Engineering,
            text = techLabel,
          )
        }
      }

      if (ticket.address.isNotBlank()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = ticket.address,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Surface(
        color =
          if (ticket.needsAttention) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = ticket.actionHint,
            style = MaterialTheme.typography.labelMedium,
            color =
              if (ticket.needsAttention) MaterialTheme.colorScheme.onSecondaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "Open ticket",
            tint =
              if (ticket.needsAttention) MaterialTheme.colorScheme.onSecondaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun TicketMetaTag(
  icon: androidx.compose.ui.graphics.vector.ImageVector?,
  text: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(13.dp),
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
