package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Profile
import com.example.data.remote.ServerConnectionResult
import com.example.data.remote.SupabaseProvider
import com.example.data.repository.AuthRepository
import com.example.data.repository.ProfileRepository
import com.example.util.UiState
import com.example.util.toUserMessage
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
  val isSupabaseConfigured: Boolean = false,
  val isInitializing: Boolean = true,
  val isAuthenticated: Boolean = false,
  val userId: String? = null,
  val userEmail: String? = null,
  val profile: Profile? = null,
  val authActionState: UiState<String> = UiState.Idle,
  val connectionTestState: UiState<ServerConnectionResult> = UiState.Idle,
)

class AuthViewModel(
  private val authRepository: AuthRepository = AuthRepository(),
  private val profileRepository: ProfileRepository = ProfileRepository(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(
    AuthUiState(isSupabaseConfigured = authRepository.isConfigured)
  )
  val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

  private var isSigningOut = false
  private var signOutInProgress = false

  init {
    observeSession()
  }

  private fun observeSession() {
    if (!authRepository.isConfigured) {
      _uiState.value = _uiState.value.copy(
        isInitializing = false,
        isAuthenticated = false,
      )
      return
    }

    viewModelScope.launch {
      authRepository.observeSessionStatus().collect { status ->
        when (status) {
          is SessionStatus.Authenticated -> {
            if (isSigningOut) return@collect
            val uid = authRepository.currentUserId()
            val email = authRepository.currentUserEmail()
            _uiState.value = _uiState.value.copy(
              isInitializing = false,
              isAuthenticated = true,
              userId = uid,
              userEmail = email,
            )
            if (uid != null) {
              loadProfileInternal(uid)
            }
          }
          is SessionStatus.NotAuthenticated -> {
            isSigningOut = false
            _uiState.value = _uiState.value.copy(
              isInitializing = false,
              isAuthenticated = false,
              userId = null,
              userEmail = null,
              profile = null,
            )
          }
          is SessionStatus.Initializing -> {
            if (isSigningOut) return@collect
            _uiState.value = _uiState.value.copy(isInitializing = true)
          }
          is SessionStatus.RefreshFailure -> {
            if (isSigningOut) return@collect
            _uiState.value = _uiState.value.copy(
              isInitializing = false,
              authActionState = UiState.Error("Sesi berakhir. Silakan masuk kembali."),
            )
          }
        }
      }
    }
  }

  private suspend fun loadProfileInternal(userId: String) {
    try {
      val profile = profileRepository.getProfile(userId)
      if (isSigningOut || _uiState.value.userId != userId) return
      _uiState.value = _uiState.value.copy(profile = profile)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      if (isSigningOut || _uiState.value.userId != userId) return
      _uiState.value = _uiState.value.copy(
        authActionState = UiState.Error(e.toUserMessage("Gagal memuat profil pengguna."), e)
      )
    }
  }

  fun refreshProfile() {
    if (isSigningOut) return
    val uid = _uiState.value.userId ?: return
    viewModelScope.launch {
      loadProfileInternal(uid)
    }
  }

  fun signIn(email: String, password: String) {
    isSigningOut = false
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(authActionState = UiState.Loading)
      try {
        authRepository.signIn(email, password)
        _uiState.value = _uiState.value.copy(
          authActionState = UiState.Success("Berhasil masuk.")
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          authActionState = UiState.Error(e.toUserMessage("Gagal masuk. Periksa email dan kata sandi."), e)
        )
      }
    }
  }

  fun signUp(
    email: String,
    password: String,
    fullName: String,
    nip: String,
    department: String,
  ) {
    isSigningOut = false
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(authActionState = UiState.Loading)
      try {
        authRepository.signUp(
          emailInput = email,
          passwordInput = password,
          fullName = fullName,
          nip = nip,
          department = department,
        )
        val hasSession = authRepository.hasActiveSession()
        val message = if (hasSession) {
          "Registrasi berhasil! Lanjutkan perekaman wajah Anda."
        } else {
          "Registrasi berhasil! Silakan cek email untuk verifikasi lalu masuk."
        }
        _uiState.value = _uiState.value.copy(authActionState = UiState.Success(message))
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          authActionState = UiState.Error(e.toUserMessage("Registrasi gagal."), e)
        )
      }
    }
  }

  fun signOut() {
    isSigningOut = true
    _uiState.value = _uiState.value.copy(
      isInitializing = false,
      isAuthenticated = false,
      userId = null,
      userEmail = null,
      profile = null,
      authActionState = UiState.Idle,
    )
    if (signOutInProgress) return
    signOutInProgress = true
    viewModelScope.launch {
      try {
        authRepository.signOut()
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Exception) {
        // Sesi UI sudah langsung dibersihkan; abaikan error jaringan saat logout
      } finally {
        signOutInProgress = false
      }
    }
  }

  fun clearAuthActionState() {
    _uiState.value = _uiState.value.copy(authActionState = UiState.Idle)
  }

  fun testServerConnection() {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(connectionTestState = UiState.Loading)
      try {
        val result = SupabaseProvider.testConnection()
        _uiState.value = _uiState.value.copy(connectionTestState = UiState.Success(result))
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          connectionTestState = UiState.Error(
            e.toUserMessage("Gagal menghubungi server Supabase. Periksa koneksi internet dan SUPABASE_URL."),
            e,
          )
        )
      }
    }
  }

  fun clearConnectionTestState() {
    _uiState.value = _uiState.value.copy(connectionTestState = UiState.Idle)
  }
}
