package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.AttendanceReminderConfig
import com.example.data.local.ClockOutReminderTrigger
import com.example.data.local.ReminderDayMode
import com.example.data.model.WorkSchedule
import com.example.notifications.AttendanceReminderScheduler
import com.example.notifications.ReminderType
import com.example.ui.components.BannerTone
import com.example.ui.components.EmeraldGeometricBanner
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@Composable
fun NotificationSettingsScreen(
  config: AttendanceReminderConfig,
  workSchedule: WorkSchedule,
  onRemindersEnabledChange: (Boolean) -> Unit,
  onClockInEnabledChange: (Boolean) -> Unit,
  onClockOutEnabledChange: (Boolean) -> Unit,
  onClockOutTriggerChange: (ClockOutReminderTrigger) -> Unit,
  onDayModeChange: (ReminderDayMode) -> Unit,
  onSkipRecordedChange: (Boolean) -> Unit,
  onSendTestNotification: (ReminderType) -> Boolean,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasPermission by remember {
    mutableStateOf(AttendanceReminderScheduler.hasNotificationPermission(context))
  }
  var canExactAlarm by remember {
    mutableStateOf(AttendanceReminderScheduler.canScheduleExactAlarms(context))
  }
  var statusFeedback by remember { mutableStateOf<Pair<String, BannerTone>?>(null) }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasPermission = AttendanceReminderScheduler.hasNotificationPermission(context)
        canExactAlarm = AttendanceReminderScheduler.canScheduleExactAlarms(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasPermission = AttendanceReminderScheduler.hasNotificationPermission(context)
    statusFeedback = if (granted || hasPermission) {
      "Izin notifikasi aktif! Pengingat absen masuk & pulang sudah terjadwal." to BannerTone.SUCCESS
    } else {
      "Izin notifikasi belum diberikan. Ketuk 'Buka Pengaturan HP' untuk mengaktifkannya." to BannerTone.WARNING
    }
  }

  val clockOutTime = when (config.clockOutTrigger) {
    ClockOutReminderTrigger.WORK_END -> workSchedule.workEndTime
    ClockOutReminderTrigger.CLOCK_OUT_OPEN -> workSchedule.clockOutOpenTime
  }
  val nextClockInLabel = AttendanceReminderScheduler.formatNextTriggerLabel(
    hhMm = workSchedule.clockInOpenTime,
    dayMode = config.dayMode,
  )
  val nextClockOutLabel = AttendanceReminderScheduler.formatNextTriggerLabel(
    hhMm = clockOutTime,
    dayMode = config.dayMode,
  )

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
        .statusBarsPadding()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("notifications_back_button"),
        ) {
          Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
        }
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Pengingat Notifikasi",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Notifikasi otomatis saat jam absen dibuka & pulang",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      AnimatedVisibility(visible = statusFeedback != null) {
        statusFeedback?.let { (msg, tone) ->
          InlineStatusBanner(message = msg, tone = tone)
        }
      }

      // Live Schedule Preview Banner
      EmeraldGeometricBanner {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = if (config.remindersEnabled && hasPermission) {
                  Icons.Outlined.NotificationsActive
                } else {
                  Icons.Outlined.NotificationsOff
                },
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Status Pengingat",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
            }
            StatusPill(
              label = when {
                !hasPermission -> "Izin Mati"
                config.remindersEnabled -> "Aktif"
                else -> "Nonaktif"
              },
              background = if (config.remindersEnabled && hasPermission) {
                StatusSuccessContainer
              } else {
                StatusWarningContainer
              },
              foreground = if (config.remindersEnabled && hasPermission) {
                StatusSuccess
              } else {
                StatusWarning
              },
            )
          }

          Text(
            text = if (config.remindersEnabled && config.clockInReminderEnabled) {
              "Masuk berikutnya: $nextClockInLabel"
            } else {
              "Pengingat absen masuk: nonaktif"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.94f),
          )
          Text(
            text = if (config.remindersEnabled && config.clockOutReminderEnabled) {
              "Pulang berikutnya: $nextClockOutLabel"
            } else {
              "Pengingat absen pulang: nonaktif"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.94f),
          )
        }
      }

      // Permission Warning Card
      if (!hasPermission) {
        Card(
          colors = CardDefaults.cardColors(containerColor = StatusWarningContainer),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Izin Notifikasi Belum Aktif",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = StatusWarning,
            )
            Text(
              text = "Izinkan notifikasi agar pengingat absen masuk dan absen pulang dapat muncul di layar HP Anda.",
              style = MaterialTheme.typography.bodySmall,
              color = StatusWarning,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Button(
                  onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                  modifier = Modifier.testTag("notifications_grant_permission_button"),
                ) {
                  Text("Izinkan Notifikasi")
                }
              }
              OutlinedButton(
                onClick = {
                  context.startActivity(AttendanceReminderScheduler.createAppNotificationSettingsIntent(context))
                },
                modifier = Modifier.testTag("notifications_open_settings_button"),
              ) {
                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pengaturan HP")
              }
            }
          }
        }
      }

      // Exact Alarm Tip (Android 12+)
      if (hasPermission && !canExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Card(
          colors = CardDefaults.cardColors(containerColor = StatusInfoContainer),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.Alarm,
                contentDescription = null,
                tint = StatusInfo,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Ingin Notifikasi Tepat Menitnya?",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = StatusInfo,
              )
            }
            Text(
              text = "Aktifkan izin 'Alarm & Pengingat' agar notifikasi tidak tertunda oleh penghemat baterai HP.",
              style = MaterialTheme.typography.bodySmall,
              color = StatusInfo,
            )
            OutlinedButton(
              onClick = {
                context.startActivity(AttendanceReminderScheduler.createExactAlarmSettingsIntent(context))
              },
              modifier = Modifier.testTag("notifications_exact_alarm_button"),
            ) {
              Text("Atur Alarm Tepat Waktu")
            }
          }
        }
      }

      // Master Switch
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Aktifkan Pengingat Absensi",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Jadwal mengikuti pengaturan jam kerja admin secara otomatis",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Switch(
            checked = config.remindersEnabled,
            onCheckedChange = { enabled ->
              onRemindersEnabledChange(enabled)
              if (enabled && !hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
            modifier = Modifier.testTag("notifications_master_switch"),
          )
        }
      }

      // Clock-in reminder card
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
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.Login,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Pengingat Absen Masuk",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "Muncul setiap jam absen masuk dibuka",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = config.clockInReminderEnabled && config.remindersEnabled,
              enabled = config.remindersEnabled,
              onCheckedChange = onClockInEnabledChange,
              modifier = Modifier.testTag("notifications_clock_in_switch"),
            )
          }

          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Jam notifikasi (batas tepat ≤ ${workSchedule.lateCutoffFormatted})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "${workSchedule.clockInOpenTime} WIB",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      // Clock-out reminder card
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
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.Logout,
                contentDescription = null,
                tint = StatusInfo,
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Pengingat Absen Pulang",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "Muncul setiap jam pulang tiba",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = config.clockOutReminderEnabled && config.remindersEnabled,
              enabled = config.remindersEnabled,
              onCheckedChange = onClockOutEnabledChange,
              modifier = Modifier.testTag("notifications_clock_out_switch"),
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = config.clockOutTrigger == ClockOutReminderTrigger.WORK_END,
              enabled = config.remindersEnabled && config.clockOutReminderEnabled,
              onClick = { onClockOutTriggerChange(ClockOutReminderTrigger.WORK_END) },
              label = { Text("Jam Pulang (${workSchedule.workEndTime})") },
              modifier = Modifier.testTag("notifications_trigger_work_end"),
            )
            FilterChip(
              selected = config.clockOutTrigger == ClockOutReminderTrigger.CLOCK_OUT_OPEN,
              enabled = config.remindersEnabled && config.clockOutReminderEnabled,
              onClick = { onClockOutTriggerChange(ClockOutReminderTrigger.CLOCK_OUT_OPEN) },
              label = { Text("Saat Dibuka (${workSchedule.clockOutOpenTime})") },
              modifier = Modifier.testTag("notifications_trigger_out_open"),
            )
          }

          Surface(
            color = StatusInfoContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Batas akhir absen pulang pukul ${workSchedule.clockOutCloseTime} WIB",
                style = MaterialTheme.typography.bodySmall,
                color = StatusInfo,
                modifier = Modifier.weight(1f),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "$clockOutTime WIB",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = StatusInfo,
              )
            }
          }
        }
      }

      // Day Mode & Smart Skip card
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.CalendarToday,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Hari Aktif & Opsi Pintar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ReminderDayMode.entries) { mode ->
              FilterChip(
                selected = config.dayMode == mode,
                enabled = config.remindersEnabled,
                onClick = { onDayModeChange(mode) },
                label = { Text(mode.label) },
                modifier = Modifier.testTag("notifications_day_mode_${mode.name.lowercase()}"),
              )
            }
          }

          HorizontalDivider()

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Lewati Jika Sudah Absen",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
              )
              Text(
                text = "Tidak memunculkan pengingat bila Anda sudah absen hari itu",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
              checked = config.skipIfAlreadyRecorded,
              enabled = config.remindersEnabled,
              onCheckedChange = onSkipRecordedChange,
              modifier = Modifier.testTag("notifications_skip_recorded_switch"),
            )
          }
        }
      }

      // Test Notifications Card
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
          Text(
            text = "Uji Coba Notifikasi",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Kirim contoh notifikasi sekarang untuk memastikan suara & tampilan muncul di HP Anda.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = {
                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  return@OutlinedButton
                }
                val sent = onSendTestNotification(ReminderType.CLOCK_IN)
                statusFeedback = if (sent) {
                  "Notifikasi tes absen masuk dikirim! Cek bilah notifikasi HP Anda." to BannerTone.SUCCESS
                } else {
                  "Gagal mengirim notifikasi. Pastikan izin notifikasi aplikasi aktif di Pengaturan HP." to BannerTone.ERROR
                }
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("notifications_test_in_button"),
            ) {
              Text("Tes Masuk")
            }
            OutlinedButton(
              onClick = {
                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  return@OutlinedButton
                }
                val sent = onSendTestNotification(ReminderType.CLOCK_OUT)
                statusFeedback = if (sent) {
                  "Notifikasi tes absen pulang dikirim! Cek bilah notifikasi HP Anda." to BannerTone.SUCCESS
                } else {
                  "Gagal mengirim notifikasi. Pastikan izin notifikasi aplikasi aktif di Pengaturan HP." to BannerTone.ERROR
                }
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("notifications_test_out_button"),
            ) {
              Text("Tes Pulang")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
    }
  }
}
