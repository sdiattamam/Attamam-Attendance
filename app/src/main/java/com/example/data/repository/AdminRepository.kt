package com.example.data.repository

import com.example.data.model.Attendance
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.LeaveStatusUpdateRequest
import com.example.data.model.OfficeLocation
import com.example.data.model.OfficeLocationUpsertRequest
import com.example.data.model.Profile
import com.example.data.model.RoleUpdateRequest
import com.example.data.remote.SupabaseProvider
import com.example.util.DateTimeHelper
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage

class AdminRepository {

  suspend fun getAllProfiles(): List<Profile> {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_PROFILES)
      .select {
        order(column = "full_name", order = Order.ASCENDING)
      }
      .decodeList<Profile>()
  }

  suspend fun updateUserRole(targetUserId: String, newRole: String): Profile {
    require(newRole == "admin" || newRole == "employee") {
      "Peran harus berupa 'admin' atau 'employee'."
    }
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_PROFILES)
      .update(RoleUpdateRequest(role = newRole)) {
        select()
        filter {
          eq("id", targetUserId)
        }
      }
      .decodeSingle<Profile>()
  }

  suspend fun getAttendancesByDate(isoDate: String): List<Attendance> {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_ATTENDANCES)
      .select {
        filter {
          eq("date", isoDate)
        }
        order(column = "clock_in_time", order = Order.ASCENDING)
      }
      .decodeList<Attendance>()
  }

  suspend fun getAllOfficeLocations(): List<OfficeLocation> {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_OFFICE_LOCATIONS)
      .select {
        order(column = "created_at", order = Order.ASCENDING)
      }
      .decodeList<OfficeLocation>()
  }

  suspend fun saveOfficeLocation(
    existingId: String?,
    name: String,
    latitude: Double,
    longitude: Double,
    radiusMeters: Int,
    isActive: Boolean,
  ): OfficeLocation {
    val cleanName = name.trim()
    require(cleanName.length >= 3) { "Nama lokasi minimal 3 karakter." }
    require(latitude in -90.0..90.0) { "Latitude harus di antara -90 dan 90." }
    require(longitude in -180.0..180.0) { "Longitude harus di antara -180 dan 180." }
    require(radiusMeters in 10..5000) { "Radius geofencing harus antara 10 hingga 5.000 meter." }

    val payload = OfficeLocationUpsertRequest(
      name = cleanName,
      latitude = latitude,
      longitude = longitude,
      radiusMeters = radiusMeters,
      isActive = isActive,
    )
    val client = SupabaseProvider.requireClient()
    return if (existingId.isNullOrBlank()) {
      client.postgrest
        .from(SupabaseProvider.TABLE_OFFICE_LOCATIONS)
        .insert(payload) { select() }
        .decodeSingle<OfficeLocation>()
    } else {
      client.postgrest
        .from(SupabaseProvider.TABLE_OFFICE_LOCATIONS)
        .update(payload) {
          select()
          filter {
            eq("id", existingId)
          }
        }
        .decodeSingle<OfficeLocation>()
    }
  }

  suspend fun deleteOfficeLocation(locationId: String) {
    val client = SupabaseProvider.requireClient()
    client.postgrest
      .from(SupabaseProvider.TABLE_OFFICE_LOCATIONS)
      .delete {
        filter {
          eq("id", locationId)
        }
      }
  }

  suspend fun getPendingLeaveRequests(): List<LeaveRequest> {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_LEAVE_REQUESTS)
      .select {
        filter {
          eq("status", LeaveStatus.PENDING.dbValue)
        }
        order(column = "created_at", order = Order.DESCENDING)
      }
      .decodeList<LeaveRequest>()
  }

  suspend fun reviewLeaveRequest(
    requestId: String,
    adminUserId: String,
    newStatus: LeaveStatus,
  ): LeaveRequest {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_LEAVE_REQUESTS)
      .update(
        LeaveStatusUpdateRequest(
          status = newStatus.dbValue,
          reviewedBy = adminUserId,
          reviewedAt = DateTimeHelper.nowIsoUtc(),
        )
      ) {
        select()
        filter {
          eq("id", requestId)
        }
      }
      .decodeSingle<LeaveRequest>()
  }

  suspend fun updateEmployeeProfile(
    targetUserId: String,
    fullName: String,
    nip: String?,
    department: String,
    role: String,
  ): Profile {
    val cleanName = fullName.trim()
    val cleanDept = department.trim().ifBlank { "Guru" }
    val cleanNip = nip?.trim()?.takeIf { it.isNotBlank() }
    require(cleanName.length >= 3) { "Nama lengkap minimal 3 karakter." }
    require(role == "admin" || role == "employee") {
      "Peran harus berupa 'admin' atau 'employee'."
    }
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_PROFILES)
      .update(
        com.example.data.model.AdminProfileUpdateRequest(
          nip = cleanNip,
          fullName = cleanName,
          department = cleanDept,
          role = role,
        )
      ) {
        select()
        filter {
          eq("id", targetUserId)
        }
      }
      .decodeSingle<Profile>()
  }

  suspend fun deleteEmployeeProfile(targetUserId: String) {
    val client = SupabaseProvider.requireClient()
    client.postgrest
      .from(SupabaseProvider.TABLE_PROFILES)
      .delete {
        filter {
          eq("id", targetUserId)
        }
      }
  }

  suspend fun getAttendancesByDateRange(startDate: String, endDate: String): List<Attendance> {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_ATTENDANCES)
      .select {
        filter {
          gte("date", startDate)
          lte("date", endDate)
        }
        order(column = "date", order = Order.ASCENDING)
      }
      .decodeList<Attendance>()
  }

  suspend fun getLeaveRequestsByDateRange(startDate: String, endDate: String): List<LeaveRequest> {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_LEAVE_REQUESTS)
      .select {
        filter {
          lte("start_date", endDate)
          gte("end_date", startDate)
        }
        order(column = "start_date", order = Order.ASCENDING)
      }
      .decodeList<LeaveRequest>()
  }

  suspend fun deleteAttendance(attendanceId: String, photoUrl: String? = null) {
    val client = SupabaseProvider.requireClient()
    client.postgrest
      .from(SupabaseProvider.TABLE_ATTENDANCES)
      .delete {
        filter {
          eq("id", attendanceId)
        }
      }
    deleteStoredAttendancePhotos(listOfNotNull(photoUrl))
  }

  suspend fun deleteAttendancesByDate(isoDate: String): Int {
    return deleteAttendancesByDateRange(isoDate, isoDate)
  }

  suspend fun deleteAttendancesByDateRange(startDate: String, endDate: String): Int {
    val client = SupabaseProvider.requireClient()
    val targets = client.postgrest
      .from(SupabaseProvider.TABLE_ATTENDANCES)
      .select(columns = Columns.list("id", "photo_url")) {
        filter {
          gte("date", startDate)
          lte("date", endDate)
        }
      }
      .decodeList<AttendancePhotoRef>()

    if (targets.isEmpty()) return 0

    client.postgrest
      .from(SupabaseProvider.TABLE_ATTENDANCES)
      .delete {
        filter {
          gte("date", startDate)
          lte("date", endDate)
        }
      }

    deleteStoredAttendancePhotos(targets.mapNotNull { it.photoUrl })
    return targets.size
  }

  suspend fun deleteAllAttendances(): Int {
    val client = SupabaseProvider.requireClient()
    val targets = client.postgrest
      .from(SupabaseProvider.TABLE_ATTENDANCES)
      .select(columns = Columns.list("id", "photo_url"))
      .decodeList<AttendancePhotoRef>()

    if (targets.isEmpty()) return 0

    // PostgREST mewajibkan filter pada operasi DELETE; kondisi UUID != nil UUID mencocokkan semua baris valid
    client.postgrest
      .from(SupabaseProvider.TABLE_ATTENDANCES)
      .delete {
        filter {
          neq("id", "00000000-0000-0000-0000-000000000000")
        }
      }

    deleteStoredAttendancePhotos(targets.mapNotNull { it.photoUrl })
    return targets.size
  }

  private suspend fun deleteStoredAttendancePhotos(rawPaths: List<String>) {
    val cleaned = rawPaths
      .mapNotNull { raw ->
        val trimmed = raw.trim()
        when {
          trimmed.isBlank() -> null
          trimmed.contains("/${SupabaseProvider.BUCKET_ATTENDANCE_PHOTOS}/") ->
            trimmed.substringAfter("/${SupabaseProvider.BUCKET_ATTENDANCE_PHOTOS}/")
              .substringBefore("?")
              .takeIf { it.isNotBlank() }
          trimmed.startsWith("http://") || trimmed.startsWith("https://") -> null
          else -> trimmed
        }
      }
      .distinct()

    if (cleaned.isEmpty()) return
    val bucket = SupabaseProvider.requireClient().storage.from(SupabaseProvider.BUCKET_ATTENDANCE_PHOTOS)
    // Hapus bertahap per 50 file agar tetap ringan
    cleaned.chunked(50).forEach { chunk ->
      runCatching { bucket.delete(chunk) }
    }
  }

  suspend fun getWorkSchedule(): com.example.data.model.WorkSchedule? {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_WORK_SCHEDULES)
      .select {
        order(column = "updated_at", order = Order.DESCENDING)
        limit(1)
      }
      .decodeList<com.example.data.model.WorkSchedule>()
      .firstOrNull()
  }

  suspend fun saveWorkSchedule(
    existingId: String?,
    clockInOpen: String,
    clockInClose: String,
    workStart: String,
    lateToleranceMinutes: Int,
    workEnd: String,
    clockOutOpen: String,
    clockOutClose: String,
  ): com.example.data.model.WorkSchedule {
    val inOpenMin = DateTimeHelper.parseHhMmToMinutes(clockInOpen)
      ?: throw IllegalArgumentException("Format jam buka absen masuk tidak valid.")
    val inCloseMin = DateTimeHelper.parseHhMmToMinutes(clockInClose)
      ?: throw IllegalArgumentException("Format jam tutup absen masuk tidak valid.")
    val startMin = DateTimeHelper.parseHhMmToMinutes(workStart)
      ?: throw IllegalArgumentException("Format jam kehadiran tidak valid.")
    val endMin = DateTimeHelper.parseHhMmToMinutes(workEnd)
      ?: throw IllegalArgumentException("Format jam pulang tidak valid.")
    val outOpenMin = DateTimeHelper.parseHhMmToMinutes(clockOutOpen)
      ?: throw IllegalArgumentException("Format jam buka absen pulang tidak valid.")
    val outCloseMin = DateTimeHelper.parseHhMmToMinutes(clockOutClose)
      ?: throw IllegalArgumentException("Format jam tutup absen pulang tidak valid.")

    require(inOpenMin < inCloseMin) {
      "Jam buka absen masuk harus lebih awal dari jam tutupnya."
    }
    require(startMin in inOpenMin..inCloseMin) {
      "Jam kehadiran harus berada di dalam rentang absen masuk dibuka."
    }
    require(lateToleranceMinutes in 0..180) {
      "Toleransi keterlambatan harus antara 0 hingga 180 menit."
    }
    require(outOpenMin < outCloseMin) {
      "Jam buka absen pulang harus lebih awal dari jam tutupnya."
    }
    require(endMin in outOpenMin..outCloseMin) {
      "Jam pulang harus berada di dalam rentang absen pulang dibuka."
    }

    val payload = com.example.data.model.WorkScheduleUpsertRequest(
      label = "Jadwal Utama",
      clockInOpenTime = DateTimeHelper.formatMinutesHhMm(inOpenMin),
      clockInCloseTime = DateTimeHelper.formatMinutesHhMm(inCloseMin),
      workStartTime = DateTimeHelper.formatMinutesHhMm(startMin),
      lateToleranceMinutes = lateToleranceMinutes,
      workEndTime = DateTimeHelper.formatMinutesHhMm(endMin),
      clockOutOpenTime = DateTimeHelper.formatMinutesHhMm(outOpenMin),
      clockOutCloseTime = DateTimeHelper.formatMinutesHhMm(outCloseMin),
    )

    val client = SupabaseProvider.requireClient()
    // Pastikan selalu memperbarui baris jadwal terbaru agar tidak tercipta duplikat di database
    val targetId = existingId?.takeIf { it.isNotBlank() } ?: getWorkSchedule()?.id?.takeIf { it.isNotBlank() }
    if (!targetId.isNullOrBlank()) {
      val updated = client.postgrest
        .from(SupabaseProvider.TABLE_WORK_SCHEDULES)
        .update(payload) {
          select()
          filter {
            eq("id", targetId)
          }
        }
        .decodeList<com.example.data.model.WorkSchedule>()
        .firstOrNull()
      if (updated != null) return updated
    }

    return client.postgrest
      .from(SupabaseProvider.TABLE_WORK_SCHEDULES)
      .insert(payload) { select() }
      .decodeSingle<com.example.data.model.WorkSchedule>()
  }
}

@kotlinx.serialization.Serializable
private data class AttendancePhotoRef(
  val id: String,
  @kotlinx.serialization.SerialName("photo_url") val photoUrl: String? = null,
)
