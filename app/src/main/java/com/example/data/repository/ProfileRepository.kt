package com.example.data.repository

import com.example.data.model.FaceEnrollmentUpdateRequest
import com.example.data.model.Profile
import com.example.data.model.ProfileUpdateRequest
import com.example.data.remote.SupabaseProvider
import com.example.util.FaceEmbeddingHelper
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlin.time.Duration.Companion.minutes

class ProfileRepository {

  suspend fun getProfile(userId: String): Profile? {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_PROFILES)
      .select {
        filter {
          eq("id", userId)
        }
      }
      .decodeSingleOrNull<Profile>()
  }

  suspend fun updateProfile(
    userId: String,
    fullName: String,
    nip: String?,
    department: String,
  ): Profile {
    val cleanName = fullName.trim()
    require(cleanName.length >= 3) { "Nama lengkap minimal 3 karakter." }
    val cleanDept = department.trim().ifBlank { "Guru" }
    val cleanNip = nip?.trim()?.ifBlank { null }

    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_PROFILES)
      .update(
        ProfileUpdateRequest(
          nip = cleanNip,
          fullName = cleanName,
          department = cleanDept,
        )
      ) {
        select()
        filter {
          eq("id", userId)
        }
      }
      .decodeSingle<Profile>()
  }

  suspend fun enrollFace(
    userId: String,
    embedding: FloatArray,
    avatarJpegBytes: ByteArray?,
  ): Profile {
    val client = SupabaseProvider.requireClient()
    val serialized = FaceEmbeddingHelper.serializeEmbedding(embedding)
    var avatarObjectPath: String? = null

    if (avatarJpegBytes != null && avatarJpegBytes.isNotEmpty()) {
      val path = "$userId/avatar.jpg"
      client.storage
        .from(SupabaseProvider.BUCKET_FACE_AVATARS)
        .upload(path = path, data = avatarJpegBytes) {
          upsert = true
        }
      avatarObjectPath = path
    }

    return client.postgrest
      .from(SupabaseProvider.TABLE_PROFILES)
      .update(
        FaceEnrollmentUpdateRequest(
          faceEmbedding = serialized,
          avatarUrl = avatarObjectPath,
        )
      ) {
        select()
        filter {
          eq("id", userId)
        }
      }
      .decodeSingle<Profile>()
  }

  suspend fun getSignedAvatarUrl(storedPathOrUrl: String?): String? {
    if (storedPathOrUrl.isNullOrBlank()) return null
    if (storedPathOrUrl.startsWith("https://")) return storedPathOrUrl
    val client = SupabaseProvider.requireClient()
    return runCatching {
      client.storage
        .from(SupabaseProvider.BUCKET_FACE_AVATARS)
        .createSignedUrl(path = storedPathOrUrl, expiresIn = 15.minutes)
    }.getOrNull()
  }
}
