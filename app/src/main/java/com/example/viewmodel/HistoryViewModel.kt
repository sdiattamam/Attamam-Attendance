package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Attendance
import com.example.data.model.AttendanceStatus
import com.example.data.repository.AttendanceRepository
import com.example.util.DateTimeHelper
import com.example.util.UiState
import com.example.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HistoryUiState(
  val selectedYear: Int = DateTimeHelper.currentYearMonthWib().first,
  val selectedMonth: Int = DateTimeHelper.currentYearMonthWib().second,
  val selectedStatus: AttendanceStatus? = null,
  val recordsState: UiState<List<Attendance>> = UiState.Idle,
  val signedPhotoUrls: Map<String, String> = emptyMap(),
)

class HistoryViewModel(
  private val attendanceRepository: AttendanceRepository = AttendanceRepository(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(HistoryUiState())
  val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

  fun loadHistory(userId: String) {
    val current = _uiState.value
    viewModelScope.launch {
      _uiState.value = current.copy(recordsState = UiState.Loading)
      try {
        val list = attendanceRepository.getMonthlyAttendances(
          userId = userId,
          year = current.selectedYear,
          monthOneBased = current.selectedMonth,
          statusFilter = current.selectedStatus,
        )
        _uiState.value = _uiState.value.copy(
          recordsState = UiState.Success(list)
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          recordsState = UiState.Error(e.toUserMessage("Gagal memuat riwayat absensi."), e)
        )
      }
    }
  }

  fun changeMonth(userId: String, year: Int, monthOneBased: Int) {
    _uiState.value = _uiState.value.copy(
      selectedYear = year,
      selectedMonth = monthOneBased.coerceIn(1, 12),
    )
    loadHistory(userId)
  }

  fun previousMonth(userId: String) {
    val current = _uiState.value
    val (newYear, newMonth) = if (current.selectedMonth == 1) {
      (current.selectedYear - 1) to 12
    } else {
      current.selectedYear to (current.selectedMonth - 1)
    }
    changeMonth(userId, newYear, newMonth)
  }

  fun nextMonth(userId: String) {
    val current = _uiState.value
    val (newYear, newMonth) = if (current.selectedMonth == 12) {
      (current.selectedYear + 1) to 1
    } else {
      current.selectedYear to (current.selectedMonth + 1)
    }
    changeMonth(userId, newYear, newMonth)
  }

  fun filterByStatus(userId: String, status: AttendanceStatus?) {
    _uiState.value = _uiState.value.copy(selectedStatus = status)
    loadHistory(userId)
  }

  fun loadSignedPhotoUrl(attendanceId: String, storedPathOrUrl: String?) {
    if (storedPathOrUrl.isNullOrBlank()) return
    if (_uiState.value.signedPhotoUrls.containsKey(attendanceId)) return
    viewModelScope.launch {
      val resolved = attendanceRepository.getSignedPhotoUrl(storedPathOrUrl) ?: return@launch
      _uiState.value = _uiState.value.copy(
        signedPhotoUrls = _uiState.value.signedPhotoUrls + (attendanceId to resolved)
      )
    }
  }
}
