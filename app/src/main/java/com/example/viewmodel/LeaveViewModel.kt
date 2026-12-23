package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.LeaveType
import com.example.data.repository.LeaveRepository
import com.example.util.UiState
import com.example.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LeaveUiState(
  val requestsState: UiState<List<LeaveRequest>> = UiState.Idle,
  val submitState: UiState<String> = UiState.Idle,
)

class LeaveViewModel(
  private val leaveRepository: LeaveRepository = LeaveRepository(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(LeaveUiState())
  val uiState: StateFlow<LeaveUiState> = _uiState.asStateFlow()

  fun loadRequests(userId: String, isAdmin: Boolean = false) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(requestsState = UiState.Loading)
      try {
        val list = if (isAdmin) {
          leaveRepository.getAllLeaveRequests()
        } else {
          leaveRepository.getMyLeaveRequests(userId)
        }
        _uiState.value = _uiState.value.copy(requestsState = UiState.Success(list))
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          requestsState = UiState.Error(e.toUserMessage("Gagal memuat daftar pengajuan izin."), e)
        )
      }
    }
  }

  fun submitRequest(
    userId: String,
    leaveType: LeaveType,
    startDate: String,
    endDate: String,
    reason: String,
    isAdmin: Boolean = false,
  ) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(submitState = UiState.Loading)
      try {
        leaveRepository.submitLeaveRequest(
          userId = userId,
          leaveType = leaveType,
          startDate = startDate,
          endDate = endDate,
          reason = reason,
        )
        _uiState.value = _uiState.value.copy(
          submitState = UiState.Success("Pengajuan ${leaveType.label.lowercase()} berhasil dikirim.")
        )
        loadRequests(userId, isAdmin)
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          submitState = UiState.Error(e.toUserMessage("Gagal mengirim pengajuan izin."), e)
        )
      }
    }
  }

  fun cancelRequest(userId: String, requestId: String, isAdmin: Boolean = false) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(submitState = UiState.Loading)
      try {
        leaveRepository.cancelPendingLeaveRequest(userId, requestId)
        _uiState.value = _uiState.value.copy(
          submitState = UiState.Success("Pengajuan izin dibatalkan.")
        )
        loadRequests(userId, isAdmin)
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          submitState = UiState.Error(e.toUserMessage("Gagal membatalkan pengajuan."), e)
        )
      }
    }
  }

  fun reviewRequestAsAdmin(
    requestId: String,
    adminUserId: String,
    newStatus: LeaveStatus,
  ) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(submitState = UiState.Loading)
      try {
        leaveRepository.updateLeaveStatusAsAdmin(requestId, adminUserId, newStatus)
        _uiState.value = _uiState.value.copy(
          submitState = UiState.Success("Status pengajuan diperbarui menjadi ${newStatus.label}.")
        )
        loadRequests(adminUserId, isAdmin = true)
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          submitState = UiState.Error(e.toUserMessage("Gagal memperbarui status pengajuan."), e)
        )
      }
    }
  }

  fun clearSubmitState() {
    _uiState.value = _uiState.value.copy(submitState = UiState.Idle)
  }
}
