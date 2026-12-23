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
