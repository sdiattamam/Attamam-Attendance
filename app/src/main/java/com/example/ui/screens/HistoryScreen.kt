package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Attendance
import com.example.data.model.AttendanceStatus
import com.example.ui.components.AttendanceStatusBadge
import com.example.ui.components.BannerTone
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InlineStatusBanner
import com.example.util.DateTimeHelper
import com.example.util.UiState
import com.example.viewmodel.HistoryUiState

@Composable
fun HistoryScreen(
  uiState: HistoryUiState,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onSelectStatus: (AttendanceStatus?) -> Unit,
  onRequestPhotoUrl: (attendanceId: String, storedPath: String?) -> Unit,
) {
  val monthLabel = DateTimeHelper.formatMonthLabel(uiState.selectedYear, uiState.selectedMonth)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp)
        .statusBarsPadding(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Riwayat Kehadiran",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )

        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(16.dp),
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = onPreviousMonth,
              modifier = Modifier.testTag("history_prev_month_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = "Bulan sebelumnya",
              )
            }
            Text(
              text = monthLabel,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(
              onClick = onNextMonth,
              modifier = Modifier.testTag("history_next_month_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = "Bulan berikutnya",
              )
            }
          }
        }

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item {
            FilterChip(
              selected = uiState.selectedStatus == null,
              onClick = { onSelectStatus(null) },
              label = { Text("Semua") },
              modifier = Modifier.testTag("history_filter_all"),
            )
          }
          items(AttendanceStatus.entries) { status ->
            FilterChip(
              selected = uiState.selectedStatus == status,
              onClick = { onSelectStatus(status) },
              label = { Text(status.label) },
              modifier = Modifier.testTag("history_filter_${status.dbValue}"),
            )
          }
        }
      }

      when (val state = uiState.recordsState) {
        is UiState.Loading -> {
          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            InlineStatusBanner(message = state.message, tone = BannerTone.ERROR)
          }
        }
        is UiState.Success -> {
          if (state.data.isEmpty()) {
            EmptyStateView(
              icon = Icons.Outlined.EventBusy,
              title = "Belum Ada Catatan Absensi",
              description = "Tidak ditemukan riwayat kehadiran untuk periode $monthLabel.",
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(state.data, key = { it.id }) { item ->
                AttendanceHistoryCard(
                  attendance = item,
                  signedPhotoUrl = uiState.signedPhotoUrls[item.id],
                  onExpandPhoto = { onRequestPhotoUrl(item.id, item.photoUrl) },
                )
              }
              item { Spacer(modifier = Modifier.height(12.dp)) }
            }
          }
        }
        is UiState.Idle -> Unit
      }
    }
  }
}

@Composable
private fun AttendanceHistoryCard(
  attendance: Attendance,
  signedPhotoUrl: String?,
  onExpandPhoto: () -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }

  LaunchedEffect(expanded) {
    if (expanded && !attendance.photoUrl.isNullOrBlank()) {
      onExpandPhoto()
    }
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clickable { expanded = !expanded }
      .testTag("history_item_card_${attendance.date}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = DateTimeHelper.formatDisplayDate(attendance.date),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        AttendanceStatusBadge(status = AttendanceStatus.fromDbValue(attendance.status))
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Masuk",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = DateTimeHelper.formatDisplayTime(attendance.clockInTime),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Pulang",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = DateTimeHelper.formatDisplayTime(attendance.clockOutTime),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        attendance.similarityScore?.let { score ->
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.VerifiedUser,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            val pct = (score * 100.0).coerceIn(0.0, 100.0).toInt()
            Text(
              text = "Cocok $pct%",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (attendance.clockInLat != null && attendance.clockInLng != null) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.LocationOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = String.format(
                java.util.Locale.US,
                "%.4f, %.4f",
                attendance.clockInLat,
                attendance.clockInLng,
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (!attendance.notes.isNullOrBlank()) {
        Text(
          text = "Catatan: ${attendance.notes}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (expanded && !attendance.photoUrl.isNullOrBlank()) {
        if (signedPhotoUrl != null) {
          AsyncImage(
            model = signedPhotoUrl,
            contentDescription = "Foto bukti absensi tanggal ${attendance.date}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth()
              .height(200.dp)
              .clip(RoundedCornerShape(14.dp)),
          )
        } else {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(100.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            }
          }
        }
      } else if (!attendance.photoUrl.isNullOrBlank()) {
        Text(
          text = "Ketuk kartu untuk melihat foto bukti absensi",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}
