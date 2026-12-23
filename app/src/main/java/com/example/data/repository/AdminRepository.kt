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
import io.github.jan.supabase.postgrest.query.Order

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
}
