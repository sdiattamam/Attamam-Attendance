package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ScheduleWindowStatus
import com.example.data.model.WorkSchedule
import kotlinx.coroutines.delay
import com.example.ui.components.BannerTone
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.util.DateTimeHelper

private enum class ScheduleTimeField(val dialogTitle: String) {
  CLOCK_IN_OPEN("Jam Mulai Absen Masuk Dibuka"),
  CLOCK_IN_CLOSE("Batas Akhir Absen Masuk"),
  WORK_START("Jam Kehadiran (Masuk Kerja)"),
  WORK_END("Jam Pulang Kerja"),
  CLOCK_OUT_OPEN("Jam Mulai Absen Pulang Dibuka"),
  CLOCK_OUT_CLOSE("Batas Akhir Absen Pulang"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScheduleTabContent(
  schedule: WorkSchedule,
  isTableMissing: Boolean,
  isSaving: Boolean,
  onSaveSchedule: (
    clockInOpen: String,
    clockInClose: String,
    workStart: String,
    lateToleranceMinutes: Int,
    workEnd: String,
    clockOutOpen: String,
    clockOutClose: String,
  ) -> Unit,
) {
  var clockInOpen by rememberSaveable(schedule.id, schedule.updatedAt, schedule.displayClockInOpen) {
    mutableStateOf(schedule.displayClockInOpen)
  }
  var clockInClose by rememberSaveable(schedule.id, schedule.updatedAt, schedule.displayClockInClose) {
    mutableStateOf(schedule.displayClockInClose)
  }
  var workStart by rememberSaveable(schedule.id, schedule.updatedAt, schedule.displayWorkStart) {
    mutableStateOf(schedule.displayWorkStart)
  }
  var toleranceMinutes by rememberSaveable(schedule.id, schedule.updatedAt, schedule.lateToleranceMinutes) {
    mutableIntStateOf(schedule.lateToleranceMinutes)
  }
  var workEnd by rememberSaveable(schedule.id, schedule.updatedAt, schedule.displayWorkEnd) {
    mutableStateOf(schedule.displayWorkEnd)
  }
  var clockOutOpen by rememberSaveable(schedule.id, schedule.updatedAt, schedule.displayClockOutOpen) {
    mutableStateOf(schedule.displayClockOutOpen)
  }
  var clockOutClose by rememberSaveable(schedule.id, schedule.updatedAt, schedule.displayClockOutClose) {
    mutableStateOf(schedule.displayClockOutClose)
  }
  var activePickerField by remember { mutableStateOf<ScheduleTimeField?>(null) }
  var nowMinutes by remember { mutableIntStateOf(DateTimeHelper.currentMinutesOfDayWib()) }

  LaunchedEffect(Unit) {
    while (true) {
      delay(10_000L)
      nowMinutes = DateTimeHelper.currentMinutesOfDayWib()
    }
  }

  val previewSchedule = WorkSchedule(
    clockInOpenTime = clockInOpen,
    clockInCloseTime = clockInClose,
    workStartTime = workStart,
    lateToleranceMinutes = toleranceMinutes,
    workEndTime = workEnd,
    clockOutOpenTime = clockOutOpen,
    clockOutCloseTime = clockOutClose,
  )
  val nowFormatted = DateTimeHelper.formatMinutesHhMm(nowMinutes)
  val previewClockInStatus = previewSchedule.clockInWindowStatus(nowMinutes)
  val previewClockOutStatus = previewSchedule.clockOutWindowStatus(nowMinutes)

  activePickerField?.let { field ->
    val currentValue = when (field) {
      ScheduleTimeField.CLOCK_IN_OPEN -> clockInOpen
      ScheduleTimeField.CLOCK_IN_CLOSE -> clockInClose
      ScheduleTimeField.WORK_START -> workStart
      ScheduleTimeField.WORK_END -> workEnd
      ScheduleTimeField.CLOCK_OUT_OPEN -> clockOutOpen
      ScheduleTimeField.CLOCK_OUT_CLOSE -> clockOutClose
    }
    key(field, currentValue) {
      val totalMin = DateTimeHelper.parseHhMmToMinutes(currentValue) ?: (7 * 60)
      val pickerState = rememberTimePickerState(
        initialHour = totalMin / 60,
        initialMinute = totalMin % 60,
        is24Hour = true,
      )

      AlertDialog(
        onDismissRequest = { activePickerField = null },
        title = { Text(field.dialogTitle, style = MaterialTheme.typography.titleMedium) },
        text = {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
          ) {
            TimePicker(state = pickerState)
          }
        },
        confirmButton = {
          Button(
            onClick = {
              val formatted = DateTimeHelper.formatMinutesHhMm(pickerState.hour * 60 + pickerState.minute)
              when (field) {
                ScheduleTimeField.CLOCK_IN_OPEN -> clockInOpen = formatted
                ScheduleTimeField.CLOCK_IN_CLOSE -> clockInClose = formatted
                ScheduleTimeField.WORK_START -> workStart = formatted
                ScheduleTimeField.WORK_END -> workEnd = formatted
                ScheduleTimeField.CLOCK_OUT_OPEN -> clockOutOpen = formatted
                ScheduleTimeField.CLOCK_OUT_CLOSE -> clockOutClose = formatted
              }
              activePickerField = null
            },
            modifier = Modifier.testTag("admin_schedule_picker_confirm"),
          ) { Text("Pilih") }
        },
        dismissButton = {
          TextButton(onClick = { activePickerField = null }) { Text("Batal") }
        },
      )
    }
  }

  val tolerancePresets = listOf(0, 5, 10, 15, 20, 30, 45)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (isTableMissing) {
      item {
        InlineStatusBanner(
          message = "Tabel work_schedules belum ditemukan di Supabase. Saat ini aplikasi memakai jadwal default. Jalankan SQL tambahan di Supabase SQL Editor agar perubahan tersimpan untuk semua pegawai.",
          tone = BannerTone.WARNING,
        )
      }
    }

    // Live Summary Card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Ringkasan Aturan Aktif (WIB)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            StatusPill(
              label = "Tepat ≤ ${previewSchedule.lateCutoffFormatted}",
              background = StatusSuccessContainer,
              foreground = StatusSuccess,
            )
          }
          Text(
            text = "Masuk dibuka: $clockInOpen – $clockInClose WIB  •  Jam hadir: $workStart WIB (+$toleranceMinutes mnt toleransi)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = "Pulang dibuka: $clockOutOpen – $clockOutClose WIB  •  Jam pulang: $workEnd WIB",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = "Simulasi saat ini ($nowFormatted WIB):",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(
              label = when (previewClockInStatus) {
                ScheduleWindowStatus.OPEN -> "Masuk: DIBUKA"
                ScheduleWindowStatus.BEFORE_OPEN -> "Masuk: BELUM BUKA"
                ScheduleWindowStatus.AFTER_CLOSE -> "Masuk: DITUTUP"
              },
              background = when (previewClockInStatus) {
                ScheduleWindowStatus.OPEN -> StatusSuccessContainer
                ScheduleWindowStatus.BEFORE_OPEN -> StatusWarningContainer
                ScheduleWindowStatus.AFTER_CLOSE -> StatusInfoContainer
              },
              foreground = when (previewClockInStatus) {
                ScheduleWindowStatus.OPEN -> StatusSuccess
                ScheduleWindowStatus.BEFORE_OPEN -> StatusWarning
                ScheduleWindowStatus.AFTER_CLOSE -> StatusInfo
              },
            )
            StatusPill(
              label = when (previewClockOutStatus) {
                ScheduleWindowStatus.OPEN -> "Pulang: DIBUKA"
                ScheduleWindowStatus.BEFORE_OPEN -> "Pulang: BELUM BUKA"
                ScheduleWindowStatus.AFTER_CLOSE -> "Pulang: DITUTUP"
              },
              background = when (previewClockOutStatus) {
                ScheduleWindowStatus.OPEN -> StatusSuccessContainer
                ScheduleWindowStatus.BEFORE_OPEN -> StatusWarningContainer
                ScheduleWindowStatus.AFTER_CLOSE -> StatusInfoContainer
              },
              foreground = when (previewClockOutStatus) {
                ScheduleWindowStatus.OPEN -> StatusSuccess
                ScheduleWindowStatus.BEFORE_OPEN -> StatusWarning
                ScheduleWindowStatus.AFTER_CLOSE -> StatusInfo
              },
            )
          }
        }
      }
    }

    // Clock-in settings card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.Login,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Pengaturan Absen Masuk", style = MaterialTheme.typography.titleMedium)
          }
          Spacer(modifier = Modifier.height(4.dp))

          TimeSettingRow(
            icon = Icons.Outlined.Schedule,
            label = "Absen Masuk Dibuka",
            subtitle = "Pegawai baru bisa menekan Absen Masuk mulai jam ini",
            timeValue = "$clockInOpen WIB",
            onClick = { activePickerField = ScheduleTimeField.CLOCK_IN_OPEN },
            testTag = "admin_schedule_in_open",
          )
          HorizontalDivider()
          TimeSettingRow(
            icon = Icons.Outlined.Schedule,
            label = "Jam Kehadiran (Jadwal Masuk)",
            subtitle = "Jam resmi dimulainya kegiatan sekolah",
            timeValue = "$workStart WIB",
            onClick = { activePickerField = ScheduleTimeField.WORK_START },
            testTag = "admin_schedule_work_start",
          )
          HorizontalDivider()
          TimeSettingRow(
            icon = Icons.Outlined.Schedule,
            label = "Absen Masuk Ditutup",
            subtitle = "Batas akhir absen masuk masih diterima",
            timeValue = "$clockInClose WIB",
            onClick = { activePickerField = ScheduleTimeField.CLOCK_IN_CLOSE },
            testTag = "admin_schedule_in_close",
          )
        }
      }
    }

    // Late tolerance card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.Timer,
              contentDescription = null,
              tint = StatusWarning,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Toleransi Keterlambatan", style = MaterialTheme.typography.titleMedium)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "$toleranceMinutes menit",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Lewat dari pukul ${previewSchedule.lateCutoffFormatted} WIB dihitung Terlambat",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = { toleranceMinutes = (toleranceMinutes - 5).coerceAtLeast(0) },
                modifier = Modifier.testTag("admin_schedule_tol_minus"),
              ) {
                Icon(Icons.Outlined.Remove, contentDescription = "Kurangi toleransi 5 menit")
              }
              IconButton(
                onClick = { toleranceMinutes = (toleranceMinutes + 5).coerceAtMost(180) },
                modifier = Modifier.testTag("admin_schedule_tol_plus"),
              ) {
                Icon(Icons.Outlined.Add, contentDescription = "Tambah toleransi 5 menit")
              }
            }
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tolerancePresets) { preset ->
              FilterChip(
                selected = toleranceMinutes == preset,
                onClick = { toleranceMinutes = preset },
                label = { Text("$preset mnt") },
                modifier = Modifier.testTag("admin_schedule_tol_preset_$preset"),
              )
            }
          }
        }
      }
    }

    // Clock-out settings card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.Logout,
              contentDescription = null,
              tint = StatusInfo,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Pengaturan Absen Pulang", style = MaterialTheme.typography.titleMedium)
          }
          Spacer(modifier = Modifier.height(4.dp))

          TimeSettingRow(
            icon = Icons.Outlined.Schedule,
            label = "Absen Pulang Dibuka",
            subtitle = "Pegawai mulai bisa melakukan absen pulang",
            timeValue = "$clockOutOpen WIB",
            onClick = { activePickerField = ScheduleTimeField.CLOCK_OUT_OPEN },
            testTag = "admin_schedule_out_open",
          )
          HorizontalDivider()
          TimeSettingRow(
            icon = Icons.Outlined.Schedule,
            label = "Jam Pulang Kerja",
            subtitle = "Jam resmi berakhirnya kegiatan sekolah",
            timeValue = "$workEnd WIB",
            onClick = { activePickerField = ScheduleTimeField.WORK_END },
            testTag = "admin_schedule_work_end",
          )
          HorizontalDivider()
          TimeSettingRow(
            icon = Icons.Outlined.Schedule,
            label = "Absen Pulang Ditutup",
            subtitle = "Batas akhir absen pulang masih diterima",
            timeValue = "$clockOutClose WIB",
            onClick = { activePickerField = ScheduleTimeField.CLOCK_OUT_CLOSE },
            testTag = "admin_schedule_out_close",
          )
        }
      }
    }

    // Save & Reset Actions
    item {
      Button(
        onClick = {
          onSaveSchedule(
            clockInOpen,
            clockInClose,
            workStart,
            toleranceMinutes,
            workEnd,
            clockOutOpen,
            clockOutClose,
          )
        },
        enabled = !isSaving,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("admin_save_schedule_button"),
      ) {
        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isSaving) "Menyimpan..." else "Simpan Jadwal Jam Kerja",
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    item {
      OutlinedButton(
        onClick = {
          val def = WorkSchedule.DEFAULT
          clockInOpen = def.clockInOpenTime
          clockInClose = def.clockInCloseTime
          workStart = def.workStartTime
          toleranceMinutes = def.lateToleranceMinutes
          workEnd = def.workEndTime
          clockOutOpen = def.clockOutOpenTime
          clockOutClose = def.clockOutCloseTime
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("admin_reset_schedule_button"),
      ) {
        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Isi Ulang ke Default (07:00 + 15 mnt)")
      }
    }

    item { Spacer(modifier = Modifier.height(14.dp)) }
  }
}

@Composable
private fun TimeSettingRow(
  icon: ImageVector,
  label: String,
  subtitle: String,
  timeValue: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(vertical = 10.dp)
      .testTag(testTag),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Spacer(modifier = Modifier.width(8.dp))
    Surface(
      color = StatusInfoContainer,
      shape = RoundedCornerShape(10.dp),
    ) {
      Text(
        text = timeValue,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = StatusInfo,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      )
    }
  }
}
