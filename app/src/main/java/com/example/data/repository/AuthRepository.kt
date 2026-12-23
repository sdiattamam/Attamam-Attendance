package com.example.data.repository

import com.example.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepository {

  val isConfigured: Boolean
    get() = SupabaseProvider.isConfigured

  fun observeSessionStatus(): Flow<SessionStatus> {
    if (!SupabaseProvider.isConfigured) {
      return flowOf(SessionStatus.NotAuthenticated(isSignOut = false))
    }
    return SupabaseProvider.client.auth.sessionStatus
  }

  fun currentUserId(): String? {
    if (!SupabaseProvider.isConfigured) return null
    return SupabaseProvider.client.auth.currentUserOrNull()?.id
  }

  fun currentUserEmail(): String? {
    if (!SupabaseProvider.isConfigured) return null
    return SupabaseProvider.client.auth.currentUserOrNull()?.email
  }

  fun hasActiveSession(): Boolean {
    if (!SupabaseProvider.isConfigured) return false
    return SupabaseProvider.client.auth.currentSessionOrNull() != null
  }

  suspend fun signIn(emailInput: String, passwordInput: String) {
    val cleanEmail = emailInput.trim()
    require(cleanEmail.isNotBlank() && cleanEmail.contains("@")) {
      "Masukkan alamat email yang valid."
    }
    require(passwordInput.length >= 6) {
      "Kata sandi minimal 6 karakter."
    }

    val client = SupabaseProvider.requireClient()
    client.auth.signInWith(Email) {
      email = cleanEmail
      password = passwordInput
    }
  }

  suspend fun signUp(
    emailInput: String,
    passwordInput: String,
    fullName: String,
    nip: String,
    department: String,
  ) {
    val cleanEmail = emailInput.trim()
    val cleanName = fullName.trim()
    val cleanNip = nip.trim()
    val cleanDept = department.trim().ifBlank { "Guru" }

    require(cleanName.length >= 3) { "Nama lengkap minimal 3 karakter." }
    require(cleanEmail.isNotBlank() && cleanEmail.contains("@")) {
      "Masukkan alamat email yang valid."
    }
    require(passwordInput.length >= 6) { "Kata sandi minimal 6 karakter." }

    val client = SupabaseProvider.requireClient()
    client.auth.signUpWith(Email) {
      email = cleanEmail
      password = passwordInput
      data = buildJsonObject {
        put("full_name", cleanName)
        put("nip", cleanNip)
        put("department", cleanDept)
      }
    }
  }

  suspend fun signOut() = withContext(Dispatchers.IO) {
    if (!SupabaseProvider.isConfigured) return@withContext
    val auth = SupabaseProvider.client.auth
    val completed = try {
      withTimeoutOrNull(3_000L) {
        auth.signOut(SignOutScope.LOCAL)
        true
      } ?: false
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Exception) {
      false
    }
    if (!completed) {
      try {
        auth.sessionManager.deleteSession()
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Exception) {
        // Sesi UI tetap dibersihkan agar pengguna tidak tertahan di halaman profil
      }
    }
  }
}
