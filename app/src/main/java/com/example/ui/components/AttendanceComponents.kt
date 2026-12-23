package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceStatus
import com.example.data.model.LeaveStatus
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

enum class BannerTone {
  SUCCESS, WARNING, ERROR, INFO
}

@Composable
fun InlineStatusBanner(
  message: String,
  tone: BannerTone,
  modifier: Modifier = Modifier,
) {
  val (containerColor, contentColor, icon) = when (tone) {
    BannerTone.SUCCESS -> Triple(StatusSuccessContainer, StatusSuccess, Icons.Outlined.CheckCircle)
    BannerTone.WARNING -> Triple(StatusWarningContainer, StatusWarning, Icons.Outlined.WarningAmber)
    BannerTone.ERROR -> Triple(StatusErrorContainer, StatusError, Icons.Outlined.ErrorOutline)
    BannerTone.INFO -> Triple(StatusInfoContainer, StatusInfo, Icons.Outlined.Info)
  }

  Surface(
    color = containerColor,
    shape = RoundedCornerShape(14.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = contentColor,
      )
    }
  }
}

@Composable
fun AttendanceStatusBadge(
  status: AttendanceStatus,
  modifier: Modifier = Modifier,
) {
  val (bg, fg) = when (status) {
    AttendanceStatus.HADIR -> StatusSuccessContainer to StatusSuccess
    AttendanceStatus.TERLAMBAT -> StatusWarningContainer to StatusWarning
    AttendanceStatus.IZIN -> StatusInfoContainer to StatusInfo
    AttendanceStatus.SAKIT -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
  }

  StatusPill(label = status.label, background = bg, foreground = fg, modifier = modifier)
}

@Composable
fun LeaveStatusBadge(
  status: LeaveStatus,
  modifier: Modifier = Modifier,
) {
  val (bg, fg) = when (status) {
    LeaveStatus.PENDING -> StatusWarningContainer to StatusWarning
    LeaveStatus.APPROVED -> StatusSuccessContainer to StatusSuccess
    LeaveStatus.REJECTED -> StatusErrorContainer to StatusError
  }

  StatusPill(label = status.label, background = bg, foreground = fg, modifier = modifier)
}

@Composable
fun StatusPill(
  label: String,
  background: Color,
  foreground: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = background,
    shape = RoundedCornerShape(50),
    modifier = modifier,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = foreground,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
    )
  }
}

@Composable
fun SummaryStatCard(
  label: String,
  value: Int,
  icon: ImageVector,
  accentColor: Color,
  containerColor: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = RoundedCornerShape(18.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalAlignment = Alignment.Start,
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(CircleShape)
          .background(containerColor),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = value.toString(),
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  trailing: (@Composable () -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (trailing != null) {
      trailing()
    }
  }
}

@Composable
fun EmptyStateView(
  icon: ImageVector,
  title: String,
  description: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 24.dp, vertical = 40.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(64.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(30.dp),
      )
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = description,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
fun EmeraldGeometricBanner(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .background(
        Brush.linearGradient(
          colors = listOf(primary, primary.copy(alpha = 0.88f))
        )
      )
      .drawBehind {
        drawCircle(
          color = Color.White.copy(alpha = 0.08f),
          radius = size.minDimension * 0.72f,
          center = Offset(size.width * 0.92f, size.height * 0.12f),
        )
        drawCircle(
          color = secondary.copy(alpha = 0.22f),
          radius = size.minDimension * 0.44f,
          center = Offset(size.width * 0.08f, size.height * 0.95f),
        )
      },
  ) {
    content()
  }
}
