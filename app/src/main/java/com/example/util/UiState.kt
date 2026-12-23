package com.example.util

sealed interface UiState<out T> {
  data object Idle : UiState<Nothing>
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String, val cause: Throwable? = null) : UiState<Nothing>
}

val <T> UiState<T>.isLoading: Boolean
  get() = this is UiState.Loading

fun <T> UiState<T>.dataOrNull(): T? = (this as? UiState.Success)?.data

fun Throwable.toUserMessage(fallback: String = "Terjadi kesalahan. Silakan coba lagi."): String {
  val raw = localizedMessage ?: message ?: return fallback
  return when {
    raw.contains("Unable to resolve host", ignoreCase = true) ||
      raw.contains("UnknownHostException", ignoreCase = true) ||
      raw.contains("Network", ignoreCase = true) ->
      "Tidak ada koneksi internet. Periksa jaringan Anda lalu coba lagi."
    raw.contains("timeout", ignoreCase = true) ->
      "Koneksi ke server melebihi batas waktu. Silakan coba lagi."
    raw.contains("Invalid login credentials", ignoreCase = true) ->
      "Email atau kata sandi salah."
    raw.contains("Email not confirmed", ignoreCase = true) ->
      "Email belum dikonfirmasi. Silakan cek kotak masuk email Anda."
    raw.contains("User already registered", ignoreCase = true) ->
      "Email tersebut sudah terdaftar. Silakan masuk."
    raw.contains("Password should be at least", ignoreCase = true) ->
      "Kata sandi minimal 6 karakter."
    raw.contains("duplicate key", ignoreCase = true) && raw.contains("nip", ignoreCase = true) ->
      "NIP sudah digunakan oleh akun lain."
    raw.contains("duplicate key", ignoreCase = true) ->
      "Data untuk tanggal tersebut sudah tercatat."
    raw.contains("row-level security", ignoreCase = true) ->
      "Anda tidak memiliki izin untuk mengakses atau mengubah data ini."
    raw.isBlank() -> fallback
    else -> raw.lineSequence().firstOrNull()?.take(180) ?: fallback
  }
}
