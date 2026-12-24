package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.local.AppThemeMode
import com.example.data.local.AttendanceReminderConfig
import com.example.data.local.ClockOutReminderTrigger
import com.example.data.model.AttendanceStatus
import com.example.data.model.Profile
import com.example.data.model.ScheduleWindowStatus
import com.example.notifications.AttendanceReminderScheduler
import com.example.ui.components.AttendanceStatusBadge
import com.example.ui.components.BannerTone
import com.example.ui.components.EmeraldGeometricBanner
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SummaryStatCard
import com.example.ui.components.ThemeModeToggleButton
import com.example.ui.theme.LocalAppAppearance
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.util.DateTimeHelper
import com.example.util.LocationHelper
import com.example.viewmodel.AttendanceUiState

@Composable
fun HomeScreen(
  profile: Profile?,
  userEmail: String?,
  uiState: AttendanceUiState,
  reminderConfig: AttendanceReminderConfig = AttendanceReminderConfig(),
  onRefresh: () -> Unit,
  onClockInClick: () -> Unit,
  onClockOutClick: () -> Unit,
  onEnrollFaceClick: () -> Unit,
  onNavigateHistory: () -> Unit,
  onNavigateLeave: () -> Unit,
  onToggleReminders: (Boolean) -> Unit = {},
  onDismissNotificationBanner: () -> Unit = {},
  onSetThemeMode: (AppThemeMode) -> Unit = {},
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var hasNotificationPermission by remember {
    mutableStateOf(AttendanceReminderScheduler.hasNotificationPermission(context))
  }
  var nowMinutes by remember { mutableIntStateOf(DateTimeHelper.currentMinutesOfDayWib()) }
  var todayIso by remember { mutableStateOf(DateTimeHelper.todayIsoDate()) }
  var hasResumedOnce by remember { mutableStateOf(false) }

  // Perbarui jam aktif secara berkala agar tombol absen otomatis terbuka/tertutup tepat saat waktunya
  LaunchedEffect(Unit) {
    while (true) {
      delay(10_000L)
      nowMinutes = DateTimeHelper.currentMinutesOfDayWib()
      todayIso = DateTimeHelper.todayIsoDate()
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasNotificationPermission = AttendanceReminderScheduler.hasNotificationPermission(context)
        nowMinutes = DateTimeHelper.currentMinutesOfDayWib()
        todayIso = DateTimeHelper.todayIsoDate()
        if (hasResumedOnce) {
          onRefresh()
        } else {
          hasResumedOnce = true
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }
  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) {
    hasNotificationPermission = AttendanceReminderScheduler.hasNotificationPermission(context)
  }

  val today = uiState.todayAttendance
  val hasClockedIn = today?.clockInTime != null
  val hasClockedOut = today?.clockOutTime != null
  val schedule = uiState.workSchedule
  val clockOutReminderTime = when (reminderConfig.clockOutTrigger) {
    ClockOutReminderTrigger.WORK_END -> schedule.displayWorkEnd
    ClockOutReminderTrigger.CLOCK_OUT_OPEN -> schedule.displayClockOutOpen
  }
  val nowFormatted = DateTimeHelper.formatMinutesHhMm(nowMinutes)
  val clockInWindow = schedule.clockInWindowStatus(nowMinutes)
  val clockOutWindow = schedule.clockOutWindowStatus(nowMinutes)
  val isDifferentTz = remember(nowMinutes) { DateTimeHelper.isDeviceTimeZoneDifferentFromWib() }
  val deviceTzLabel = remember(nowMinutes) { DateTimeHelper.deviceTimeZoneOffsetLabel() }
  val displayName = profile?.fullName?.takeIf { it.isNotBlank() } ?: userEmail?.substringBefore("@") ?: "Guru At-Tamam"
  val (year, month) = DateTimeHelper.currentYearMonthWib()
  val todayLabel = DateTimeHelper.formatDisplayDate(todayIso)
  val monthLabel = DateTimeHelper.formatMonthLabel(year, month)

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
        .verticalScroll(rememberScrollState())
        .statusBarsPadding()
        .padding(horizontal = 20.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      val appearance = LocalAppAppearance.current
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = Color.White,
          shape = CircleShape,
          shadowElevation = 2.dp,
          modifier = Modifier.size(48.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.logo_sdi_attamam),
            contentDescription = "Logo SD Islam At-Tamam",
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxSize()
              .padding(4.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = appearance.schoolName,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Halo, $displayName",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = todayLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          ThemeModeToggleButton(
            onSetThemeMode = onSetThemeMode,
            testTag = "home_theme_toggle_button",
          )
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("home_refresh_button"),
          ) {
            if (uiState.isLoadingDashboard) {
              CircularProgressIndicator(
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp),
              )
            } else {
              Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = "Muat ulang ringkasan",
                tint = MaterialTheme.colorScheme.onBackground,
              )
            }
          }
        }
      }

      AnimatedVisibility(visible = !uiState.dashboardError.isNullOrBlank()) {
        InlineStatusBanner(
          message = uiState.dashboardError.orEmpty(),
          tone = BannerTone.ERROR,
        )
      }

      AnimatedVisibility(visible = !uiState.scheduleSyncError.isNullOrBlank()) {
        InlineStatusBanner(
          message = "${uiState.scheduleSyncError.orEmpty()} Ketuk tombol muat ulang untuk menyinkronkan jadwal terbaru.",
          tone = BannerTone.WARNING,
        )
      }

      AnimatedVisibility(
        visible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
          reminderConfig.remindersEnabled &&
          !hasNotificationPermission &&
          !reminderConfig.bannerDismissed
      ) {
        Card(
          colors = CardDefaults.cardColors(containerColor = StatusInfoContainer),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("home_notification_prompt_card"),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.NotificationsActive,
                contentDescription = null,
                tint = StatusInfo,
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Aktifkan Pengingat Absen",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = StatusInfo,
                )
                Text(
                  text = "Terima notifikasi setiap jam masuk (${schedule.displayClockInOpen}) & pulang ($clockOutReminderTime WIB).",
                  style = MaterialTheme.typography.bodySmall,
                  color = StatusInfo.copy(alpha = 0.9f),
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              TextButton(
                onClick = onDismissNotificationBanner,
                modifier = Modifier.testTag("home_notification_dismiss_button"),
              ) {
                Text("Nanti")
              }
              Spacer(modifier = Modifier.width(6.dp))
              Button(
                onClick = {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                },
                modifier = Modifier.testTag("home_notification_allow_button"),
              ) {
                Text("Aktifkan")
              }
            }
          }
        }
      }

      AnimatedVisibility(visible = profile != null && !profile.hasFaceEnrolled) {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEnrollFaceClick)
            .testTag("home_enroll_prompt_card"),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Outlined.Face,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.size(24.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Wajah Belum Terdaftar",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Text(
                text = "Ketuk di sini untuk merekam wajah sebelum absen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
              )
            }
            Icon(
              imageVector = Icons.Outlined.ChevronRight,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }

      EmeraldGeometricBanner {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "Presensi Hari Ini",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.LocationOn,
                  contentDescription = null,
                  tint = Color.White.copy(alpha = 0.85f),
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = uiState.officeLocation?.let {
                    "${it.name} (radius ${it.radiusMeters} m)"
                  } ?: "Lokasi sekolah belum diatur",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.9f),
                )
              }
            }
            if (today != null) {
              AttendanceStatusBadge(
                status = AttendanceStatus.fromDbValue(today.status),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            TimeSummaryBox(
              label = "Jam Masuk",
              time = DateTimeHelper.formatDisplayTime(today?.clockInTime),
              icon = Icons.AutoMirrored.Outlined.Login,
              modifier = Modifier.weight(1f),
            )
            TimeSummaryBox(
              label = "Jam Pulang",
              time = DateTimeHelper.formatDisplayTime(today?.clockOutTime),
              icon = Icons.AutoMirrored.Outlined.Logout,
              modifier = Modifier.weight(1f),
            )
          }

          uiState.geofenceStatus?.let { geo ->
            val distanceText = LocationHelper.formatMetersId(geo.distanceInMeters)
            Text(
              text = if (geo.insideSchoolRadius) {
                "GPS terverifikasi: dalam radius ($distanceText dari titik sekolah)"
              } else {
                "GPS di luar radius: $distanceText (batas ${geo.radiusLimitMeters} m)"
              },
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.92f),
            )
          }

          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Sekarang: $nowFormatted WIB • Masuk ${schedule.displayClockInOpen}–${schedule.displayClockInClose} • Tepat ≤ ${schedule.lateCutoffFormatted} • Pulang ${schedule.displayClockOutOpen}–${schedule.displayClockOutClose}",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.92f),
            )
            if (isDifferentTz) {
              Text(
                text = "Zona waktu perangkat Anda $deviceTzLabel; tombol absen mengikuti jam WIB (UTC+7).",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            val clockInEnabled = !hasClockedIn && clockInWindow == ScheduleWindowStatus.OPEN
            val clockInLabel = when {
              hasClockedIn -> "Sudah Masuk"
              clockInWindow == ScheduleWindowStatus.BEFORE_OPEN -> "Buka ${schedule.displayClockInOpen}"
              clockInWindow == ScheduleWindowStatus.AFTER_CLOSE -> "Masuk Ditutup"
              else -> "Absen Masuk"
            }
            Button(
              onClick = onClockInClick,
              enabled = clockInEnabled,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                disabledContainerColor = Color.White.copy(alpha = 0.22f),
                disabledContentColor = Color.White.copy(alpha = 0.72f),
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("home_clock_in_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Face,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = clockInLabel,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
            }

            val clockOutEnabled = hasClockedIn && !hasClockedOut && clockOutWindow == ScheduleWindowStatus.OPEN
            val clockOutLabel = when {
              hasClockedOut -> "Sudah Pulang"
              !hasClockedIn -> "Absen Pulang"
              clockOutWindow == ScheduleWindowStatus.BEFORE_OPEN -> "Buka ${schedule.displayClockOutOpen}"
              clockOutWindow == ScheduleWindowStatus.AFTER_CLOSE -> "Pulang Ditutup"
              else -> "Absen Pulang"
            }
            OutlinedButton(
              onClick = onClockOutClick,
              enabled = clockOutEnabled,
              colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color.White,
                disabledContentColor = Color.White.copy(alpha = 0.55f),
              ),
              border = androidx.compose.foundation.BorderStroke(
                1.dp,
                Color.White.copy(alpha = if (clockOutEnabled) 0.75f else 0.30f),
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("home_clock_out_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.AccessTime,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = clockOutLabel,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
            }
          }

          val windowStatusHint = when {
            !hasClockedIn && clockInWindow == ScheduleWindowStatus.BEFORE_OPEN ->
              "Absen masuk belum dibuka. Akan terbuka otomatis pukul ${schedule.displayClockInOpen} WIB."
            !hasClockedIn && clockInWindow == ScheduleWindowStatus.AFTER_CLOSE ->
              "Waktu absen masuk sudah tutup (batas ${schedule.displayClockInClose} WIB, sekarang $nowFormatted WIB)."
            hasClockedIn && !hasClockedOut && clockOutWindow == ScheduleWindowStatus.BEFORE_OPEN ->
              "Absen pulang belum dibuka. Akan terbuka otomatis pukul ${schedule.displayClockOutOpen} WIB."
            hasClockedIn && !hasClockedOut && clockOutWindow == ScheduleWindowStatus.AFTER_CLOSE ->
              "Waktu absen pulang sudah tutup (batas ${schedule.displayClockOutClose} WIB, sekarang $nowFormatted WIB)."
            else -> null
          }
          if (windowStatusHint != null) {
            Text(
              text = windowStatusHint,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.86f),
              modifier = Modifier.testTag("home_window_status_hint"),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
          title = "Ringkasan Kehadiran",
          subtitle = "Periode $monthLabel",
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SummaryStatCard(
            label = "Hadir",
            value = uiState.monthlySummary.totalHadir,
            icon = Icons.Outlined.CheckCircle,
            accentColor = StatusSuccess,
            containerColor = StatusSuccessContainer,
            modifier = Modifier.weight(1f),
          )
          SummaryStatCard(
            label = "Terlambat",
            value = uiState.monthlySummary.totalTerlambat,
            icon = Icons.Outlined.Schedule,
            accentColor = StatusWarning,
            containerColor = StatusWarningContainer,
            modifier = Modifier.weight(1f),
          )
          SummaryStatCard(
            label = "Izin / Sakit",
            value = uiState.monthlySummary.totalIzinGabungan,
            icon = Icons.Outlined.EventNote,
            accentColor = StatusInfo,
            containerColor = StatusInfoContainer,
            modifier = Modifier.weight(1f),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "Akses Cepat")
        QuickActionTile(
          icon = Icons.Outlined.History,
          title = "Riwayat Kehadiran",
          subtitle = "Lihat rekap harian, filter bulan & foto bukti",
          onClick = onNavigateHistory,
          tag = "home_quick_history_tile",
        )
        QuickActionTile(
          icon = Icons.Outlined.EventNote,
          title = "Pengajuan Izin & Cuti",
          subtitle = "Kirim permohonan izin, sakit, atau cuti mengajar",
          onClick = onNavigateLeave,
          tag = "home_quick_leave_tile",
        )
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Outlined.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Notifikasi Pengingat",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (reminderConfig.remindersEnabled) {
                  "Aktif • Masuk ${schedule.displayClockInOpen} • Pulang $clockOutReminderTime WIB"
                } else {
                  "Nonaktif"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            androidx.compose.material3.Switch(
              checked = reminderConfig.remindersEnabled,
              onCheckedChange = { enabled ->
                onToggleReminders(enabled)
                if (enabled &&
                  Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                  !AttendanceReminderScheduler.hasNotificationPermission(context)
                ) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
              },
              modifier = Modifier.testTag("home_reminders_toggle_switch"),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun TimeSummaryBox(
  label: String,
  time: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color.White.copy(alpha = 0.14f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.85f),
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.78f),
        )
        Text(
          text = time,
          style = MaterialTheme.typography.titleSmall,
          color = Color.White,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@Composable
private fun QuickActionTile(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  tag: String,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        imageVector = Icons.Outlined.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
