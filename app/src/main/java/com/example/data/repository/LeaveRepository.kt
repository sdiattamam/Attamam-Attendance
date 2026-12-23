package com.example.data.repository

import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveRequestInsert
import com.example.data.model.LeaveStatus
import com.example.data.model.LeaveStatusUpdateRequest
import com.example.data.model.LeaveType
import com.example.data.remote.SupabaseProvider
import com.example.util.DateTimeHelper
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order

class LeaveRepository {

  suspend fun getMyLeaveRequests(userId: String): List<LeaveRequest> {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_LEAVE_REQUESTS)
      .select {
        filter {
          eq("user_id", userId)
        }
        order(column = "created_at", order = Order.DESCENDING)
      }
      .decodeList<LeaveRequest>()
  }

  suspend fun getAllLeaveRequests(): List<LeaveRequest> {
    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_LEAVE_REQUESTS)
      .select {
        order(column = "created_at", order = Order.DESCENDING)
      }
      .decodeList<LeaveRequest>()
  }

  suspend fun submitLeaveRequest(
    userId: String,
    leaveType: LeaveType,
    startDate: String,
    endDate: String,
    reason: String,
  ): LeaveRequest {
    val cleanStart = startDate.trim()
    val cleanEnd = endDate.trim()
    val cleanReason = reason.trim()

    require(DateTimeHelper.isValidIsoDate(cleanStart)) {
      "Format tanggal mulai tidak valid (gunakan YYYY-MM-DD)."
    }
    require(DateTimeHelper.isValidIsoDate(cleanEnd)) {
      "Format tanggal selesai tidak valid (gunakan YYYY-MM-DD)."
    }
    require(cleanEnd >= cleanStart) {
      "Tanggal selesai tidak boleh lebih awal dari tanggal mulai."
    }
    require(cleanReason.length >= 3) {
      "Alasan pengajuan minimal 3 karakter."
    }

    val client = SupabaseProvider.requireClient()
    return client.postgrest
      .from(SupabaseProvider.TABLE_LEAVE_REQUESTS)
      .insert(
        LeaveRequestInsert(
          userId = userId,
          leaveType = leaveType.dbValue,
          startDate = cleanStart,
          endDate = cleanEnd,
          reason = cleanReason,
        )
      ) {
        select()
      }
      .decodeSingle<LeaveRequest>()
  }

  suspend fun cancelPendingLeaveRequest(userId: String, requestId: String) {
    val client = SupabaseProvider.requireClient()
    client.postgrest
      .from(SupabaseProvider.TABLE_LEAVE_REQUESTS)
      .delete {
        filter {
          eq("id", requestId)
          eq("user_id", userId)
          eq("status", LeaveStatus.PENDING.dbValue)
        }
      }
  }

  suspend fun updateLeaveStatusAsAdmin(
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
