package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.AttendanceReminderConfig
import com.example.data.local.ClockOutReminderTrigger
import com.example.data.local.ReminderDayMode
import com.example.data.model.WorkSchedule
import com.example.notifications.AttendanceReminderScheduler
import com.example.notifications.ReminderType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ReminderViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = AppPreferencesRepository(application.applicationContext)

  val config: StateFlow<AttendanceReminderConfig> = repository.reminderConfigFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = AttendanceReminderConfig(),
  )

  fun setRemindersEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.updateRemindersEnabled(enabled) }
  }

  fun setClockInReminderEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.updateClockInReminderEnabled(enabled) }
  }

  fun setClockOutReminderEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.updateClockOutReminderEnabled(enabled) }
  }

  fun setClockOutTrigger(trigger: ClockOutReminderTrigger) {
    viewModelScope.launch { repository.updateClockOutTrigger(trigger) }
  }

  fun setDayMode(mode: ReminderDayMode) {
    viewModelScope.launch { repository.updateReminderDayMode(mode) }
  }

  fun setSkipIfAlreadyRecorded(skip: Boolean) {
    viewModelScope.launch { repository.updateSkipIfAlreadyRecorded(skip) }
  }

  fun dismissHomeBanner() {
    viewModelScope.launch { repository.updateReminderBannerDismissed(true) }
  }

  fun syncSchedule(
    schedule: WorkSchedule,
    schoolName: String,
    hasClockedInToday: Boolean,
    hasClockedOutToday: Boolean,
  ) {
    AttendanceReminderScheduler.syncFromAppState(
      context = getApplication(),
      config = config.value,
      schedule = schedule,
      schoolName = schoolName,
      hasClockedInToday = hasClockedInToday,
      hasClockedOutToday = hasClockedOutToday,
    )
  }

  fun clearAttendanceFlags() {
    AttendanceReminderScheduler.clearAttendanceFlagsOnSignOut(getApplication())
  }

  fun sendTestNotification(type: ReminderType): Boolean {
    return AttendanceReminderScheduler.showNotificationIfAllowed(
      context = getApplication(),
      type = type,
      isTest = true,
    )
  }
}
