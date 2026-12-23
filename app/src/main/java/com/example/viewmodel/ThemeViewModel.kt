package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppAppearanceConfig
import com.example.data.local.AppColorPreset
import com.example.data.local.AppFontPreset
import com.example.data.local.AppFontScale
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.AppThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemeViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = AppPreferencesRepository(application.applicationContext)

  val appearance: StateFlow<AppAppearanceConfig> = repository.appearanceFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = AppAppearanceConfig(),
  )

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { repository.updateThemeMode(mode) }
  }

  fun setColorPreset(preset: AppColorPreset) {
    viewModelScope.launch { repository.updateColorPreset(preset) }
  }

  fun setFontPreset(preset: AppFontPreset) {
    viewModelScope.launch { repository.updateFontPreset(preset) }
  }

  fun setFontScale(scale: AppFontScale) {
    viewModelScope.launch { repository.updateFontScale(scale) }
  }

  fun saveAppIdentity(displayName: String, schoolName: String, subtitle: String) {
    viewModelScope.launch { repository.updateAppIdentity(displayName, schoolName, subtitle) }
  }

  fun resetToDefaults() {
    viewModelScope.launch { repository.resetAll() }
  }
}
