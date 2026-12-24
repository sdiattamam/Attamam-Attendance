package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminDashboardStats
import com.example.data.model.Attendance
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyAttendanceFilter
import com.example.data.model.EmployeeLeaderboardEntry
import com.example.data.model.EmployeeRecapRow
import com.example.data.model.LeaderboardSortMode
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.LeaveType
import com.example.data.model.OfficeLocation
import com.example.data.model.Profile
import com.example.data.model.ReportPeriodType
import com.example.data.model.RoleFilter
import com.example.data.model.WorkSchedule
import com.example.data.repository.AdminRepository
import com.example.data.repository.AttendanceRepository
import com.example.util.DateTimeHelper
import com.example.util.ExcelExporter
import com.example.util.ExcelReportMetadata
import com.example.util.LocationHelper
import com.example.util.UiState
import com.example.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

enum class AdminSection(val label: String) {
  RINGKASAN("Ringkasan"),
  KEHADIRAN("Kehadiran"),
  REKAP("Rekap & Excel"),
  RANKING("Leaderboard"),
  PEGAWAI("Pegawai"),
  JADWAL("Jam Kerja"),
  LOKASI("Lokasi"),
}

data class AdminUiState(
  val selectedSection: AdminSection = AdminSection.RINGKASAN,
  val selectedDate: String = DateTimeHelper.todayIsoDate(),
  val searchQuery: String = "",
  val dailyStatusFilter: DailyAttendanceFilter = DailyAttendanceFilter.SEMUA,
  val selectedDepartmentFilter: String? = null,
  val employeeRoleFilter: RoleFilter = RoleFilter.SEMUA,
  // Period selection for Rekap & Leaderboard
  val reportPeriodType: ReportPeriodType = ReportPeriodType.BULANAN,
  val reportYear: Int = DateTimeHelper.currentYearMonthWib().first,
  val reportMonth: Int = DateTimeHelper.currentYearMonthWib().second,
  val reportSemester: Int = DateTimeHelper.currentSemesterInfoWib().second,
  val leaderboardSortMode: LeaderboardSortMode = LeaderboardSortMode.SKOR,
  // Data
  val isLoading: Boolean = false,
  val isLoadingReport: Boolean = false,
  val errorMessage: String? = null,
  val profiles: List<Profile> = emptyList(),
  val attendances: List<Attendance> = emptyList(),
  val reportAttendances: List<Attendance> = emptyList(),
  val reportLeaves: List<LeaveRequest> = emptyList(),
  val officeLocations: List<OfficeLocation> = emptyList(),
  val workSchedule: WorkSchedule = WorkSchedule.DEFAULT,
  val isScheduleTableMissing: Boolean = false,
  val pendingLeaves: List<LeaveRequest> = emptyList(),
  val stats: AdminDashboardStats = AdminDashboardStats(),
  val recapRows: List<EmployeeRecapRow> = emptyList(),
  val leaderboardEntries: List<EmployeeLeaderboardEntry> = emptyList(),
  val signedPhotoUrls: Map<String, String> = emptyMap(),
  val actionState: UiState<String> = UiState.Idle,
) {
  val availableDepartments: List<String>
    get() = profiles
      .map { it.department.trim() }
      .filter { it.isNotBlank() }
      .distinct()
      .sorted()

  val currentReportRange: Pair<String, String>
    get() = when (reportPeriodType) {
      ReportPeriodType.HARIAN -> selectedDate to selectedDate
      ReportPeriodType.BULANAN -> DateTimeHelper.monthDateRange(reportYear, reportMonth)
      ReportPeriodType.SEMESTER -> DateTimeHelper.semesterDateRange(reportYear, reportSemester)
    }

  val currentReportPeriodLabel: String
    get() = when (reportPeriodType) {
      ReportPeriodType.HARIAN -> DateTimeHelper.formatDisplayDate(selectedDate)
      ReportPeriodType.BULANAN -> DateTimeHelper.formatMonthLabel(reportYear, reportMonth)
      ReportPeriodType.SEMESTER -> DateTimeHelper.formatSemesterLabel(reportYear, reportSemester)
    }

  val suggestedExcelFileName: String
    get() {
      val suffix = when (reportPeriodType) {
        ReportPeriodType.HARIAN -> "Harian_$selectedDate"
        ReportPeriodType.BULANAN -> String.format(Locale.US, "Bulanan_%04d-%02d", reportYear, reportMonth)
        ReportPeriodType.SEMESTER -> "Semester_${reportSemester}_$reportYear"
      }
      return "Rekap_Absensi_$suffix.xlsx"
    }
}

class AdminViewModel(
  private val adminRepository: AdminRepository = AdminRepository(),
  private val attendanceRepository: AttendanceRepository = AttendanceRepository(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(AdminUiState())
  val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

  fun selectSection(section: AdminSection) {
    _uiState.value = _uiState.value.copy(selectedSection = section)
    if (section == AdminSection.REKAP || section == AdminSection.RANKING) {
      if (_uiState.value.reportAttendances.isEmpty() && !_uiState.value.isLoadingReport) {
        loadReportData()
      }
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.value = _uiState.value.copy(searchQuery = query)
  }

  fun setDailyStatusFilter(filter: DailyAttendanceFilter) {
    _uiState.value = _uiState.value.copy(dailyStatusFilter = filter)
  }

  fun setDepartmentFilter(department: String?) {
    _uiState.value = _uiState.value.copy(selectedDepartmentFilter = department)
    recomputeReportAndLeaderboard()
  }

  fun setEmployeeRoleFilter(roleFilter: RoleFilter) {
    _uiState.value = _uiState.value.copy(employeeRoleFilter = roleFilter)
  }

  fun setReportPeriodType(periodType: ReportPeriodType) {
    _uiState.value = _uiState.value.copy(reportPeriodType = periodType)
    loadReportData()
  }

  fun shiftReportPeriod(delta: Int) {
    val cur = _uiState.value
    when (cur.reportPeriodType) {
      ReportPeriodType.HARIAN -> {
        val shifted = DateTimeHelper.shiftIsoDate(cur.selectedDate, delta)
        _uiState.value = cur.copy(selectedDate = shifted)
        loadAll(shifted)
      }
      ReportPeriodType.BULANAN -> {
        val (y, m) = DateTimeHelper.shiftYearMonth(cur.reportYear, cur.reportMonth, delta)
        _uiState.value = cur.copy(reportYear = y, reportMonth = m)
        loadReportData()
      }
      ReportPeriodType.SEMESTER -> {
        val (y, s) = DateTimeHelper.shiftSemester(cur.reportYear, cur.reportSemester, delta)
        _uiState.value = cur.copy(reportYear = y, reportSemester = s)
        loadReportData()
      }
    }
  }

  fun setLeaderboardSortMode(mode: LeaderboardSortMode) {
    _uiState.value = _uiState.value.copy(leaderboardSortMode = mode)
    recomputeReportAndLeaderboard()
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
        var scheduleTableMissing = false
        val schedule = try {
          adminRepository.getWorkSchedule() ?: WorkSchedule.DEFAULT
        } catch (ce: CancellationException) {
          throw ce
        } catch (_: Exception) {
          scheduleTableMissing = true
          WorkSchedule.DEFAULT
        }

        val stats = computeStats(profiles, attendances, pendingLeaves)
        _uiState.value = _uiState.value.copy(
          isLoading = false,
          profiles = profiles,
          attendances = attendances,
          officeLocations = locations,
          workSchedule = schedule,
          isScheduleTableMissing = scheduleTableMissing,
          pendingLeaves = pendingLeaves,
          stats = stats,
        )
        loadReportData(profilesOverride = profiles)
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

  fun loadReportData(profilesOverride: List<Profile>? = null) {
    viewModelScope.launch {
      val state = _uiState.value
      val (startDate, endDate) = state.currentReportRange
      _uiState.value = state.copy(isLoadingReport = true)
      try {
        val profiles = profilesOverride ?: state.profiles.ifEmpty { adminRepository.getAllProfiles() }
        val rangeAttendances = adminRepository.getAttendancesByDateRange(startDate, endDate)
        val rangeLeaves = adminRepository.getLeaveRequestsByDateRange(startDate, endDate)
        _uiState.value = _uiState.value.copy(
          isLoadingReport = false,
          profiles = profiles,
          reportAttendances = rangeAttendances,
          reportLeaves = rangeLeaves,
        )
        recomputeReportAndLeaderboard()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          isLoadingReport = false,
          actionState = UiState.Error(e.toUserMessage("Gagal memuat data rekap periode."), e),
        )
      }
    }
  }

  fun buildExcelBytes(schoolName: String, primaryHexRgb: String): ByteArray {
    val state = _uiState.value
    val profilesById = state.profiles.associateBy { it.id }
    val filteredRecap = filteredRecapRows()
    val allowedUserIds = filteredRecap.map { it.profile.id }.toSet()
    val filteredAttendances = state.reportAttendances.filter { it.userId in allowedUserIds }

    val reportTitle = when (state.reportPeriodType) {
      ReportPeriodType.HARIAN -> "Rekap Absensi Harian"
      ReportPeriodType.BULANAN -> "Rekap Absensi Bulanan"
      ReportPeriodType.SEMESTER -> "Rekap Absensi Per-Semester"
    }

    return ExcelExporter.buildAttendanceWorkbookBytes(
      meta = ExcelReportMetadata(
        schoolName = schoolName,
        reportTitle = reportTitle,
        periodLabel = state.currentReportPeriodLabel,
        generatedAt = DateTimeHelper.formatNowDisplayWib(),
        primaryHexRgb = primaryHexRgb,
      ),
      recapRows = filteredRecap,
      attendances = filteredAttendances,
      profilesById = profilesById,
    )
  }

  fun filteredRecapRows(): List<EmployeeRecapRow> {
    val state = _uiState.value
    val dept = state.selectedDepartmentFilter
    val q = state.searchQuery.trim()
    return state.recapRows.filter { row ->
      val deptOk = dept.isNullOrBlank() || row.profile.department.equals(dept, ignoreCase = true)
      val qOk = q.isBlank() ||
        row.profile.fullName.contains(q, ignoreCase = true) ||
        row.profile.department.contains(q, ignoreCase = true) ||
        (row.profile.nip?.contains(q, ignoreCase = true) == true)
      deptOk && qOk
    }
  }

  fun notifyActionSuccess(message: String) {
    _uiState.value = _uiState.value.copy(actionState = UiState.Success(message))
  }

  fun notifyActionError(message: String) {
    _uiState.value = _uiState.value.copy(actionState = UiState.Error(message))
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

  fun updateEmployeeProfile(
    currentAdminId: String,
    targetUserId: String,
    fullName: String,
    nip: String?,
    department: String,
    role: String,
  ) {
    if (currentAdminId == targetUserId && role != "admin") {
      _uiState.value = _uiState.value.copy(
        actionState = UiState.Error("Anda tidak dapat menurunkan peran admin milik akun sendiri.")
      )
      return
    }
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(actionState = UiState.Loading)
      try {
        adminRepository.updateEmployeeProfile(
          targetUserId = targetUserId,
          fullName = fullName,
          nip = nip,
          department = department,
          role = role,
        )
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Success("Data pegawai berhasil diperbarui.")
        )
        loadAll()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Error(e.toUserMessage("Gagal memperbarui data pegawai."), e)
        )
      }
    }
  }

  fun deleteEmployee(currentAdminId: String, targetUserId: String) {
    if (currentAdminId == targetUserId) {
      _uiState.value = _uiState.value.copy(
        actionState = UiState.Error("Anda tidak dapat menghapus akun admin yang sedang digunakan.")
      )
      return
    }
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(actionState = UiState.Loading)
      try {
        adminRepository.deleteEmployeeProfile(targetUserId)
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Success("Data pegawai berhasil dihapus.")
        )
        loadAll()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Error(e.toUserMessage("Gagal menghapus pegawai."), e)
        )
      }
    }
  }

  fun deleteAttendanceRecord(
    isAdmin: Boolean,
    attendance: Attendance,
    employeeName: String,
  ) {
    if (!isAdmin) {
      _uiState.value = _uiState.value.copy(
        actionState = UiState.Error("Hanya admin yang berhak menghapus riwayat kehadiran.")
      )
      return
    }
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(actionState = UiState.Loading)
      try {
        adminRepository.deleteAttendance(attendance.id, attendance.photoUrl)
        val labelDate = DateTimeHelper.formatShortDate(attendance.date)
        _uiState.value = _uiState.value.copy(
          signedPhotoUrls = _uiState.value.signedPhotoUrls - attendance.id,
          actionState = UiState.Success("Riwayat kehadiran $employeeName ($labelDate) berhasil dihapus."),
        )
        loadAll()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Error(
            e.toUserMessage("Gagal menghapus riwayat kehadiran. Pastikan akun Anda berperan admin."),
            e,
          )
        )
      }
    }
  }

  fun deleteAttendancesForSelectedDate(isAdmin: Boolean) {
    if (!isAdmin) {
      _uiState.value = _uiState.value.copy(
        actionState = UiState.Error("Hanya admin yang berhak menghapus riwayat kehadiran.")
      )
      return
    }
    val targetDate = _uiState.value.selectedDate
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(actionState = UiState.Loading)
      try {
        val count = adminRepository.deleteAttendancesByDate(targetDate)
        val displayDate = DateTimeHelper.formatDisplayDate(targetDate)
        val msg = if (count > 0) {
          "Berhasil menghapus $count riwayat kehadiran pada $displayDate."
        } else {
          "Tidak ada riwayat kehadiran untuk dihapus pada $displayDate."
        }
        _uiState.value = _uiState.value.copy(
          signedPhotoUrls = emptyMap(),
          actionState = UiState.Success(msg),
        )
        loadAll()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Error(
            e.toUserMessage("Gagal menghapus riwayat tanggal tersebut. Pastikan akun Anda berperan admin."),
            e,
          )
        )
      }
    }
  }

  fun deleteAttendancesForCurrentPeriod(isAdmin: Boolean) {
    if (!isAdmin) {
      _uiState.value = _uiState.value.copy(
        actionState = UiState.Error("Hanya admin yang berhak menghapus riwayat kehadiran.")
      )
      return
    }
    val state = _uiState.value
    val (startDate, endDate) = state.currentReportRange
    val periodLabel = state.currentReportPeriodLabel
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(actionState = UiState.Loading)
      try {
        val count = adminRepository.deleteAttendancesByDateRange(startDate, endDate)
        val msg = if (count > 0) {
          "Berhasil menghapus $count riwayat kehadiran untuk periode $periodLabel."
        } else {
          "Tidak ada riwayat kehadiran pada periode $periodLabel."
        }
        _uiState.value = _uiState.value.copy(
          signedPhotoUrls = emptyMap(),
          actionState = UiState.Success(msg),
        )
        loadAll()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Error(
            e.toUserMessage("Gagal menghapus riwayat periode. Pastikan akun Anda berperan admin."),
            e,
          )
        )
      }
    }
  }

  fun deleteAllAttendances(isAdmin: Boolean) {
    if (!isAdmin) {
      _uiState.value = _uiState.value.copy(
        actionState = UiState.Error("Hanya admin yang berhak menghapus seluruh riwayat kehadiran.")
      )
      return
    }
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(actionState = UiState.Loading)
      try {
        val count = adminRepository.deleteAllAttendances()
        val msg = if (count > 0) {
          "Seluruh riwayat kehadiran ($count catatan) berhasil dihapus."
        } else {
          "Riwayat kehadiran sudah kosong."
        }
        _uiState.value = _uiState.value.copy(
          signedPhotoUrls = emptyMap(),
          actionState = UiState.Success(msg),
        )
        loadAll()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Error(
            e.toUserMessage("Gagal menghapus seluruh riwayat kehadiran. Pastikan akun Anda berperan admin."),
            e,
          )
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

  fun saveWorkSchedule(
    clockInOpen: String,
    clockInClose: String,
    workStart: String,
    lateToleranceMinutes: Int,
    workEnd: String,
    clockOutOpen: String,
    clockOutClose: String,
    onScheduleSaved: (WorkSchedule) -> Unit = {},
  ) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(actionState = UiState.Loading)
      try {
        val currentId = _uiState.value.workSchedule.id.takeIf { it.isNotBlank() }
        val saved = adminRepository.saveWorkSchedule(
          existingId = currentId,
          clockInOpen = clockInOpen,
          clockInClose = clockInClose,
          workStart = workStart,
          lateToleranceMinutes = lateToleranceMinutes,
          workEnd = workEnd,
          clockOutOpen = clockOutOpen,
          clockOutClose = clockOutClose,
        )
        _uiState.value = _uiState.value.copy(
          workSchedule = saved,
          isScheduleTableMissing = false,
          actionState = UiState.Success(
            "Jadwal jam kerja disimpan! Batas tepat waktu: ${saved.lateCutoffFormatted} WIB."
          ),
        )
        onScheduleSaved(saved)
        recomputeReportAndLeaderboard()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          actionState = UiState.Error(
            e.toUserMessage("Gagal menyimpan jadwal. Pastikan tabel work_schedules sudah dibuat di Supabase."),
            e,
          )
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

  private fun recomputeReportAndLeaderboard() {
    val state = _uiState.value
    val attendancesByUser = state.reportAttendances.groupBy { it.userId }
    val approvedLeavesByUser = state.reportLeaves
      .filter { LeaveStatus.fromDbValue(it.status) == LeaveStatus.APPROVED }
      .groupBy { it.userId }

    val recapList = state.profiles.map { profile ->
      val userAtt = attendancesByUser[profile.id].orEmpty()
      val userLeaves = approvedLeavesByUser[profile.id].orEmpty()

      var hadirTepat = 0
      var terlambat = 0
      var izinAtt = 0
      var sakitAtt = 0
      val clockInMins = mutableListOf<Int>()

      for (att in userAtt) {
        when (AttendanceStatus.fromDbValue(att.status)) {
          AttendanceStatus.HADIR -> hadirTepat++
          AttendanceStatus.TERLAMBAT -> terlambat++
          AttendanceStatus.IZIN -> izinAtt++
          AttendanceStatus.SAKIT -> sakitAtt++
        }
        DateTimeHelper.clockInMinutesWib(att.clockInTime)?.let { clockInMins.add(it) }
      }

      val izinApproved = userLeaves.count { LeaveType.fromDbValue(it.leaveType) == LeaveType.IZIN }
      val sakitApproved = userLeaves.count { LeaveType.fromDbValue(it.leaveType) == LeaveType.SAKIT }
      val cutiApproved = userLeaves.count { LeaveType.fromDbValue(it.leaveType) == LeaveType.CUTI }

      val finalIzin = maxOf(izinAtt, izinApproved)
      val finalSakit = maxOf(sakitAtt, sakitApproved)
      val totalHadir = hadirTepat + terlambat
      val denom = totalHadir + finalIzin + finalSakit + cutiApproved
      val rate = if (denom > 0) (totalHadir.toDouble() / denom.toDouble()) * 100.0 else 0.0
      val avgClockIn = if (clockInMins.isNotEmpty()) clockInMins.average() else null

      EmployeeRecapRow(
        profile = profile,
        totalHadirTepat = hadirTepat,
        totalTerlambat = terlambat,
        totalIzin = finalIzin,
        totalSakit = finalSakit,
        totalCuti = cutiApproved,
        averageClockInMinutes = avgClockIn,
        attendanceRatePercent = rate,
        totalHariHadir = totalHadir,
      )
    }

    val deptFilter = state.selectedDepartmentFilter
    val cutoffAnchor = (state.workSchedule.lateCutoffMinutes + 15).toDouble()
    val leaderboardBase = recapList
      .filter { deptFilter.isNullOrBlank() || it.profile.department.equals(deptFilter, ignoreCase = true) }
      .map { row ->
        // Composite discipline score: rewards attendance, on-time arrivals, early clock-in, fewer leaves
        val earlyBonus = row.averageClockInMinutes?.let { avgMin ->
          ((cutoffAnchor - avgMin) * 0.4).coerceIn(-15.0, 30.0)
        } ?: 0.0
        val score = (row.totalHadirTepat * 10.0) +
          (row.totalTerlambat * 5.0) +
          earlyBonus -
          (row.totalIzinGabungan * 3.0)
        EmployeeLeaderboardEntry(
          rank = 0,
          profile = row.profile,
          totalHadirTepat = row.totalHadirTepat,
          totalTerlambat = row.totalTerlambat,
          totalHadir = row.totalHariHadir,
          totalIzinDanCuti = row.totalIzinGabungan,
          averageClockInMinutes = row.averageClockInMinutes,
          disciplineScore = score,
        )
      }

    val sorted = when (state.leaderboardSortMode) {
      LeaderboardSortMode.SKOR -> leaderboardBase.sortedWith(
        compareByDescending<EmployeeLeaderboardEntry> { it.disciplineScore }
          .thenByDescending { it.totalHadir }
          .thenBy { it.averageClockInMinutes ?: Double.MAX_VALUE }
      )
      LeaderboardSortMode.KEHADIRAN -> leaderboardBase.sortedWith(
        compareByDescending<EmployeeLeaderboardEntry> { it.totalHadir }
          .thenByDescending { it.totalHadirTepat }
          .thenBy { it.averageClockInMinutes ?: Double.MAX_VALUE }
      )
      LeaderboardSortMode.JAM_MASUK -> leaderboardBase.sortedWith(
        compareBy<EmployeeLeaderboardEntry> { it.averageClockInMinutes ?: Double.MAX_VALUE }
          .thenByDescending { it.totalHadir }
      )
      LeaderboardSortMode.IZIN -> leaderboardBase.sortedWith(
        compareBy<EmployeeLeaderboardEntry> { it.totalIzinDanCuti }
          .thenByDescending { it.totalHadir }
          .thenBy { it.averageClockInMinutes ?: Double.MAX_VALUE }
      )
    }.mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }

    _uiState.value = state.copy(
      recapRows = recapList,
      leaderboardEntries = sorted,
    )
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
