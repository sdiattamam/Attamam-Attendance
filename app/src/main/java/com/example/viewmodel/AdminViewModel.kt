package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminDashboardStats
import com.example.data.model.Attendance
import com.example.data.model.AttendanceStatus
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.OfficeLocation
import com.example.data.model.Profile
import com.example.data.repository.AdminRepository
import com.example.data.repository.AttendanceRepository
import com.example.util.DateTimeHelper
import com.example.util.LocationHelper
import com.example.util.UiState
import com.example.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AdminSection(val label: String) {
  RINGKASAN("Ringkasan"),
  KEHADIRAN("Kehadiran"),
  PEGAWAI("Pegawai"),
  LOKASI("Lokasi"),
}

data class AdminUiState(
  val selectedSection: AdminSection = AdminSection.RINGKASAN,
  val selectedDate: String = DateTimeHelper.todayIsoDate(),
  val searchQuery: String = "",
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val profiles: List<Profile> = emptyList(),
  val attendances: List<Attendance> = emptyList(),
  val officeLocations: List<OfficeLocation> = emptyList(),
  val pendingLeaves: List<LeaveRequest> = emptyList(),
  val stats: AdminDashboardStats = AdminDashboardStats(),
  val signedPhotoUrls: Map<String, String> = emptyMap(),
  val actionState: UiState<String> = UiState.Idle,
)

class AdminViewModel(
  private val adminRepository: AdminRepository = AdminRepository(),
  private val attendanceRepository: AttendanceRepository = AttendanceRepository(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(AdminUiState())
  val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

  fun selectSection(section: AdminSection) {
    _uiState.value = _uiState.value.copy(selectedSection = section)
  }

  fun updateSearchQuery(query: String) {
    _uiState.value = _uiState.value.copy(searchQuery = query)
  }

  fun loadAll(dateIso: String = _uiState.value.selectedDate) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(
        selectedDate = dateIso,
        isLoading = true,
        errorMessage = null,
      )
      try {
        val profiles = adminRepository.getAllProfiles()
        val attendances = adminRepository.getAttendancesByDate(dateIso)
        val locations = adminRepository.getAllOfficeLocations()
        val pendingLeaves = adminRepository.getPendingLeaveRequests()

        val stats = computeStats(profiles, attendances, pendingLeaves)
        _uiState.value = _uiState.value.copy(
          isLoading = false,
          profiles = profiles,
          attendances = attendances,
          officeLocations = locations,
          pendingLeaves = pendingLeaves,
          stats = stats,
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          isLoading = false,
          errorMessage = e.toUserMessage("Gagal memuat data Admin."),
        )
      }
    }
  }

  fun changeDate(newIsoDate: String) {
    if (!DateTimeHelper.isValidIsoDate(newIsoDate)) return
    loadAll(newIsoDate)
  }

  fun shiftDate(deltaDays: Int) {
    val shifted = DateTimeHelper.shiftIsoDate(_uiState.value.selectedDate, deltaDays)
    loadAll(shifted)
  }

  fun updateEmployeeRole(
    currentAdminId: String,
    targetUserId: String,
    newRole: String,
  ) {
    if (currentAdminId == targetUserId && newRole != "admin") {
      _uiState.value = _uiState.value.copy(
        actionState = UiState.Error("Anda tidak dapat menurunkan peran admin milik akun sendiri.")
      )
      return
    }
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(actionState = UiState.Loading)
      try {
        adminRepository.updateUserRole(targetUserId, newRole)
        val label = if (newRole == "admin") "Admin" else "Pegawai"
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Success("Peran pengguna diperbarui menjadi $label.")
        )
        loadAll()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Error(e.toUserMessage("Gagal mengubah peran pengguna."), e)
        )
      }
    }
  }

  fun saveOfficeLocation(
    existingId: String?,
    name: String,
    latitudeText: String,
    longitudeText: String,
    radiusText: String,
    isActive: Boolean,
  ) {
    val lat = latitudeText.trim().replace(",", ".").toDoubleOrNull()
    val lng = longitudeText.trim().replace(",", ".").toDoubleOrNull()
    val radius = radiusText.trim().toIntOrNull()

    if (lat == null || lng == null || radius == null) {
      _uiState.value = _uiState.value.copy(
        actionState = UiState.Error("Format latitude, longitude, atau radius tidak valid.")
      )
      return
    }

    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(actionState = UiState.Loading)
      try {
        adminRepository.saveOfficeLocation(
          existingId = existingId,
          name = name,
          latitude = lat,
          longitude = lng,
          radiusMeters = radius,
          isActive = isActive,
        )
        val verb = if (existingId.isNullOrBlank()) "ditambahkan" else "diperbarui"
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Success("Lokasi sekolah berhasil $verb.")
        )
        loadAll()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Error(e.toUserMessage("Gagal menyimpan lokasi sekolah."), e)
        )
      }
    }
  }

  fun deleteOfficeLocation(locationId: String) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(actionState = UiState.Loading)
      try {
        adminRepository.deleteOfficeLocation(locationId)
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Success("Lokasi sekolah dihapus.")
        )
        loadAll()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Error(e.toUserMessage("Gagal menghapus lokasi sekolah."), e)
        )
      }
    }
  }

  fun reviewLeave(requestId: String, adminUserId: String, newStatus: LeaveStatus) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(actionState = UiState.Loading)
      try {
        adminRepository.reviewLeaveRequest(requestId, adminUserId, newStatus)
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Success("Pengajuan izin diperbarui menjadi ${newStatus.label}.")
        )
        loadAll()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Error(e.toUserMessage("Gagal memproses pengajuan izin."), e)
        )
      }
    }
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

  fun clearActionState() {
    _uiState.value = _uiState.value.copy(actionState = UiState.Idle)
  }

  suspend fun captureCurrentCoordinates(locationHelper: LocationHelper): Result<Pair<Double, Double>> =
    runCatching {
      val loc = locationHelper.fetchLatestLocation()
      loc.latitude to loc.longitude
    }

  private fun computeStats(
    profiles: List<Profile>,
    attendances: List<Attendance>,
    pendingLeaves: List<LeaveRequest>,
  ): AdminDashboardStats {
    var hadir = 0
    var terlambat = 0
    var izin = 0
    val attendedUserIds = HashSet<String>()

    for (item in attendances) {
      attendedUserIds.add(item.userId)
      when (AttendanceStatus.fromDbValue(item.status)) {
        AttendanceStatus.HADIR -> hadir++
        AttendanceStatus.TERLAMBAT -> terlambat++
        AttendanceStatus.IZIN, AttendanceStatus.SAKIT -> izin++
      }
    }

    val enrolledCount = profiles.count { it.hasFaceEnrolled }
    val notCheckedIn = (profiles.size - attendedUserIds.size).coerceAtLeast(0)

    return AdminDashboardStats(
      totalPegawai = profiles.size,
      hadirHariIni = hadir,
      terlambatHariIni = terlambat,
      izinHariIni = izin,
      belumAbsenHariIni = notCheckedIn,
      wajahTerdaftar = enrolledCount,
      pengajuanPending = pendingLeaves.size,
    )
  }
}
