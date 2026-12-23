package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Profile
import com.example.data.repository.ProfileRepository
import com.example.util.UiState
import com.example.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
  val profileState: UiState<Profile> = UiState.Idle,
  val signedAvatarUrl: String? = null,
  val updateState: UiState<String> = UiState.Idle,
  val enrollmentState: UiState<String> = UiState.Idle,
)

class ProfileViewModel(
  private val profileRepository: ProfileRepository = ProfileRepository(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(ProfileUiState())
  val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

  fun loadProfile(userId: String) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(profileState = UiState.Loading)
      try {
        val profile = profileRepository.getProfile(userId)
          ?: throw IllegalStateException("Profil pengguna tidak ditemukan.")
        val avatarUrl = profileRepository.getSignedAvatarUrl(profile.avatarUrl)
        _uiState.value = _uiState.value.copy(
          profileState = UiState.Success(profile),
          signedAvatarUrl = avatarUrl,
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          profileState = UiState.Error(e.toUserMessage("Gagal memuat profil."), e)
        )
      }
    }
  }

  fun updateProfile(
    userId: String,
    fullName: String,
    nip: String?,
    department: String,
  ) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(updateState = UiState.Loading)
      try {
        val updated = profileRepository.updateProfile(
          userId = userId,
          fullName = fullName,
          nip = nip,
          department = department,
        )
        _uiState.value = _uiState.value.copy(
          profileState = UiState.Success(updated),
          updateState = UiState.Success("Profil berhasil diperbarui."),
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          updateState = UiState.Error(e.toUserMessage("Gagal memperbarui profil."), e)
        )
      }
    }
  }

  fun enrollFace(
    userId: String,
    embedding: FloatArray,
    avatarJpegBytes: ByteArray?,
  ) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(enrollmentState = UiState.Loading)
      try {
        val updated = profileRepository.enrollFace(
          userId = userId,
          embedding = embedding,
          avatarJpegBytes = avatarJpegBytes,
        )
        val newAvatarUrl = profileRepository.getSignedAvatarUrl(updated.avatarUrl)
        _uiState.value = _uiState.value.copy(
          profileState = UiState.Success(updated),
          signedAvatarUrl = newAvatarUrl,
          enrollmentState = UiState.Success("Data wajah berhasil disimpan."),
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          enrollmentState = UiState.Error(e.toUserMessage("Gagal menyimpan data wajah."), e)
        )
      }
    }
  }

  fun clearUpdateState() {
    _uiState.value = _uiState.value.copy(updateState = UiState.Idle)
  }

  fun clearEnrollmentState() {
    _uiState.value = _uiState.value.copy(enrollmentState = UiState.Idle)
  }
}
