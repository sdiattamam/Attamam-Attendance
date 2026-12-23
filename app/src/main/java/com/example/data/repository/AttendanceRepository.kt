package com.example.data.repository

import com.example.data.model.Attendance
import com.example.data.model.AttendanceClockInRequest
import com.example.data.model.AttendanceClockOutRequest
import com.example.data.model.AttendanceStatus
import com.example.data.model.AttendanceSummary
import com.example.data.model.OfficeLocation
import com.example.data.model.ScheduleWindowStatus
import com.example.data.model.WorkSchedule
import com.example.data.remote.SupabaseProvider
import com.example.util.DateTimeHelper
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlin.time.Duration.Companion.minutes

class AttendanceRepository {

  suspend fun getActiveOfficeLocation(): OfficeLocation? {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_OFFICE_LOCATIONS)
      .select {
        filter {
          eq("is_active", true)
        }
        limit(1)
      }
      .decodeSingleOrNull<OfficeLocation>()
  }

  suspend fun getActiveWorkSchedule(): WorkSchedule {
    val client = SupabaseProvider.requireClient()
    return runCatching {
      client.postgrest
        .from(SupabaseProvider.TABLE_WORK_SCHEDULES)
        .select {
          limit(1)
        }
        .decodeSingleOrNull<WorkSchedule>()
    }.getOrNull() ?: WorkSchedule.DEFAULT
  }

  suspend fun getTodayAttendance(userId: String): Attendance? {
    val client = SupabaseProvider.requireClient()
    val today = DateTimeHelper.todayIsoDate()
    return client.postgrest
      .from(SupabaseProvider.TABLE_ATTENDANCES)
      .select {
        filter {
          eq("user_id", userId)
          eq("date", today)
        }
      }
      .decodeSingleOrNull<Attendance>()
  }

  suspend fun getMonthlyAttendances(
    userId: String,
    year: Int,
    monthOneBased: Int,
    statusFilter: AttendanceStatus? = null,
  ): List<Attendance> {
    val client = SupabaseProvider.requireClient()
    val (startDate, endDate) = DateTimeHelper.monthDateRange(year, monthOneBased)
    return client.postgrest
      .from(SupabaseProvider.TABLE_ATTENDANCES)
      .select {
        filter {
          eq("user_id", userId)
          gte("date", startDate)
          lte("date", endDate)
          if (statusFilter != null) {
            eq("status", statusFilter.dbValue)
          }
        }
        order(column = "date", order = Order.DESCENDING)
      }
      .decodeList<Attendance>()
  }

  suspend fun getMonthlySummary(
    userId: String,
    year: Int,
    monthOneBased: Int,
  ): AttendanceSummary {
    val records = getMonthlyAttendances(userId, year, monthOneBased, statusFilter = null)
    var hadir = 0
    var terlambat = 0
    var izin = 0
    var sakit = 0
    for (item in records) {
      when (AttendanceStatus.fromDbValue(item.status)) {
        AttendanceStatus.HADIR -> hadir++
        AttendanceStatus.TERLAMBAT -> terlambat++
        AttendanceStatus.IZIN -> izin++
        AttendanceStatus.SAKIT -> sakit++
      }
    }
    return AttendanceSummary(
      totalHadir = hadir,
      totalTerlambat = terlambat,
      totalIzin = izin,
      totalSakit = sakit,
    )
  }

  suspend fun uploadAttendancePhoto(
    userId: String,
    jpegBytes: ByteArray,
    prefix: String = "in",
  ): String {
    val client = SupabaseProvider.requireClient()
    val today = DateTimeHelper.todayIsoDate()
    val safePrefix = prefix.lowercase().replace(Regex("[^a-z0-9_-]"), "")
    val path = "$userId/${today}_${safePrefix}_${System.currentTimeMillis()}.jpg"
    client.storage
      .from(SupabaseProvider.BUCKET_ATTENDANCE_PHOTOS)
      .upload(path = path, data = jpegBytes) {
        upsert = false
      }
    return path
  }

  suspend fun getSignedPhotoUrl(storedPathOrUrl: String?): String? {
    if (storedPathOrUrl.isNullOrBlank()) return null
    if (storedPathOrUrl.startsWith("https://")) return storedPathOrUrl
    val client = SupabaseProvider.requireClient()
    return runCatching {
      client.storage
        .from(SupabaseProvider.BUCKET_ATTENDANCE_PHOTOS)
        .createSignedUrl(path = storedPathOrUrl, expiresIn = 15.minutes)
    }.getOrNull()
  }

  suspend fun clockIn(
    userId: String,
    latitude: Double,
    longitude: Double,
    similarityScore: Double,
    photoBytes: ByteArray?,
    schedule: WorkSchedule = WorkSchedule.DEFAULT,
    notes: String? = null,
  ): Attendance {
    val client = SupabaseProvider.requireClient()
    val nowMinutes = DateTimeHelper.currentMinutesOfDayWib()
    when (schedule.clockInWindowStatus(nowMinutes)) {
      ScheduleWindowStatus.BEFORE_OPEN -> throw IllegalStateException(
        "Absen masuk belum dibuka. Jadwal dibuka pukul ${schedule.clockInOpenTime}–${schedule.clockInCloseTime} WIB."
      )
      ScheduleWindowStatus.AFTER_CLOSE -> throw IllegalStateException(
        "Absen masuk sudah ditutup (batas akhir pukul ${schedule.clockInCloseTime} WIB)."
      )
      ScheduleWindowStatus.OPEN -> Unit
    }

    val existing = getTodayAttendance(userId)
    if (existing != null && existing.clockInTime != null) {
      throw IllegalStateException("Anda sudah melakukan absensi masuk hari ini.")
    }

    val photoPath = photoBytes?.takeIf { it.isNotEmpty() }?.let { bytes ->
      uploadAttendancePhoto(userId = userId, jpegBytes = bytes, prefix = "in")
    }

    val status = if (schedule.isLateAt(nowMinutes)) {
      AttendanceStatus.TERLAMBAT
    } else {
      AttendanceStatus.HADIR
    }

    val request = AttendanceClockInRequest(
      userId = userId,
      date = DateTimeHelper.todayIsoDate(),
      clockInTime = DateTimeHelper.nowIsoUtc(),
      clockInLat = latitude,
      clockInLng = longitude,
      photoUrl = photoPath,
      status = status.dbValue,
      similarityScore = similarityScore.coerceIn(-1.0, 1.0),
      notes = notes?.trim()?.ifBlank { null },
    )

    return client.postgrest
      .from(SupabaseProvider.TABLE_ATTENDANCES)
      .insert(request) {
        select()
      }
      .decodeSingle<Attendance>()
  }

  suspend fun clockOut(
    userId: String,
    latitude: Double,
    longitude: Double,
    schedule: WorkSchedule = WorkSchedule.DEFAULT,
    notes: String? = null,
  ): Attendance {
    val client = SupabaseProvider.requireClient()
    val nowMinutes = DateTimeHelper.currentMinutesOfDayWib()
    when (schedule.clockOutWindowStatus(nowMinutes)) {
      ScheduleWindowStatus.BEFORE_OPEN -> throw IllegalStateException(
        "Absen pulang belum dibuka. Jadwal dibuka pukul ${schedule.clockOutOpenTime}–${schedule.clockOutCloseTime} WIB."
      )
      ScheduleWindowStatus.AFTER_CLOSE -> throw IllegalStateException(
        "Absen pulang sudah ditutup (batas akhir pukul ${schedule.clockOutCloseTime} WIB)."
      )
      ScheduleWindowStatus.OPEN -> Unit
    }

    val existing = getTodayAttendance(userId)
      ?: throw IllegalStateException("Belum ada catatan absensi masuk hari ini.")
    if (existing.clockOutTime != null) {
      throw IllegalStateException("Anda sudah melakukan absensi pulang hari ini.")
    }

    val mergedNotes = notes?.trim()?.ifBlank { null } ?: existing.notes
    val request = AttendanceClockOutRequest(
      clockOutTime = DateTimeHelper.nowIsoUtc(),
      clockOutLat = latitude,
      clockOutLng = longitude,
      notes = mergedNotes,
    )

    return client.postgrest
      .from(SupabaseProvider.TABLE_ATTENDANCES)
      .update(request) {
        select()
        filter {
          eq("id", existing.id)
          eq("user_id", userId)
        }
      }
      .decodeSingle<Attendance>()
  }
}
