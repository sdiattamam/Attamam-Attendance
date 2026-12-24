package com.example.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
  val id: String,
  val nip: String? = null,
  @SerialName("full_name") val fullName: String = "",
  val department: String = "Guru",
  val role: String = "employee",
  @SerialName("face_embedding") val faceEmbedding: String? = null,
  @SerialName("avatar_url") val avatarUrl: String? = null,
  @SerialName("created_at") val createdAt: String? = null,
  @SerialName("updated_at") val updatedAt: String? = null,
) {
  val isAdmin: Boolean
    get() = role.equals("admin", ignoreCase = true)

  val hasFaceEnrolled: Boolean
    get() = !faceEmbedding.isNullOrBlank()
}

@Serializable
data class ProfileUpdateRequest(
  val nip: String? = null,
  @SerialName("full_name") val fullName: String,
  val department: String,
)

@Serializable
data class FaceEnrollmentUpdateRequest(
  @SerialName("face_embedding") val faceEmbedding: String,
  @SerialName("avatar_url") val avatarUrl: String? = null,
)

@Serializable
data class OfficeLocation(
  val id: String,
  val name: String,
  val latitude: Double,
  val longitude: Double,
  @SerialName("radius_meters") val radiusMeters: Int,
  @SerialName("is_active") val isActive: Boolean = true,
  @SerialName("created_at") val createdAt: String? = null,
  @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class Attendance(
  val id: String,
  @SerialName("user_id") val userId: String,
  val date: String,
  @SerialName("clock_in_time") val clockInTime: String? = null,
  @SerialName("clock_out_time") val clockOutTime: String? = null,
  @SerialName("clock_in_lat") val clockInLat: Double? = null,
  @SerialName("clock_in_lng") val clockInLng: Double? = null,
  @SerialName("clock_out_lat") val clockOutLat: Double? = null,
  @SerialName("clock_out_lng") val clockOutLng: Double? = null,
  @SerialName("photo_url") val photoUrl: String? = null,
  val status: String = AttendanceStatus.HADIR.dbValue,
  @SerialName("similarity_score") val similarityScore: Double? = null,
  val notes: String? = null,
  @SerialName("created_at") val createdAt: String? = null,
  @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class AttendanceClockInRequest(
  @SerialName("user_id") val userId: String,
  val date: String,
  @SerialName("clock_in_time") val clockInTime: String,
  @SerialName("clock_in_lat") val clockInLat: Double,
  @SerialName("clock_in_lng") val clockInLng: Double,
  @SerialName("photo_url") val photoUrl: String? = null,
  val status: String,
  @SerialName("similarity_score") val similarityScore: Double,
  val notes: String? = null,
)

@Serializable
data class AttendanceClockOutRequest(
  @SerialName("clock_out_time") val clockOutTime: String,
  @SerialName("clock_out_lat") val clockOutLat: Double,
  @SerialName("clock_out_lng") val clockOutLng: Double,
  val notes: String? = null,
)

enum class AttendanceStatus(val dbValue: String, val label: String) {
  HADIR("hadir", "Tepat Waktu"),
  TERLAMBAT("terlambat", "Terlambat"),
  IZIN("izin", "Izin"),
  SAKIT("sakit", "Sakit");

  companion object {
    fun fromDbValue(value: String?): AttendanceStatus =
      entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: HADIR
  }
}

data class AttendanceSummary(
  val totalHadir: Int = 0,
  val totalTerlambat: Int = 0,
  val totalIzin: Int = 0,
  val totalSakit: Int = 0,
) {
  val totalIzinGabungan: Int
    get() = totalIzin + totalSakit

  val totalCatatan: Int
    get() = totalHadir + totalTerlambat + totalIzin + totalSakit
}

@Serializable
data class LeaveRequest(
  val id: String,
  @SerialName("user_id") val userId: String,
  @SerialName("leave_type") val leaveType: String,
  @SerialName("start_date") val startDate: String,
  @SerialName("end_date") val endDate: String,
  val reason: String,
  val status: String = LeaveStatus.PENDING.dbValue,
  @SerialName("reviewed_by") val reviewedBy: String? = null,
  @SerialName("reviewed_at") val reviewedAt: String? = null,
  @SerialName("created_at") val createdAt: String? = null,
  @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class LeaveRequestInsert(
  @SerialName("user_id") val userId: String,
  @SerialName("leave_type") val leaveType: String,
  @SerialName("start_date") val startDate: String,
  @SerialName("end_date") val endDate: String,
  val reason: String,
)

@Serializable
data class LeaveStatusUpdateRequest(
  val status: String,
  @SerialName("reviewed_by") val reviewedBy: String,
  @SerialName("reviewed_at") val reviewedAt: String,
)

enum class LeaveType(val dbValue: String, val label: String) {
  IZIN("izin", "Izin"),
  SAKIT("sakit", "Sakit"),
  CUTI("cuti", "Cuti");

  companion object {
    fun fromDbValue(value: String?): LeaveType =
      entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: IZIN
  }
}

enum class LeaveStatus(val dbValue: String, val label: String) {
  PENDING("pending", "Menunggu"),
  APPROVED("approved", "Disetujui"),
  REJECTED("rejected", "Ditolak");

  companion object {
    fun fromDbValue(value: String?): LeaveStatus =
      entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: PENDING
  }
}

@Serializable
data class OfficeLocationUpsertRequest(
  val name: String,
  val latitude: Double,
  val longitude: Double,
  @SerialName("radius_meters") val radiusMeters: Int,
  @SerialName("is_active") val isActive: Boolean = true,
)

@Serializable
data class RoleUpdateRequest(
  val role: String,
)

data class AdminDashboardStats(
  val totalPegawai: Int = 0,
  val hadirHariIni: Int = 0,
  val terlambatHariIni: Int = 0,
  val izinHariIni: Int = 0,
  val belumAbsenHariIni: Int = 0,
  val wajahTerdaftar: Int = 0,
  val pengajuanPending: Int = 0,
)

@Serializable
data class AdminProfileUpdateRequest(
  val nip: String? = null,
  @SerialName("full_name") val fullName: String,
  val department: String,
  val role: String,
)

enum class ReportPeriodType(val label: String) {
  HARIAN("Harian"),
  BULANAN("Bulanan"),
  SEMESTER("Per-Semester"),
}

enum class DailyAttendanceFilter(val label: String) {
  SEMUA("Semua"),
  HADIR("Tepat Waktu"),
  TERLAMBAT("Terlambat"),
  IZIN("Izin/Sakit"),
  BELUM_ABSEN("Belum Absen"),
}

enum class RoleFilter(val label: String) {
  SEMUA("Semua"),
  ADMIN("Admin"),
  PEGAWAI("Pegawai"),
}

enum class LeaderboardSortMode(val label: String) {
  SKOR("Skor"),
  KEHADIRAN("Kehadiran"),
  JAM_MASUK("Jam Masuk"),
  IZIN("Izin Sedikit"),
}

data class EmployeeRecapRow(
  val profile: Profile,
  val totalHadirTepat: Int,
  val totalTerlambat: Int,
  val totalIzin: Int,
  val totalSakit: Int,
  val totalCuti: Int,
  val averageClockInMinutes: Double?,
  val attendanceRatePercent: Double,
  val totalHariHadir: Int,
) {
  val totalIzinGabungan: Int
    get() = totalIzin + totalSakit + totalCuti
}

data class EmployeeLeaderboardEntry(
  val rank: Int,
  val profile: Profile,
  val totalHadirTepat: Int,
  val totalTerlambat: Int,
  val totalHadir: Int,
  val totalIzinDanCuti: Int,
  val averageClockInMinutes: Double?,
  val disciplineScore: Double,
)

enum class ScheduleWindowStatus {
  OPEN,
  BEFORE_OPEN,
  AFTER_CLOSE,
}

@Serializable
data class WorkSchedule(
  val id: String = "",
  val label: String = "Jadwal Utama",
  @SerialName("clock_in_open_time") val clockInOpenTime: String = "06:00",
  @SerialName("clock_in_close_time") val clockInCloseTime: String = "09:00",
  @SerialName("work_start_time") val workStartTime: String = "07:00",
  @SerialName("late_tolerance_minutes") val lateToleranceMinutes: Int = 15,
  @SerialName("work_end_time") val workEndTime: String = "14:00",
  @SerialName("clock_out_open_time") val clockOutOpenTime: String = "13:00",
  @SerialName("clock_out_close_time") val clockOutCloseTime: String = "18:00",
  @SerialName("updated_at") val updatedAt: String? = null,
) {
  private fun parseMinutes(raw: String, fallback: Int): Int {
    val match = Regex("""^(\d{1,2}):(\d{2})""").find(raw.trim()) ?: return fallback
    val h = match.groupValues[1].toIntOrNull() ?: return fallback
    val m = match.groupValues[2].toIntOrNull() ?: return fallback
    if (h !in 0..23 || m !in 0..59) return fallback
    return h * 60 + m
  }

  private fun formatNormalized(raw: String, fallbackMinutes: Int): String {
    val mins = parseMinutes(raw, fallbackMinutes)
    return String.format(java.util.Locale.US, "%02d:%02d", mins / 60, mins % 60)
  }

  val clockInOpenMinutes: Int
    get() = parseMinutes(clockInOpenTime, 6 * 60)

  val clockInCloseMinutes: Int
    get() = parseMinutes(clockInCloseTime, 9 * 60)

  val workStartMinutes: Int
    get() = parseMinutes(workStartTime, 7 * 60)

  val lateCutoffMinutes: Int
    get() = (workStartMinutes + lateToleranceMinutes.coerceIn(0, 180)).coerceAtMost(23 * 60 + 59)

  val lateCutoffFormatted: String
    get() {
      val c = lateCutoffMinutes
      return String.format(java.util.Locale.US, "%02d:%02d", c / 60, c % 60)
    }

  val workEndMinutes: Int
    get() = parseMinutes(workEndTime, 14 * 60)

  val clockOutOpenMinutes: Int
    get() = parseMinutes(clockOutOpenTime, 13 * 60)

  val clockOutCloseMinutes: Int
    get() = parseMinutes(clockOutCloseTime, 18 * 60)

  val displayClockInOpen: String
    get() = formatNormalized(clockInOpenTime, 6 * 60)

  val displayClockInClose: String
    get() = formatNormalized(clockInCloseTime, 9 * 60)

  val displayWorkStart: String
    get() = formatNormalized(workStartTime, 7 * 60)

  val displayWorkEnd: String
    get() = formatNormalized(workEndTime, 14 * 60)

  val displayClockOutOpen: String
    get() = formatNormalized(clockOutOpenTime, 13 * 60)

  val displayClockOutClose: String
    get() = formatNormalized(clockOutCloseTime, 18 * 60)

  private fun evaluateWindowStatus(
    nowMinutes: Int,
    openMinutes: Int,
    closeMinutes: Int,
  ): ScheduleWindowStatus {
    val now = nowMinutes.coerceIn(0, 23 * 60 + 59)
    val open = openMinutes.coerceIn(0, 23 * 60 + 59)
    val close = closeMinutes.coerceIn(0, 23 * 60 + 59)
    return if (open <= close) {
      when {
        now < open -> ScheduleWindowStatus.BEFORE_OPEN
        now > close -> ScheduleWindowStatus.AFTER_CLOSE
        else -> ScheduleWindowStatus.OPEN
      }
    } else {
      // Rentang lintas tengah malam (misal 22:00 - 06:00)
      if (now >= open || now <= close) {
        ScheduleWindowStatus.OPEN
      } else {
        ScheduleWindowStatus.BEFORE_OPEN
      }
    }
  }

  fun clockInWindowStatus(nowMinutes: Int): ScheduleWindowStatus =
    evaluateWindowStatus(nowMinutes, clockInOpenMinutes, clockInCloseMinutes)

  fun clockOutWindowStatus(nowMinutes: Int): ScheduleWindowStatus =
    evaluateWindowStatus(nowMinutes, clockOutOpenMinutes, clockOutCloseMinutes)

  fun isLateAt(nowMinutes: Int): Boolean = nowMinutes > lateCutoffMinutes

  companion object {
    val DEFAULT = WorkSchedule()
  }
}

@Serializable
data class WorkScheduleUpsertRequest(
  val label: String = "Jadwal Utama",
  @SerialName("clock_in_open_time") val clockInOpenTime: String,
  @SerialName("clock_in_close_time") val clockInCloseTime: String,
  @SerialName("work_start_time") val workStartTime: String,
  @SerialName("late_tolerance_minutes") val lateToleranceMinutes: Int,
  @SerialName("work_end_time") val workEndTime: String,
  @SerialName("clock_out_open_time") val clockOutOpenTime: String,
  @SerialName("clock_out_close_time") val clockOutCloseTime: String,
)


