package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AttendanceReminderConfig
import com.example.data.local.ClockOutReminderTrigger
import com.example.data.local.ReminderDayMode
import com.example.data.model.WorkSchedule
import com.example.util.DateTimeHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class ReminderType(val action: String, val requestCode: Int, val notificationId: Int) {
  CLOCK_IN(
    action = "com.example.action.ATTENDANCE_REMINDER_CLOCK_IN",
    requestCode = 1101,
    notificationId = 2101,
  ),
  CLOCK_OUT(
    action = "com.example.action.ATTENDANCE_REMINDER_CLOCK_OUT",
    requestCode = 1102,
    notificationId = 2102,
  );

  companion object {
    fun fromAction(action: String?): ReminderType? =
      entries.firstOrNull { it.action == action }
  }
}

data class CachedReminderState(
  val remindersEnabled: Boolean = true,
  val clockInEnabled: Boolean = true,
  val clockOutEnabled: Boolean = true,
  val clockOutTrigger: ClockOutReminderTrigger = ClockOutReminderTrigger.WORK_END,
  val dayMode: ReminderDayMode = ReminderDayMode.EVERY_DAY,
  val skipIfAlreadyRecorded: Boolean = true,
  val clockInOpenTime: String = WorkSchedule.DEFAULT.clockInOpenTime,
  val clockInCloseTime: String = WorkSchedule.DEFAULT.clockInCloseTime,
  val workStartTime: String = WorkSchedule.DEFAULT.workStartTime,
  val lateCutoffTime: String = WorkSchedule.DEFAULT.lateCutoffFormatted,
  val workEndTime: String = WorkSchedule.DEFAULT.workEndTime,
  val clockOutOpenTime: String = WorkSchedule.DEFAULT.clockOutOpenTime,
  val clockOutCloseTime: String = WorkSchedule.DEFAULT.clockOutCloseTime,
  val schoolName: String = "SD Islam At-Tamam",
  val lastClockInDate: String = "",
  val lastClockOutDate: String = "",
) {
  val effectiveClockOutReminderTime: String
    get() = when (clockOutTrigger) {
      ClockOutReminderTrigger.WORK_END -> workEndTime
      ClockOutReminderTrigger.CLOCK_OUT_OPEN -> clockOutOpenTime
    }
}

object AttendanceReminderScheduler {
  const val CHANNEL_ID = "attamam_attendance_reminders"
  const val EXTRA_OPEN_ROUTE = "extra_open_route"
  const val EXTRA_REMINDER_TYPE = "extra_reminder_type"

  private const val PREFS_NAME = "attamam_reminder_cache"
  private const val KEY_ENABLED = "enabled"
  private const val KEY_IN_ENABLED = "in_enabled"
  private const val KEY_OUT_ENABLED = "out_enabled"
  private const val KEY_OUT_TRIGGER = "out_trigger"
  private const val KEY_DAY_MODE = "day_mode"
  private const val KEY_SKIP_RECORDED = "skip_recorded"
  private const val KEY_IN_OPEN = "in_open"
  private const val KEY_IN_CLOSE = "in_close"
  private const val KEY_WORK_START = "work_start"
  private const val KEY_LATE_CUTOFF = "late_cutoff"
  private const val KEY_WORK_END = "work_end"
  private const val KEY_OUT_OPEN = "out_open"
  private const val KEY_OUT_CLOSE = "out_close"
  private const val KEY_SCHOOL_NAME = "school_name"
  private const val KEY_LAST_IN_DATE = "last_in_date"
  private const val KEY_LAST_OUT_DATE = "last_out_date"

  private val wibTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")
  private val localeId: Locale = Locale.forLanguageTag("id-ID")

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) != null) return
      val channel = NotificationChannel(
        CHANNEL_ID,
        "Pengingat Absensi",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Notifikasi harian saat jam absen masuk dibuka dan saat jam pulang."
        enableVibration(true)
        enableLights(true)
        lightColor = Color.rgb(13, 92, 67)
        setShowBadge(true)
      }
      manager.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    val osEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    if (!osEnabled) return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
      ?: return false
    return alarmManager.canScheduleExactAlarms()
  }

  fun createAppNotificationSettingsIntent(context: Context): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    } else {
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }
  }

  fun createExactAlarmSettingsIntent(context: Context): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    } else {
      createAppNotificationSettingsIntent(context)
    }
  }

  fun syncFromAppState(
    context: Context,
    config: AttendanceReminderConfig,
    schedule: WorkSchedule,
    schoolName: String,
    hasClockedInToday: Boolean,
    hasClockedOutToday: Boolean,
  ) {
    val today = DateTimeHelper.todayIsoDate()
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
      .putBoolean(KEY_ENABLED, config.remindersEnabled)
      .putBoolean(KEY_IN_ENABLED, config.clockInReminderEnabled)
      .putBoolean(KEY_OUT_ENABLED, config.clockOutReminderEnabled)
      .putString(KEY_OUT_TRIGGER, config.clockOutTrigger.name)
      .putString(KEY_DAY_MODE, config.dayMode.name)
      .putBoolean(KEY_SKIP_RECORDED, config.skipIfAlreadyRecorded)
      .putString(KEY_IN_OPEN, schedule.clockInOpenTime)
      .putString(KEY_IN_CLOSE, schedule.clockInCloseTime)
      .putString(KEY_WORK_START, schedule.workStartTime)
      .putString(KEY_LATE_CUTOFF, schedule.lateCutoffFormatted)
      .putString(KEY_WORK_END, schedule.workEndTime)
      .putString(KEY_OUT_OPEN, schedule.clockOutOpenTime)
      .putString(KEY_OUT_CLOSE, schedule.clockOutCloseTime)
      .putString(KEY_SCHOOL_NAME, schoolName.ifBlank { "SD Islam At-Tamam" })
      .putString(KEY_LAST_IN_DATE, if (hasClockedInToday) today else "")
      .putString(KEY_LAST_OUT_DATE, if (hasClockedOutToday) today else "")
      .apply()

    ensureChannel(context)
    rescheduleAllFromCache(context)
  }

  fun clearAttendanceFlagsOnSignOut(context: Context) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
      .putString(KEY_LAST_IN_DATE, "")
      .putString(KEY_LAST_OUT_DATE, "")
      .apply()
  }

  fun readCache(context: Context): CachedReminderState {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val def = WorkSchedule.DEFAULT
    return CachedReminderState(
      remindersEnabled = prefs.getBoolean(KEY_ENABLED, true),
      clockInEnabled = prefs.getBoolean(KEY_IN_ENABLED, true),
      clockOutEnabled = prefs.getBoolean(KEY_OUT_ENABLED, true),
      clockOutTrigger = prefs.getString(KEY_OUT_TRIGGER, null)
        ?.let { runCatching { ClockOutReminderTrigger.valueOf(it) }.getOrNull() }
        ?: ClockOutReminderTrigger.WORK_END,
      dayMode = prefs.getString(KEY_DAY_MODE, null)
        ?.let { runCatching { ReminderDayMode.valueOf(it) }.getOrNull() }
        ?: ReminderDayMode.EVERY_DAY,
      skipIfAlreadyRecorded = prefs.getBoolean(KEY_SKIP_RECORDED, true),
      clockInOpenTime = prefs.getString(KEY_IN_OPEN, def.clockInOpenTime) ?: def.clockInOpenTime,
      clockInCloseTime = prefs.getString(KEY_IN_CLOSE, def.clockInCloseTime) ?: def.clockInCloseTime,
      workStartTime = prefs.getString(KEY_WORK_START, def.workStartTime) ?: def.workStartTime,
      lateCutoffTime = prefs.getString(KEY_LATE_CUTOFF, def.lateCutoffFormatted) ?: def.lateCutoffFormatted,
      workEndTime = prefs.getString(KEY_WORK_END, def.workEndTime) ?: def.workEndTime,
      clockOutOpenTime = prefs.getString(KEY_OUT_OPEN, def.clockOutOpenTime) ?: def.clockOutOpenTime,
      clockOutCloseTime = prefs.getString(KEY_OUT_CLOSE, def.clockOutCloseTime) ?: def.clockOutCloseTime,
      schoolName = prefs.getString(KEY_SCHOOL_NAME, "SD Islam At-Tamam") ?: "SD Islam At-Tamam",
      lastClockInDate = prefs.getString(KEY_LAST_IN_DATE, "") ?: "",
      lastClockOutDate = prefs.getString(KEY_LAST_OUT_DATE, "") ?: "",
    )
  }

  fun rescheduleAllFromCache(context: Context) {
    ensureChannel(context)
    val state = readCache(context)
    if (!state.remindersEnabled) {
      cancelAlarm(context, ReminderType.CLOCK_IN)
      cancelAlarm(context, ReminderType.CLOCK_OUT)
      return
    }

    if (state.clockInEnabled) {
      scheduleNext(context, ReminderType.CLOCK_IN, state)
    } else {
      cancelAlarm(context, ReminderType.CLOCK_IN)
    }

    if (state.clockOutEnabled) {
      scheduleNext(context, ReminderType.CLOCK_OUT, state)
    } else {
      cancelAlarm(context, ReminderType.CLOCK_OUT)
    }
  }

  fun scheduleNext(
    context: Context,
    type: ReminderType,
    state: CachedReminderState = readCache(context),
  ) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val targetTimeStr = when (type) {
      ReminderType.CLOCK_IN -> state.clockInOpenTime
      ReminderType.CLOCK_OUT -> state.effectiveClockOutReminderTime
    }
    val triggerAtMillis = computeNextTriggerMillis(
      hhMm = targetTimeStr,
      dayMode = state.dayMode,
      nowMillis = System.currentTimeMillis(),
    )
    val pendingIntent = buildAlarmPendingIntent(context, type)

    try {
      if (canScheduleExactAlarms(context)) {
        alarmManager.setExactAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          triggerAtMillis,
          pendingIntent,
        )
      } else {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          triggerAtMillis,
          pendingIntent,
        )
      }
    } catch (_: SecurityException) {
      alarmManager.setAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerAtMillis,
        pendingIntent,
      )
    }
  }

  fun cancelAlarm(context: Context, type: ReminderType) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    alarmManager.cancel(buildAlarmPendingIntent(context, type))
  }

  fun computeNextTriggerMillis(
    hhMm: String,
    dayMode: ReminderDayMode,
    nowMillis: Long = System.currentTimeMillis(),
  ): Long {
    val minutesOfDay = DateTimeHelper.parseHhMmToMinutes(hhMm) ?: (6 * 60)
    val hour = minutesOfDay / 60
    val minute = minutesOfDay % 60

    val candidate = Calendar.getInstance(wibTimeZone).apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

    // Beri jeda minimal 5 detik agar alarm yang baru saja berbunyi tidak terpicu ulang di detik yang sama
    if (candidate.timeInMillis <= nowMillis + 5_000L) {
      candidate.add(Calendar.DAY_OF_YEAR, 1)
    }

    var safety = 0
    while (!isDayAllowed(candidate.get(Calendar.DAY_OF_WEEK), dayMode) && safety < 8) {
      candidate.add(Calendar.DAY_OF_YEAR, 1)
      safety++
    }
    return candidate.timeInMillis
  }

  fun isDayAllowed(calendarDayOfWeek: Int, dayMode: ReminderDayMode): Boolean = when (dayMode) {
    ReminderDayMode.EVERY_DAY -> true
    ReminderDayMode.MON_TO_SAT -> calendarDayOfWeek != Calendar.SUNDAY
    ReminderDayMode.MON_TO_FRI ->
      calendarDayOfWeek != Calendar.SATURDAY && calendarDayOfWeek != Calendar.SUNDAY
  }

  fun formatNextTriggerLabel(
    hhMm: String,
    dayMode: ReminderDayMode,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    val nextMillis = computeNextTriggerMillis(hhMm, dayMode, nowMillis)
    val todayCal = Calendar.getInstance(wibTimeZone).apply { timeInMillis = nowMillis }
    val nextCal = Calendar.getInstance(wibTimeZone).apply { timeInMillis = nextMillis }
    val timeFmt = SimpleDateFormat("HH:mm", localeId).apply { timeZone = wibTimeZone }
    val timeLabel = "${timeFmt.format(nextCal.time)} WIB"

    val todayYear = todayCal.get(Calendar.YEAR)
    val todayDay = todayCal.get(Calendar.DAY_OF_YEAR)
    val nextYear = nextCal.get(Calendar.YEAR)
    val nextDay = nextCal.get(Calendar.DAY_OF_YEAR)

    return when {
      nextYear == todayYear && nextDay == todayDay -> "Hari ini, $timeLabel"
      nextMillis - nowMillis < 48L * 60L * 60L * 1000L &&
        ((nextYear == todayYear && nextDay == todayDay + 1) ||
          (nextYear == todayYear + 1 && nextDay == 1)) -> "Besok, $timeLabel"
      else -> {
        val dayFmt = SimpleDateFormat("EEEE", localeId).apply { timeZone = wibTimeZone }
        "${dayFmt.format(nextCal.time)}, $timeLabel"
      }
    }
  }

  @SuppressLint("MissingPermission")
  fun showNotificationIfAllowed(
    context: Context,
    type: ReminderType,
    isTest: Boolean = false,
  ): Boolean {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return false

    val state = readCache(context)
    if (!isTest) {
      if (!state.remindersEnabled) return false
      val todayCal = Calendar.getInstance(wibTimeZone)
      if (!isDayAllowed(todayCal.get(Calendar.DAY_OF_WEEK), state.dayMode)) return false

      val todayIso = DateTimeHelper.todayIsoDate()
      if (type == ReminderType.CLOCK_IN) {
        if (!state.clockInEnabled) return false
        if (state.skipIfAlreadyRecorded && state.lastClockInDate == todayIso) return false
      } else {
        if (!state.clockOutEnabled) return false
        if (state.skipIfAlreadyRecorded && state.lastClockOutDate == todayIso) return false
      }
    }

    val (title, body) = when (type) {
      ReminderType.CLOCK_IN -> {
        val t = if (isTest) "Tes Pengingat: Waktunya Absen Masuk" else "Waktunya Absen Masuk"
        val b = "Absen masuk ${state.schoolName} telah dibuka (${state.clockInOpenTime}–${state.clockInCloseTime} WIB). Jangan lupa absen sebelum ${state.lateCutoffTime} WIB agar tepat waktu."
        t to b
      }
      ReminderType.CLOCK_OUT -> {
        val t = if (isTest) "Tes Pengingat: Waktunya Absen Pulang" else "Waktunya Absen Pulang"
        val labelJam = if (state.clockOutTrigger == ClockOutReminderTrigger.WORK_END) {
          "Sudah memasuki jam pulang (${state.workEndTime} WIB)"
        } else {
          "Absen pulang telah dibuka (${state.clockOutOpenTime} WIB)"
        }
        val b = "$labelJam. Silakan isi absen pulang ${state.schoolName} sebelum ${state.clockOutCloseTime} WIB."
        t to b
      }
    }

    val openAppIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_OPEN_ROUTE, "home")
      putExtra(EXTRA_REMINDER_TYPE, type.name)
    }
    val contentPendingIntent = PendingIntent.getActivity(
      context,
      type.notificationId,
      openAppIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_attendance)
      .setColor(Color.rgb(13, 92, 67))
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setDefaults(NotificationCompat.DEFAULT_ALL)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)
      .build()

    return runCatching {
      NotificationManagerCompat.from(context).notify(
        if (isTest) type.notificationId + 100 else type.notificationId,
        notification,
      )
      true
    }.getOrDefault(false)
  }

  private fun buildAlarmPendingIntent(context: Context, type: ReminderType): PendingIntent {
    val intent = Intent(context, AttendanceReminderReceiver::class.java).apply {
      action = type.action
    }
    return PendingIntent.getBroadcast(
      context,
      type.requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
