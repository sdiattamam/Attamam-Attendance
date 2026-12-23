package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "attamam_appearance_prefs"
)

enum class AppThemeMode(val label: String) {
  SYSTEM("Ikuti Sistem"),
  LIGHT("Light"),
  DARK("Dark"),
}

enum class AppColorPreset(val label: String, val swatchHex: Long, val accentHex: Long) {
  EMERALD("Zamrud", 0xFF0D5C43, 0xFFC2871A),
  OCEAN("Samudra", 0xFF155A8A, 0xFF00838F),
  TEAL("Teal", 0xFF0F6B6B, 0xFFD48806),
  INDIGO("Indigo", 0xFF3949AB, 0xFF00897B),
  VIOLET("Violet", 0xFF6A3EA1, 0xFFD81B60),
  TERRACOTTA("Terakota", 0xFF9E3A2A, 0xFFC88A1E),
  SLATE("Slate", 0xFF37474F, 0xFF0277BD),
}

enum class AppFontPreset(val label: String, val description: String) {
  OUTFIT_JAKARTA("Outfit & Jakarta", "Modern & rapi (Default)"),
  POPPINS("Poppins", "Bulat, ramah & tegas"),
  PLUS_JAKARTA("Plus Jakarta", "Minimalis profesional"),
  LORA_SERIF("Lora Serif", "Klasik & elegan"),
  JETBRAINS_MONO("JetBrains Mono", "Teknis & presisi"),
}

enum class AppFontScale(val label: String, val multiplier: Float) {
  COMPACT("Kecil", 0.90f),
  NORMAL("Normal", 1.00f),
  LARGE("Besar", 1.10f),
}

enum class ReminderDayMode(val label: String) {
  EVERY_DAY("Setiap Hari"),
  MON_TO_SAT("Senin–Sabtu"),
  MON_TO_FRI("Senin–Jumat"),
}

enum class ClockOutReminderTrigger(val label: String) {
  WORK_END("Jam Pulang Kerja"),
  CLOCK_OUT_OPEN("Saat Absen Dibuka"),
}

data class AttendanceReminderConfig(
  val remindersEnabled: Boolean = true,
  val clockInReminderEnabled: Boolean = true,
  val clockOutReminderEnabled: Boolean = true,
  val clockOutTrigger: ClockOutReminderTrigger = ClockOutReminderTrigger.WORK_END,
  val dayMode: ReminderDayMode = ReminderDayMode.EVERY_DAY,
  val skipIfAlreadyRecorded: Boolean = true,
  val bannerDismissed: Boolean = false,
)

data class AppAppearanceConfig(
  val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  val colorPreset: AppColorPreset = AppColorPreset.EMERALD,
  val fontPreset: AppFontPreset = AppFontPreset.OUTFIT_JAKARTA,
  val fontScale: AppFontScale = AppFontScale.NORMAL,
  val appDisplayName: String = DEFAULT_APP_NAME,
  val schoolName: String = DEFAULT_SCHOOL_NAME,
  val appSubtitle: String = DEFAULT_APP_SUBTITLE,
) {
  companion object {
    const val DEFAULT_APP_NAME = "Attamam Attendance"
    const val DEFAULT_SCHOOL_NAME = "SD Islam At-Tamam"
    const val DEFAULT_APP_SUBTITLE = "Absensi Digital Guru & Tenaga Kependidikan"
  }
}

class AppPreferencesRepository(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val COLOR_PRESET = stringPreferencesKey("color_preset")
    val FONT_PRESET = stringPreferencesKey("font_preset")
    val FONT_SCALE = stringPreferencesKey("font_scale")
    val APP_DISPLAY_NAME = stringPreferencesKey("app_display_name")
    val SCHOOL_NAME = stringPreferencesKey("school_name")
    val APP_SUBTITLE = stringPreferencesKey("app_subtitle")

    val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
    val REMINDER_CLOCK_IN_ENABLED = booleanPreferencesKey("reminder_clock_in_enabled")
    val REMINDER_CLOCK_OUT_ENABLED = booleanPreferencesKey("reminder_clock_out_enabled")
    val REMINDER_CLOCK_OUT_TRIGGER = stringPreferencesKey("reminder_clock_out_trigger")
    val REMINDER_DAY_MODE = stringPreferencesKey("reminder_day_mode")
    val REMINDER_SKIP_RECORDED = booleanPreferencesKey("reminder_skip_recorded")
    val REMINDER_BANNER_DISMISSED = booleanPreferencesKey("reminder_banner_dismissed")
  }

  val appearanceFlow: Flow<AppAppearanceConfig> = context.appearanceDataStore.data
    .catch { e ->
      if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
      else throw e
    }
    .map { prefs ->
      AppAppearanceConfig(
        themeMode = prefs[Keys.THEME_MODE]
          ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
          ?: AppThemeMode.SYSTEM,
        colorPreset = prefs[Keys.COLOR_PRESET]
          ?.let { runCatching { AppColorPreset.valueOf(it) }.getOrNull() }
          ?: AppColorPreset.EMERALD,
        fontPreset = prefs[Keys.FONT_PRESET]
          ?.let { runCatching { AppFontPreset.valueOf(it) }.getOrNull() }
          ?: AppFontPreset.OUTFIT_JAKARTA,
        fontScale = prefs[Keys.FONT_SCALE]
          ?.let { runCatching { AppFontScale.valueOf(it) }.getOrNull() }
          ?: AppFontScale.NORMAL,
        appDisplayName = prefs[Keys.APP_DISPLAY_NAME]?.takeIf { it.isNotBlank() }
          ?: AppAppearanceConfig.DEFAULT_APP_NAME,
        schoolName = prefs[Keys.SCHOOL_NAME]?.takeIf { it.isNotBlank() }
          ?: AppAppearanceConfig.DEFAULT_SCHOOL_NAME,
        appSubtitle = prefs[Keys.APP_SUBTITLE]?.takeIf { it.isNotBlank() }
          ?: AppAppearanceConfig.DEFAULT_APP_SUBTITLE,
      )
    }

  val reminderConfigFlow: Flow<AttendanceReminderConfig> = context.appearanceDataStore.data
    .catch { e ->
      if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
      else throw e
    }
    .map { prefs ->
      AttendanceReminderConfig(
        remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
        clockInReminderEnabled = prefs[Keys.REMINDER_CLOCK_IN_ENABLED] ?: true,
        clockOutReminderEnabled = prefs[Keys.REMINDER_CLOCK_OUT_ENABLED] ?: true,
        clockOutTrigger = prefs[Keys.REMINDER_CLOCK_OUT_TRIGGER]
          ?.let { runCatching { ClockOutReminderTrigger.valueOf(it) }.getOrNull() }
          ?: ClockOutReminderTrigger.WORK_END,
        dayMode = prefs[Keys.REMINDER_DAY_MODE]
          ?.let { runCatching { ReminderDayMode.valueOf(it) }.getOrNull() }
          ?: ReminderDayMode.EVERY_DAY,
        skipIfAlreadyRecorded = prefs[Keys.REMINDER_SKIP_RECORDED] ?: true,
        bannerDismissed = prefs[Keys.REMINDER_BANNER_DISMISSED] ?: false,
      )
    }

  suspend fun updateThemeMode(mode: AppThemeMode) {
    context.appearanceDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun updateColorPreset(preset: AppColorPreset) {
    context.appearanceDataStore.edit { it[Keys.COLOR_PRESET] = preset.name }
  }

  suspend fun updateFontPreset(preset: AppFontPreset) {
    context.appearanceDataStore.edit { it[Keys.FONT_PRESET] = preset.name }
  }

  suspend fun updateFontScale(scale: AppFontScale) {
    context.appearanceDataStore.edit { it[Keys.FONT_SCALE] = scale.name }
  }

  suspend fun updateAppIdentity(
    displayName: String,
    schoolName: String,
    subtitle: String,
  ) {
    context.appearanceDataStore.edit { prefs ->
      prefs[Keys.APP_DISPLAY_NAME] = displayName.trim().ifBlank { AppAppearanceConfig.DEFAULT_APP_NAME }
      prefs[Keys.SCHOOL_NAME] = schoolName.trim().ifBlank { AppAppearanceConfig.DEFAULT_SCHOOL_NAME }
      prefs[Keys.APP_SUBTITLE] = subtitle.trim().ifBlank { AppAppearanceConfig.DEFAULT_APP_SUBTITLE }
    }
  }

  suspend fun updateRemindersEnabled(enabled: Boolean) {
    context.appearanceDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
  }

  suspend fun updateClockInReminderEnabled(enabled: Boolean) {
    context.appearanceDataStore.edit { it[Keys.REMINDER_CLOCK_IN_ENABLED] = enabled }
  }

  suspend fun updateClockOutReminderEnabled(enabled: Boolean) {
    context.appearanceDataStore.edit { it[Keys.REMINDER_CLOCK_OUT_ENABLED] = enabled }
  }

  suspend fun updateClockOutTrigger(trigger: ClockOutReminderTrigger) {
    context.appearanceDataStore.edit { it[Keys.REMINDER_CLOCK_OUT_TRIGGER] = trigger.name }
  }

  suspend fun updateReminderDayMode(mode: ReminderDayMode) {
    context.appearanceDataStore.edit { it[Keys.REMINDER_DAY_MODE] = mode.name }
  }

  suspend fun updateSkipIfAlreadyRecorded(skip: Boolean) {
    context.appearanceDataStore.edit { it[Keys.REMINDER_SKIP_RECORDED] = skip }
  }

  suspend fun updateReminderBannerDismissed(dismissed: Boolean) {
    context.appearanceDataStore.edit { it[Keys.REMINDER_BANNER_DISMISSED] = dismissed }
  }

  suspend fun resetAll() {
    context.appearanceDataStore.edit { it.clear() }
  }
}
