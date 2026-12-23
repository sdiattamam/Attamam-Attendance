package com.example.data.remote

import com.example.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ServerConnectionResult(
  val isConnected: Boolean,
  val isSchemaReady: Boolean,
  val latencyMs: Long,
  val message: String,
)

object SupabaseProvider {
  const val BUCKET_FACE_AVATARS = "face-avatars"
  const val BUCKET_ATTENDANCE_PHOTOS = "attendance-photos"

  const val TABLE_PROFILES = "profiles"
  const val TABLE_OFFICE_LOCATIONS = "office_locations"
  const val TABLE_ATTENDANCES = "attendances"
  const val TABLE_LEAVE_REQUESTS = "leave_requests"
  const val TABLE_WORK_SCHEDULES = "work_schedules"

  private val rawUrl: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
  private val rawAnonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()

  val isConfigured: Boolean
    get() =
      rawUrl.startsWith("https://") &&
        !rawUrl.contains("YOUR_PROJECT_ID", ignoreCase = true) &&
        rawAnonKey.isNotBlank() &&
        !rawAnonKey.contains("YOUR_SUPABASE_ANON_KEY", ignoreCase = true)

  val client: SupabaseClient by lazy {
    check(isConfigured) {
      "Konfigurasi Supabase belum diatur. Masukkan SUPABASE_URL dan SUPABASE_ANON_KEY melalui panel Secrets."
    }
    createSupabaseClient(
      supabaseUrl = rawUrl,
      supabaseKey = rawAnonKey,
    ) {
      httpEngine = OkHttp.create()
      install(Auth)
      install(Postgrest)
      install(Storage)
    }
  }

  fun requireClient(): SupabaseClient {
    if (!isConfigured) {
      throw IllegalStateException(
        "Konfigurasi Supabase belum diisi. Atur SUPABASE_URL dan SUPABASE_ANON_KEY pada panel Secrets di AI Studio."
      )
    }
    return client
  }

  suspend fun testConnection(): ServerConnectionResult = withContext(Dispatchers.IO) {
    if (!isConfigured) {
      return@withContext ServerConnectionResult(
        isConnected = false,
        isSchemaReady = false,
        latencyMs = 0L,
        message = "Kredensial belum diatur. Isi SUPABASE_URL dan SUPABASE_ANON_KEY di panel Secrets AI Studio.",
      )
    }

    val httpClient = HttpClient(OkHttp) {
      engine {
        config {
          connectTimeout(8, TimeUnit.SECONDS)
          readTimeout(8, TimeUnit.SECONDS)
        }
      }
    }

    try {
      val startMs = System.currentTimeMillis()
      val healthResponse = httpClient.get("$rawUrl/auth/v1/health") {
        header("apikey", rawAnonKey)
      }
      val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
      val healthCode = healthResponse.status.value

      if (healthCode == 401 || healthCode == 403) {
        return@withContext ServerConnectionResult(
          isConnected = false,
          isSchemaReady = false,
          latencyMs = latency,
          message = "Server terjangkau, tetapi SUPABASE_ANON_KEY tidak valid (HTTP $healthCode).",
        )
      }
      if (healthCode !in 200..299) {
        return@withContext ServerConnectionResult(
          isConnected = false,
          isSchemaReady = false,
          latencyMs = latency,
          message = "Server merespons dengan status tidak terduga (HTTP $healthCode).",
        )
      }

      val schemaResponse = httpClient.get("$rawUrl/rest/v1/$TABLE_PROFILES?select=id&limit=1") {
        header("apikey", rawAnonKey)
        header(HttpHeaders.Authorization, "Bearer $rawAnonKey")
      }
      val schemaCode = schemaResponse.status.value
      val schemaBody = schemaResponse.bodyAsText()
      val tableMissing =
        schemaCode == 404 ||
          schemaBody.contains("PGRST205", ignoreCase = true) ||
          schemaBody.contains("Could not find the table", ignoreCase = true) ||
          schemaBody.contains("does not exist", ignoreCase = true)

      if (tableMissing) {
        return@withContext ServerConnectionResult(
          isConnected = true,
          isSchemaReady = false,
          latencyMs = latency,
          message = "Terhubung ke Supabase (${latency} ms), tetapi tabel belum dibuat. Jalankan supabase/schema.sql di SQL Editor.",
        )
      }

      if (schemaCode in 200..299 || schemaCode == 401 || schemaCode == 403) {
        return@withContext ServerConnectionResult(
          isConnected = true,
          isSchemaReady = true,
          latencyMs = latency,
          message = "Koneksi berhasil! Server Supabase & tabel profil siap digunakan (${latency} ms).",
        )
      }

      ServerConnectionResult(
        isConnected = true,
        isSchemaReady = false,
        latencyMs = latency,
        message = "Server terhubung (${latency} ms), tetapi pemeriksaan tabel mengembalikan HTTP $schemaCode.",
      )
    } finally {
      httpClient.close()
    }
  }
}
