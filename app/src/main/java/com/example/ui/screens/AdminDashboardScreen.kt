package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AppThemeMode
import com.example.data.model.Attendance
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyAttendanceFilter
import com.example.data.model.EmployeeRecapRow
import com.example.data.model.LeaderboardSortMode
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.LeaveType
import com.example.data.model.Profile
import com.example.data.model.ReportPeriodType
import com.example.data.model.RoleFilter
import com.example.ui.components.AttendanceStatusBadge
import com.example.ui.components.BannerTone
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.SummaryStatCard
import com.example.ui.components.ThemeModeToggleButton
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.util.DateTimeHelper
import com.example.util.LocationHelper
import com.example.util.UiState
import com.example.viewmodel.AdminSection
import com.example.viewmodel.AdminUiState

@Composable
fun AdminDashboardScreen(
  isAdmin: Boolean,
  currentAdminId: String?,
  uiState: AdminUiState,
  filteredRecapRows: List<EmployeeRecapRow>,
  onSelectSection: (AdminSection) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onDailyStatusFilterChange: (DailyAttendanceFilter) -> Unit,
  onDepartmentFilterChange: (String?) -> Unit,
  onEmployeeRoleFilterChange: (RoleFilter) -> Unit,
  onSelectReportPeriodType: (ReportPeriodType) -> Unit,
  onShiftReportPeriod: (Int) -> Unit,
  onSelectLeaderboardSortMode: (LeaderboardSortMode) -> Unit,
  onBuildExcelBytes: (schoolName: String, primaryHexRgb: String) -> ByteArray,
  onExportSuccess: (String) -> Unit,
  onExportError: (String) -> Unit,
  onOpenNotificationSettings: () -> Unit,
  onOpenAppearanceSettings: () -> Unit,
  onSetThemeMode: (AppThemeMode) -> Unit,
  onRefresh: () -> Unit,
  onShiftDate: (Int) -> Unit,
  onUpdateRole: (targetUserId: String, newRole: String) -> Unit,
  onEditEmployee: (targetUserId: String, fullName: String, nip: String?, department: String, role: String) -> Unit,
  onDeleteEmployee: (targetUserId: String) -> Unit,
  onSaveSchedule: (
    clockInOpen: String,
    clockInClose: String,
    workStart: String,
    lateToleranceMinutes: Int,
    workEnd: String,
    clockOutOpen: String,
    clockOutClose: String,
  ) -> Unit,
  onSaveLocation: (existingId: String?, name: String, lat: String, lng: String, radius: String, isActive: Boolean) -> Unit,
  onDeleteLocation: (locationId: String) -> Unit,
  onReviewLeave: (requestId: String, newStatus: LeaveStatus) -> Unit,
  onRequestPhotoUrl: (attendanceId: String, storedPath: String?) -> Unit,
  onDeleteAttendance: (attendance: Attendance, employeeName: String) -> Unit,
  onDeleteAttendancesForDate: () -> Unit,
  onDeleteAttendancesForPeriod: () -> Unit,
  onDeleteAllAttendances: () -> Unit,
  onCaptureCurrentGps: suspend (LocationHelper) -> Result<Pair<Double, Double>>,
  onClearActionState: () -> Unit,
) {
  if (!isAdmin) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      EmptyStateView(
        icon = Icons.Outlined.AdminPanelSettings,
        title = "Akses Khusus Admin",
        description = "Halaman ini hanya dapat diakses oleh akun dengan peran Administrator sekolah.",
      )
    }
    return
  }

  val profilesById = remember(uiState.profiles) { uiState.profiles.associateBy { it.id } }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp)
        .statusBarsPadding(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Dashboard Admin",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Rekap Excel, leaderboard, kelola pegawai & tema aplikasi",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            ThemeModeToggleButton(
              onSetThemeMode = onSetThemeMode,
              testTag = "admin_theme_toggle_button",
            )
            IconButton(
              onClick = onOpenNotificationSettings,
              modifier = Modifier.testTag("admin_notifications_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.NotificationsActive,
                contentDescription = "Atur notifikasi pengingat absen",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = onOpenAppearanceSettings,
              modifier = Modifier.testTag("admin_appearance_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Palette,
                contentDescription = "Atur tema, warna & font",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = {
                onClearActionState()
                onRefresh()
              },
              modifier = Modifier.testTag("admin_refresh_button"),
            ) {
              if (uiState.isLoading) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
              } else {
                Icon(
                  imageVector = Icons.Outlined.Refresh,
                  contentDescription = "Muat ulang data admin",
                )
              }
            }
          }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(AdminSection.entries) { section ->
            FilterChip(
              selected = uiState.selectedSection == section,
              onClick = { onSelectSection(section) },
              label = { Text(section.label) },
              modifier = Modifier.testTag("admin_tab_${section.name.lowercase()}"),
            )
          }
        }

        AnimatedVisibility(visible = !uiState.errorMessage.isNullOrBlank()) {
          InlineStatusBanner(message = uiState.errorMessage.orEmpty(), tone = BannerTone.ERROR)
        }

        when (val action = uiState.actionState) {
          is UiState.Success -> InlineStatusBanner(message = action.data, tone = BannerTone.SUCCESS)
          is UiState.Error -> InlineStatusBanner(message = action.message, tone = BannerTone.ERROR)
          else -> Unit
        }
      }

      when (uiState.selectedSection) {
        AdminSection.RINGKASAN -> AdminOverviewContent(
          uiState = uiState,
          profilesById = profilesById,
          onOpenSection = onSelectSection,
          onReviewLeave = onReviewLeave,
        )
        AdminSection.KEHADIRAN -> AdminDailyAttendanceContent(
          uiState = uiState,
          isAdmin = isAdmin,
          onShiftDate = onShiftDate,
          onSearchQueryChange = onSearchQueryChange,
          onStatusFilterChange = onDailyStatusFilterChange,
          onDepartmentFilterChange = onDepartmentFilterChange,
          onRequestPhotoUrl = onRequestPhotoUrl,
          onDeleteAttendance = onDeleteAttendance,
          onDeleteAttendancesForDate = onDeleteAttendancesForDate,
          onDeleteAllAttendances = onDeleteAllAttendances,
        )
        AdminSection.REKAP -> AdminRecapTabContent(
          uiState = uiState,
          isAdmin = isAdmin,
          recapRows = filteredRecapRows,
          onSelectPeriodType = onSelectReportPeriodType,
          onShiftPeriod = onShiftReportPeriod,
          onSelectDepartment = onDepartmentFilterChange,
          onBuildExcelBytes = onBuildExcelBytes,
          onExportSuccess = onExportSuccess,
          onExportError = onExportError,
          onDeletePeriodAttendances = onDeleteAttendancesForPeriod,
        )
        AdminSection.RANKING -> AdminLeaderboardTabContent(
          uiState = uiState,
          onSelectPeriodType = onSelectReportPeriodType,
          onShiftPeriod = onShiftReportPeriod,
          onSelectDepartment = onDepartmentFilterChange,
          onSelectSortMode = onSelectLeaderboardSortMode,
        )
        AdminSection.PEGAWAI -> AdminEmployeesTabContent(
          currentAdminId = currentAdminId,
          profiles = uiState.profiles,
          searchQuery = uiState.searchQuery,
          roleFilter = uiState.employeeRoleFilter,
          availableDepartments = uiState.availableDepartments,
          selectedDepartmentFilter = uiState.selectedDepartmentFilter,
          onSearchQueryChange = onSearchQueryChange,
          onRoleFilterChange = onEmployeeRoleFilterChange,
          onDepartmentFilterChange = onDepartmentFilterChange,
          onUpdateRole = onUpdateRole,
          onEditEmployee = onEditEmployee,
          onDeleteEmployee = onDeleteEmployee,
        )
        AdminSection.JADWAL -> AdminScheduleTabContent(
          schedule = uiState.workSchedule,
          isTableMissing = uiState.isScheduleTableMissing,
          isSaving = uiState.actionState is UiState.Loading,
          onSaveSchedule = onSaveSchedule,
        )
        AdminSection.LOKASI -> AdminLocationsTabContent(
          locations = uiState.officeLocations,
          onSaveLocation = onSaveLocation,
          onDeleteLocation = onDeleteLocation,
          onCaptureCurrentGps = onCaptureCurrentGps,
        )
      }
    }
  }
}

@Composable
private fun AdminOverviewContent(
  uiState: AdminUiState,
  profilesById: Map<String, Profile>,
  onOpenSection: (AdminSection) -> Unit,
  onReviewLeave: (String, LeaveStatus) -> Unit,
) {
  val stats = uiState.stats
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SectionHeader(
        title = "Statistik Kehadiran",
        subtitle = DateTimeHelper.formatDisplayDate(uiState.selectedDate),
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SummaryStatCard(
          label = "Total Pegawai",
          value = stats.totalPegawai,
          icon = Icons.Outlined.Group,
          accentColor = MaterialTheme.colorScheme.primary,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.weight(1f),
        )
        SummaryStatCard(
          label = "Hadir Tepat",
          value = stats.hadirHariIni,
          icon = Icons.Outlined.CheckCircle,
          accentColor = StatusSuccess,
          containerColor = StatusSuccessContainer,
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SummaryStatCard(
          label = "Terlambat",
          value = stats.terlambatHariIni,
          icon = Icons.Outlined.Schedule,
          accentColor = StatusWarning,
          containerColor = StatusWarningContainer,
          modifier = Modifier.weight(1f),
        )
        SummaryStatCard(
          label = "Belum Absen",
          value = stats.belumAbsenHariIni,
          icon = Icons.Outlined.HourglassEmpty,
          accentColor = StatusError,
          containerColor = StatusErrorContainer,
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SummaryStatCard(
          label = "Wajah Terdaftar",
          value = stats.wajahTerdaftar,
          icon = Icons.Outlined.Face,
          accentColor = StatusInfo,
          containerColor = StatusInfoContainer,
          modifier = Modifier.weight(1f),
        )
        SummaryStatCard(
          label = "Izin Menunggu",
          value = stats.pengajuanPending,
          icon = Icons.Outlined.EventNote,
          accentColor = StatusWarning,
          containerColor = StatusWarningContainer,
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      SectionHeader(
        title = "Pengajuan Izin Menunggu (${uiState.pendingLeaves.size})",
        trailing = {
          OutlinedButton(
            onClick = { onOpenSection(AdminSection.KEHADIRAN) },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp),
          ) {
            Text("Lihat Absensi")
          }
        },
      )
    }

    if (uiState.pendingLeaves.isEmpty()) {
      item {
        EmptyStateView(
          icon = Icons.Outlined.CheckCircle,
          title = "Tidak Ada Pengajuan Pending",
          description = "Semua permohonan izin, sakit, dan cuti telah diproses.",
        )
      }
    } else {
      items(uiState.pendingLeaves, key = { it.id }) { leave ->
        PendingLeaveApprovalCard(
          leave = leave,
          employeeName = profilesById[leave.userId]?.fullName ?: "Pegawai",
          onApprove = { onReviewLeave(leave.id, LeaveStatus.APPROVED) },
          onReject = { onReviewLeave(leave.id, LeaveStatus.REJECTED) },
        )
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun PendingLeaveApprovalCard(
  leave: LeaveRequest,
  employeeName: String,
  onApprove: () -> Unit,
  onReject: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = employeeName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        StatusPill(
          label = LeaveType.fromDbValue(leave.leaveType).label,
          background = StatusInfoContainer,
          foreground = StatusInfo,
        )
      }
      Text(
        text = "${DateTimeHelper.formatDisplayDate(leave.startDate)} — ${DateTimeHelper.formatDisplayDate(leave.endDate)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = leave.reason,
        style = MaterialTheme.typography.bodyMedium,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onApprove,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("admin_approve_leave_${leave.id}"),
        ) {
          Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Setujui")
        }
        OutlinedButton(
          onClick = onReject,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("admin_reject_leave_${leave.id}"),
        ) {
          Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Tolak")
        }
      }
    }
  }
}

@Composable
private fun AdminDailyAttendanceContent(
  uiState: AdminUiState,
  isAdmin: Boolean,
  onShiftDate: (Int) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onStatusFilterChange: (DailyAttendanceFilter) -> Unit,
  onDepartmentFilterChange: (String?) -> Unit,
  onRequestPhotoUrl: (String, String?) -> Unit,
  onDeleteAttendance: (Attendance, String) -> Unit,
  onDeleteAttendancesForDate: () -> Unit,
  onDeleteAllAttendances: () -> Unit,
) {
  var pendingSingleDelete by remember { mutableStateOf<Pair<Attendance, String>?>(null) }
  var showBulkDeleteOptions by remember { mutableStateOf(false) }
  var showConfirmDeleteDate by remember { mutableStateOf(false) }
  var showConfirmDeleteAll by remember { mutableStateOf(false) }
  var deleteAllConfirmText by remember { mutableStateOf("") }

  pendingSingleDelete?.let { (att, empName) ->
    AlertDialog(
      onDismissRequest = { pendingSingleDelete = null },
      title = { Text("Hapus Riwayat Kehadiran?") },
      text = {
        Text(
          "Hapus catatan kehadiran $empName pada ${DateTimeHelper.formatDisplayDate(att.date)} " +
            "(Masuk: ${DateTimeHelper.formatDisplayTime(att.clockInTime)}, " +
            "Pulang: ${DateTimeHelper.formatDisplayTime(att.clockOutTime)})?\n\n" +
            "Data dan foto bukti tidak dapat dikembalikan.",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteAttendance(att, empName)
            pendingSingleDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("admin_confirm_delete_single_attendance"),
        ) { Text("Hapus") }
      },
      dismissButton = {
        TextButton(onClick = { pendingSingleDelete = null }) { Text("Batal") }
      },
    )
  }

  if (showBulkDeleteOptions) {
    AlertDialog(
      onDismissRequest = { showBulkDeleteOptions = false },
      title = { Text("Hapus Massal Riwayat Kehadiran") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Pilih cakupan penghapusan data kehadiran (khusus Admin):",
            style = MaterialTheme.typography.bodyMedium,
          )
          OutlinedButton(
            onClick = {
              showBulkDeleteOptions = false
              showConfirmDeleteDate = true
            },
            enabled = uiState.attendances.isNotEmpty(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("admin_bulk_delete_date_option"),
          ) {
            Text("Tanggal Ini (${uiState.attendances.size} catatan)")
          }
          Button(
            onClick = {
              showBulkDeleteOptions = false
              deleteAllConfirmText = ""
              showConfirmDeleteAll = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("admin_bulk_delete_all_option"),
          ) {
            Text("Hapus Seluruh Riwayat (Semua Tanggal)")
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { showBulkDeleteOptions = false }) { Text("Batal") }
      },
    )
  }

  if (showConfirmDeleteDate) {
    AlertDialog(
      onDismissRequest = { showConfirmDeleteDate = false },
      title = { Text("Hapus Semua pada Tanggal Ini?") },
      text = {
        Text(
          "Sebanyak ${uiState.attendances.size} riwayat kehadiran pada ${DateTimeHelper.formatDisplayDate(uiState.selectedDate)} " +
            "beserta foto buktinya akan dihapus permanen."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showConfirmDeleteDate = false
            onDeleteAttendancesForDate()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("admin_confirm_delete_date_button"),
        ) { Text("Ya, Hapus Tanggal Ini") }
      },
      dismissButton = {
        TextButton(onClick = { showConfirmDeleteDate = false }) { Text("Batal") }
      },
    )
  }

  if (showConfirmDeleteAll) {
    val canProceed = deleteAllConfirmText.trim().equals("HAPUS", ignoreCase = true)
    AlertDialog(
      onDismissRequest = { showConfirmDeleteAll = false },
      title = { Text("Hapus SELURUH Riwayat?") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Tindakan ini akan menghapus SEMUA riwayat kehadiran dari seluruh pegawai dan semua tanggal secara permanen. Ketik HAPUS untuk melanjutkan.",
            style = MaterialTheme.typography.bodyMedium,
          )
          OutlinedTextField(
            value = deleteAllConfirmText,
            onValueChange = { deleteAllConfirmText = it },
            label = { Text("Ketik HAPUS") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_delete_all_confirm_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showConfirmDeleteAll = false
            onDeleteAllAttendances()
          },
          enabled = canProceed,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("admin_confirm_delete_all_button"),
        ) { Text("Hapus Semua") }
      },
      dismissButton = {
        TextButton(onClick = { showConfirmDeleteAll = false }) { Text("Batal") }
      },
    )
  }

  val attendanceByUser = remember(uiState.attendances) {
    uiState.attendances.associateBy { it.userId }
  }

  val filteredProfiles = remember(
    uiState.profiles,
    attendanceByUser,
    uiState.searchQuery,
    uiState.dailyStatusFilter,
    uiState.selectedDepartmentFilter,
  ) {
    val q = uiState.searchQuery.trim()
    uiState.profiles.filter { profile ->
      val record = attendanceByUser[profile.id]
      val statusOk = when (uiState.dailyStatusFilter) {
        DailyAttendanceFilter.SEMUA -> true
        DailyAttendanceFilter.HADIR -> record != null && AttendanceStatus.fromDbValue(record.status) == AttendanceStatus.HADIR
        DailyAttendanceFilter.TERLAMBAT -> record != null && AttendanceStatus.fromDbValue(record.status) == AttendanceStatus.TERLAMBAT
        DailyAttendanceFilter.IZIN -> record != null && (
          AttendanceStatus.fromDbValue(record.status) == AttendanceStatus.IZIN ||
            AttendanceStatus.fromDbValue(record.status) == AttendanceStatus.SAKIT
          )
        DailyAttendanceFilter.BELUM_ABSEN -> record == null
      }
      val deptOk = uiState.selectedDepartmentFilter.isNullOrBlank() ||
        profile.department.equals(uiState.selectedDepartmentFilter, ignoreCase = true)
      val qOk = q.isBlank() ||
        profile.fullName.contains(q, ignoreCase = true) ||
        profile.department.contains(q, ignoreCase = true) ||
        (profile.nip?.contains(q, ignoreCase = true) == true)
      statusOk && deptOk && qOk
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(16.dp),
      tonalElevation = 1.dp,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 4.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = { onShiftDate(-1) },
          modifier = Modifier.testTag("admin_prev_day_button"),
        ) {
          Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Hari sebelumnya")
        }
        Text(
          text = DateTimeHelper.formatDisplayDate(uiState.selectedDate),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        IconButton(
          onClick = { onShiftDate(1) },
          modifier = Modifier.testTag("admin_next_day_button"),
        ) {
          Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Hari berikutnya")
        }
      }
    }

    OutlinedTextField(
      value = uiState.searchQuery,
      onValueChange = onSearchQueryChange,
      label = { Text("Cari nama, NIP, atau unit...") },
      leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 6.dp)
        .testTag("admin_daily_search_input"),
    )

    LazyRow(
      contentPadding = PaddingValues(horizontal = 20.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(DailyAttendanceFilter.entries) { filter ->
        FilterChip(
          selected = uiState.dailyStatusFilter == filter,
          onClick = { onStatusFilterChange(filter) },
          label = { Text(filter.label) },
          modifier = Modifier.testTag("admin_daily_filter_${filter.name.lowercase()}"),
        )
      }
    }

    if (uiState.availableDepartments.isNotEmpty()) {
      Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
        DepartmentFilterRow(
          departments = uiState.availableDepartments,
          selectedDepartment = uiState.selectedDepartmentFilter,
          onSelect = onDepartmentFilterChange,
        )
      }
    }

    if (isAdmin) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${uiState.attendances.size} catatan pada tanggal ini",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = { showBulkDeleteOptions = true },
          enabled = uiState.actionState !is UiState.Loading,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
          modifier = Modifier
            .height(48.dp)
            .testTag("admin_bulk_delete_attendance_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.DeleteSweep,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Hapus Riwayat")
        }
      }
    }

    if (filteredProfiles.isEmpty()) {
      EmptyStateView(
        icon = Icons.Outlined.Group,
        title = "Tidak Ada Data Cocok",
        description = "Tidak ditemukan catatan kehadiran sesuai filter atau pencarian Anda.",
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filteredProfiles, key = { it.id }) { profile ->
          val record = attendanceByUser[profile.id]
          AdminEmployeeAttendanceRow(
            profile = profile,
            attendance = record,
            isAdmin = isAdmin,
            signedPhotoUrl = record?.let { uiState.signedPhotoUrls[it.id] },
            onRequestPhotoUrl = {
              if (record != null) onRequestPhotoUrl(record.id, record.photoUrl)
            },
            onDeleteClick = {
              if (record != null) {
                pendingSingleDelete = record to profile.fullName.ifBlank { "Pegawai" }
              }
            },
          )
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
      }
    }
  }
}

@Composable
private fun AdminEmployeeAttendanceRow(
  profile: Profile,
  attendance: Attendance?,
  isAdmin: Boolean,
  signedPhotoUrl: String?,
  onRequestPhotoUrl: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }

  LaunchedEffect(expanded) {
    if (expanded && attendance?.photoUrl != null) {
      onRequestPhotoUrl()
    }
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = attendance != null) { expanded = !expanded },
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = profile.fullName.ifBlank { "Tanpa Nama" },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "${profile.department}${profile.nip?.takeIf { it.isNotBlank() }?.let { " • NIP $it" }.orEmpty()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (attendance != null) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            AttendanceStatusBadge(status = AttendanceStatus.fromDbValue(attendance.status))
            if (isAdmin) {
              IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("admin_delete_attendance_${attendance.id}"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.DeleteOutline,
                  contentDescription = "Hapus riwayat kehadiran ${profile.fullName}",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        } else {
          StatusPill(
            label = "Belum Absen",
            background = StatusErrorContainer,
            foreground = StatusError,
          )
        }
      }

      if (attendance != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Masuk: ${DateTimeHelper.formatDisplayTime(attendance.clockInTime)}",
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            text = "Pulang: ${DateTimeHelper.formatDisplayTime(attendance.clockOutTime)}",
            style = MaterialTheme.typography.bodySmall,
          )
          attendance.similarityScore?.let { score ->
            val pct = (score * 100.0).coerceIn(0.0, 100.0).toInt()
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(text = "$pct%", style = MaterialTheme.typography.bodySmall)
            }
          }
        }

        if (expanded && !attendance.photoUrl.isNullOrBlank()) {
          if (signedPhotoUrl != null) {
            AsyncImage(
              model = signedPhotoUrl,
              contentDescription = "Foto bukti absensi ${profile.fullName}",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(12.dp)),
            )
          } else {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(80.dp),
              contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp)) }
          }
        }
      }
    }
  }
}
