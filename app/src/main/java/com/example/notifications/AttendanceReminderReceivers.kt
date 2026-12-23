package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AttendanceReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val type = ReminderType.fromAction(intent.action) ?: return
    // Tampilkan notifikasi sesuai pengaturan pengguna
    AttendanceReminderScheduler.showNotificationIfAllowed(context, type, isTest = false)
    // Jadwalkan ulang otomatis untuk hari kerja berikutnya
    val state = AttendanceReminderScheduler.readCache(context)
    val shouldReschedule = state.remindersEnabled && when (type) {
      ReminderType.CLOCK_IN -> state.clockInEnabled
      ReminderType.CLOCK_OUT -> state.clockOutEnabled
    }
    if (shouldReschedule) {
      AttendanceReminderScheduler.scheduleNext(context, type, state)
    }
  }
}

class AttendanceBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val validActions = setOf(
      Intent.ACTION_BOOT_COMPLETED,
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_MY_PACKAGE_REPLACED,
      "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
    )
    if (intent.action in validActions) {
      AttendanceReminderScheduler.rescheduleAllFromCache(context)
    }
  }
}
