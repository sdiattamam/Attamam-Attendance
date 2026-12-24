package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AppearanceSettingsScreen
import com.example.ui.screens.CameraAttendanceScreen
import com.example.ui.screens.CameraMode
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaveRequestScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RegisterEnrollmentScreen
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.AttendanceViewModel
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.HistoryViewModel
import com.example.viewmodel.LeaveViewModel
import com.example.viewmodel.ProfileViewModel
import com.example.viewmodel.ReminderViewModel
import com.example.viewmodel.ThemeViewModel
import kotlinx.serialization.Serializable

@Serializable data object RouteLogin
@Serializable data object RouteRegister
@Serializable data object RouteHome
@Serializable data class RouteCamera(val mode: String)
@Serializable data object RouteHistory
@Serializable data object RouteLeave
@Serializable data object RouteAdmin
@Serializable data object RouteProfile
@Serializable data object RouteAppearance
@Serializable data object RouteNotifications

private data class BottomNavTab(
  val route: Any,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val employeeTabs = listOf(
  BottomNavTab(RouteHome, "Beranda", Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
  BottomNavTab(RouteHistory, "Riwayat", Icons.Filled.History, Icons.Outlined.History, "nav_tab_history"),
  BottomNavTab(RouteLeave, "Izin", Icons.Filled.EventNote, Icons.Outlined.EventNote, "nav_tab_leave"),
  BottomNavTab(RouteProfile, "Profil", Icons.Filled.Person, Icons.Outlined.Person, "nav_tab_profile"),
)

private val adminTabs = listOf(
  BottomNavTab(RouteHome, "Beranda", Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
  BottomNavTab(RouteHistory, "Riwayat", Icons.Filled.History, Icons.Outlined.History, "nav_tab_history"),
  BottomNavTab(RouteLeave, "Izin", Icons.Filled.EventNote, Icons.Outlined.EventNote, "nav_tab_leave"),
  BottomNavTab(RouteAdmin, "Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_tab_admin"),
  BottomNavTab(RouteProfile, "Profil", Icons.Filled.Person, Icons.Outlined.Person, "nav_tab_profile"),
)

@Composable
fun AttamamAppRoot(
  themeViewModel: ThemeViewModel = viewModel(),
  authViewModel: AuthViewModel = viewModel(),
  attendanceViewModel: AttendanceViewModel = viewModel(),
  historyViewModel: HistoryViewModel = viewModel(),
  leaveViewModel: LeaveViewModel = viewModel(),
  profileViewModel: ProfileViewModel = viewModel(),
  adminViewModel: AdminViewModel = viewModel(),
  reminderViewModel: ReminderViewModel = viewModel(),
) {
  val navController = rememberNavController()
  val appearance by themeViewModel.appearance.collectAsStateWithLifecycle()
  val reminderConfig by reminderViewModel.config.collectAsStateWithLifecycle()
  val authState by authViewModel.uiState.collectAsStateWithLifecycle()
  val attendanceState by attendanceViewModel.uiState.collectAsStateWithLifecycle()
  val historyState by historyViewModel.uiState.collectAsStateWithLifecycle()
  val leaveState by leaveViewModel.uiState.collectAsStateWithLifecycle()
  val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
  val adminState by adminViewModel.uiState.collectAsStateWithLifecycle()

  val isAdmin = authState.profile?.isAdmin == true
  val activeTabs = if (isAdmin) adminTabs else employeeTabs

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  val showBottomBar = authState.isAuthenticated &&
    currentDestination != null &&
    (
      currentDestination.hasRoute<RouteHome>() ||
        currentDestination.hasRoute<RouteHistory>() ||
        currentDestination.hasRoute<RouteLeave>() ||
        currentDestination.hasRoute<RouteAdmin>() ||
        currentDestination.hasRoute<RouteProfile>()
      )

  LaunchedEffect(authState.isAuthenticated, authState.userId, isAdmin) {
    if (authState.isAuthenticated && authState.userId != null) {
      val uid = authState.userId!!
      attendanceViewModel.loadDashboard(uid)
      historyViewModel.loadHistory(uid)
      profileViewModel.loadProfile(uid)
      leaveViewModel.loadRequests(uid, isAdmin = isAdmin)
      if (isAdmin) {
        adminViewModel.loadAll()
      }
    }
  }

  LaunchedEffect(profileState.updateState) {
    if (profileState.updateState is com.example.util.UiState.Success) {
      authViewModel.refreshProfile()
    }
  }

  LaunchedEffect(adminState.workSchedule) {
    val sched = adminState.workSchedule
    if (sched.id.isNotBlank() || sched.updatedAt != null) {
      attendanceViewModel.applyWorkSchedule(sched)
    }
  }

  LaunchedEffect(adminState.actionState) {
    if (adminState.actionState is com.example.util.UiState.Success) {
      authState.userId?.let { uid ->
        attendanceViewModel.loadDashboard(uid)
        historyViewModel.loadHistory(uid)
        leaveViewModel.loadRequests(uid, isAdmin = isAdmin)
      }
    }
  }

  LaunchedEffect(
    reminderConfig,
    attendanceState.workSchedule,
    attendanceState.todayAttendance,
    appearance.schoolName,
  ) {
    reminderViewModel.syncSchedule(
      schedule = attendanceState.workSchedule,
      schoolName = appearance.schoolName,
      hasClockedInToday = attendanceState.todayAttendance?.clockInTime != null,
      hasClockedOutToday = attendanceState.todayAttendance?.clockOutTime != null,
    )
  }

  LaunchedEffect(authState.isInitializing, authState.isAuthenticated, currentDestination) {
    if (authState.isInitializing) return@LaunchedEffect
    if (authState.isAuthenticated) {
      val onAuthScreen = currentDestination?.hasRoute<RouteLogin>() == true
      if (onAuthScreen) {
        navController.navigate(RouteHome) {
          popUpTo(RouteLogin) { inclusive = true }
          launchSingleTop = true
        }
      }
    } else {
      val onPublicScreen =
        currentDestination?.hasRoute<RouteLogin>() == true ||
          currentDestination?.hasRoute<RouteRegister>() == true
      if (!onPublicScreen && currentDestination != null) {
        navController.navigate(RouteLogin) {
          popUpTo(0) { inclusive = true }
          launchSingleTop = true
        }
      }
    }
  }

  if (authState.isInitializing) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator()
    }
    return
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    bottomBar = {
      if (showBottomBar) {
        NavigationBar(
          windowInsets = WindowInsets.navigationBars,
        ) {
          activeTabs.forEach { tab ->
            val selected = when (tab.route) {
              RouteHome -> currentDestination?.hasRoute<RouteHome>() == true
              RouteHistory -> currentDestination?.hasRoute<RouteHistory>() == true
              RouteLeave -> currentDestination?.hasRoute<RouteLeave>() == true
              RouteAdmin -> currentDestination?.hasRoute<RouteAdmin>() == true
              RouteProfile -> currentDestination?.hasRoute<RouteProfile>() == true
              else -> false
            }
            NavigationBarItem(
              selected = selected,
              onClick = {
                navController.navigate(tab.route) {
                  popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                  }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = {
                Icon(
                  imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                  contentDescription = tab.label,
                )
              },
              label = { Text(tab.label) },
              modifier = Modifier.testTag(tab.testTag),
            )
          }
        }
      }
    },
  ) { innerPadding ->
    NavHost(
      navController = navController,
      startDestination = if (authState.isAuthenticated) RouteHome else RouteLogin,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      composable<RouteLogin> {
        LoginScreen(
          uiState = authState,
          onSignIn = { email, password -> authViewModel.signIn(email, password) },
          onNavigateToRegister = { navController.navigate(RouteRegister) },
          onTestConnection = { authViewModel.testServerConnection() },
          onClearMessage = { authViewModel.clearAuthActionState() },
        )
      }

      composable<RouteRegister> {
        RegisterEnrollmentScreen(
          uiState = authState,
          onRegister = { email, password, fullName, nip, dept ->
            authViewModel.signUp(email, password, fullName, nip, dept)
          },
          onOpenFaceEnrollment = {
            navController.navigate(RouteCamera(mode = CameraMode.ENROLL.routeArg))
          },
          onBack = {
            if (authState.isAuthenticated) {
              navController.navigate(RouteHome) {
                popUpTo(0) { inclusive = true }
              }
            } else {
              navController.popBackStack()
            }
          },
          onClearMessage = { authViewModel.clearAuthActionState() },
        )
      }

      composable<RouteHome> {
        HomeScreen(
          profile = authState.profile,
          userEmail = authState.userEmail,
          uiState = attendanceState,
          reminderConfig = reminderConfig,
          onRefresh = {
            authState.userId?.let { uid ->
              attendanceViewModel.loadDashboard(uid)
              authViewModel.refreshProfile()
            }
          },
          onClockInClick = {
            navController.navigate(RouteCamera(mode = CameraMode.CLOCK_IN.routeArg))
          },
          onClockOutClick = {
            navController.navigate(RouteCamera(mode = CameraMode.CLOCK_OUT.routeArg))
          },
          onEnrollFaceClick = {
            navController.navigate(RouteCamera(mode = CameraMode.ENROLL.routeArg))
          },
          onNavigateHistory = {
            navController.navigate(RouteHistory) {
              popUpTo(navController.graph.findStartDestination().id) { saveState = true }
              launchSingleTop = true
              restoreState = true
            }
          },
          onNavigateLeave = {
            navController.navigate(RouteLeave) {
              popUpTo(navController.graph.findStartDestination().id) { saveState = true }
              launchSingleTop = true
              restoreState = true
            }
          },
          onToggleReminders = { enabled ->
            reminderViewModel.setRemindersEnabled(enabled)
          },
          onDismissNotificationBanner = {
            reminderViewModel.dismissHomeBanner()
          },
          onSetThemeMode = { mode ->
            themeViewModel.setThemeMode(mode)
          },
        )
      }

      composable<RouteCamera> { backStackEntry ->
        val route = backStackEntry.toRoute<RouteCamera>()
        val mode = CameraMode.fromRouteArg(route.mode)
        CameraAttendanceScreen(
          mode = mode,
          userId = authState.userId,
          profile = authState.profile,
          attendanceUiState = attendanceState,
          profileUiState = profileState,
          onSubmitClockIn = { probeEmbedding, photoBytes, locationHelper ->
            val uid = authState.userId ?: return@CameraAttendanceScreen
            attendanceViewModel.submitClockInWithFace(
              userId = uid,
              referenceEmbeddingJson = authState.profile?.faceEmbedding,
              probeEmbedding = probeEmbedding,
              locationHelper = locationHelper,
              photoBytes = photoBytes,
            )
          },
          onSubmitClockOut = { probeEmbedding, locationHelper ->
            val uid = authState.userId ?: return@CameraAttendanceScreen
            attendanceViewModel.submitClockOutWithFace(
              userId = uid,
              referenceEmbeddingJson = authState.profile?.faceEmbedding,
              probeEmbedding = probeEmbedding,
              locationHelper = locationHelper,
            )
          },
          onSubmitEnrollment = { embedding, avatarBytes ->
            val uid = authState.userId ?: return@CameraAttendanceScreen
            profileViewModel.enrollFace(uid, embedding, avatarBytes)
          },
          onVerifyLocation = { helper -> attendanceViewModel.verifyCurrentLocation(helper) },
          onClearStates = {
            attendanceViewModel.clearSubmitState()
            profileViewModel.clearEnrollmentState()
          },
          onSuccessDone = {
            authViewModel.refreshProfile()
            authState.userId?.let { uid ->
              attendanceViewModel.loadDashboard(uid)
              historyViewModel.loadHistory(uid)
              profileViewModel.loadProfile(uid)
            }
            if (navController.previousBackStackEntry != null) {
              navController.popBackStack()
            } else {
              navController.navigate(RouteHome) { popUpTo(0) { inclusive = true } }
            }
          },
          onBack = { navController.popBackStack() },
        )
      }

      composable<RouteHistory> {
        HistoryScreen(
          uiState = historyState,
          onPreviousMonth = { authState.userId?.let { historyViewModel.previousMonth(it) } },
          onNextMonth = { authState.userId?.let { historyViewModel.nextMonth(it) } },
          onSelectStatus = { status ->
            authState.userId?.let { historyViewModel.filterByStatus(it, status) }
          },
          onRequestPhotoUrl = { id, path -> historyViewModel.loadSignedPhotoUrl(id, path) },
        )
      }

      composable<RouteLeave> {
        LeaveRequestScreen(
          isAdmin = authState.profile?.isAdmin == true,
          currentUserId = authState.userId,
          uiState = leaveState,
          onSubmitLeave = { type, start, end, reason ->
            authState.userId?.let { uid ->
              leaveViewModel.submitRequest(
                userId = uid,
                leaveType = type,
                startDate = start,
                endDate = end,
                reason = reason,
                isAdmin = authState.profile?.isAdmin == true,
              )
            }
          },
          onCancelPending = { requestId ->
            authState.userId?.let { uid ->
              leaveViewModel.cancelRequest(uid, requestId, authState.profile?.isAdmin == true)
            }
          },
          onAdminReview = { requestId, status ->
            authState.userId?.let { adminId ->
              leaveViewModel.reviewRequestAsAdmin(requestId, adminId, status)
            }
          },
          onClearMessage = { leaveViewModel.clearSubmitState() },
        )
      }

      composable<RouteAdmin> {
        val filteredRecap = adminViewModel.filteredRecapRows()
        AdminDashboardScreen(
          isAdmin = isAdmin,
          currentAdminId = authState.userId,
          uiState = adminState,
          filteredRecapRows = filteredRecap,
          onSelectSection = { adminViewModel.selectSection(it) },
          onSearchQueryChange = { adminViewModel.updateSearchQuery(it) },
          onDailyStatusFilterChange = { adminViewModel.setDailyStatusFilter(it) },
          onDepartmentFilterChange = { adminViewModel.setDepartmentFilter(it) },
          onEmployeeRoleFilterChange = { adminViewModel.setEmployeeRoleFilter(it) },
          onSelectReportPeriodType = { adminViewModel.setReportPeriodType(it) },
          onShiftReportPeriod = { delta -> adminViewModel.shiftReportPeriod(delta) },
          onSelectLeaderboardSortMode = { adminViewModel.setLeaderboardSortMode(it) },
          onBuildExcelBytes = { schoolName, primaryHex ->
            adminViewModel.buildExcelBytes(schoolName, primaryHex)
          },
          onExportSuccess = { msg -> adminViewModel.notifyActionSuccess(msg) },
          onExportError = { msg -> adminViewModel.notifyActionError(msg) },
          onOpenNotificationSettings = { navController.navigate(RouteNotifications) },
          onOpenAppearanceSettings = { navController.navigate(RouteAppearance) },
          onSetThemeMode = { mode -> themeViewModel.setThemeMode(mode) },
          onRefresh = { adminViewModel.loadAll() },
          onShiftDate = { delta -> adminViewModel.shiftDate(delta) },
          onUpdateRole = { targetId, newRole ->
            authState.userId?.let { adminId ->
              adminViewModel.updateEmployeeRole(adminId, targetId, newRole)
            }
          },
          onEditEmployee = { targetId, fullName, nip, dept, role ->
            authState.userId?.let { adminId ->
              adminViewModel.updateEmployeeProfile(adminId, targetId, fullName, nip, dept, role)
            }
          },
          onDeleteEmployee = { targetId ->
            authState.userId?.let { adminId ->
              adminViewModel.deleteEmployee(adminId, targetId)
            }
          },
          onSaveSchedule = { inOpen, inClose, start, tol, end, outOpen, outClose ->
            adminViewModel.saveWorkSchedule(
              clockInOpen = inOpen,
              clockInClose = inClose,
              workStart = start,
              lateToleranceMinutes = tol,
              workEnd = end,
              clockOutOpen = outOpen,
              clockOutClose = outClose,
              onScheduleSaved = { saved ->
                attendanceViewModel.applyWorkSchedule(saved)
              },
            )
          },
          onSaveLocation = { existingId, name, lat, lng, radius, active ->
            adminViewModel.saveOfficeLocation(existingId, name, lat, lng, radius, active)
          },
          onDeleteLocation = { locId -> adminViewModel.deleteOfficeLocation(locId) },
          onReviewLeave = { requestId, status ->
            authState.userId?.let { adminId ->
              adminViewModel.reviewLeave(requestId, adminId, status)
            }
          },
          onRequestPhotoUrl = { id, path -> adminViewModel.loadSignedPhotoUrl(id, path) },
          onDeleteAttendance = { att, empName ->
            adminViewModel.deleteAttendanceRecord(isAdmin = isAdmin, attendance = att, employeeName = empName)
          },
          onDeleteAttendancesForDate = {
            adminViewModel.deleteAttendancesForSelectedDate(isAdmin = isAdmin)
          },
          onDeleteAttendancesForPeriod = {
            adminViewModel.deleteAttendancesForCurrentPeriod(isAdmin = isAdmin)
          },
          onDeleteAllAttendances = {
            adminViewModel.deleteAllAttendances(isAdmin = isAdmin)
          },
          onCaptureCurrentGps = { helper -> adminViewModel.captureCurrentCoordinates(helper) },
          onClearActionState = { adminViewModel.clearActionState() },
        )
      }

      composable<RouteProfile> {
        val schedule = attendanceState.workSchedule
        val outTime = when (reminderConfig.clockOutTrigger) {
          com.example.data.local.ClockOutReminderTrigger.WORK_END -> schedule.displayWorkEnd
          com.example.data.local.ClockOutReminderTrigger.CLOCK_OUT_OPEN -> schedule.displayClockOutOpen
        }
        ProfileScreen(
          fallbackProfile = authState.profile,
          userEmail = authState.userEmail,
          uiState = profileState,
          remindersEnabled = reminderConfig.remindersEnabled,
          reminderScheduleSummary = "Masuk ${schedule.displayClockInOpen} • Pulang $outTime WIB",
          onToggleReminders = { enabled -> reminderViewModel.setRemindersEnabled(enabled) },
          onSetThemeMode = { mode -> themeViewModel.setThemeMode(mode) },
          onUpdateProfile = { name, nip, dept ->
            authState.userId?.let { uid ->
              profileViewModel.updateProfile(uid, name, nip, dept)
            }
          },
          onEnrollOrUpdateFace = {
            navController.navigate(RouteCamera(mode = CameraMode.ENROLL.routeArg))
          },
          onSignOut = {
            reminderViewModel.clearAttendanceFlags()
            authViewModel.signOut()
            navController.navigate(RouteLogin) {
              popUpTo(0) { inclusive = true }
              launchSingleTop = true
            }
          },
          onClearMessage = {
            profileViewModel.clearUpdateState()
            profileViewModel.clearEnrollmentState()
          },
        )
      }

      composable<RouteAppearance> {
        if (!isAdmin) {
          AdminOnlyAccessFallback(onBack = { navController.popBackStack() })
        } else {
          AppearanceSettingsScreen(
            appearance = appearance,
            onThemeModeChange = { themeViewModel.setThemeMode(it) },
            onColorPresetChange = { themeViewModel.setColorPreset(it) },
            onFontPresetChange = { themeViewModel.setFontPreset(it) },
            onFontScaleChange = { themeViewModel.setFontScale(it) },
            onSaveIdentity = { displayName, schoolName, subtitle ->
              themeViewModel.saveAppIdentity(displayName, schoolName, subtitle)
            },
            onResetDefaults = { themeViewModel.resetToDefaults() },
            onBack = { navController.popBackStack() },
          )
        }
      }

      composable<RouteNotifications> {
        if (!isAdmin) {
          AdminOnlyAccessFallback(onBack = { navController.popBackStack() })
        } else {
          NotificationSettingsScreen(
            config = reminderConfig,
            workSchedule = attendanceState.workSchedule,
            onRemindersEnabledChange = { reminderViewModel.setRemindersEnabled(it) },
            onClockInEnabledChange = { reminderViewModel.setClockInReminderEnabled(it) },
            onClockOutEnabledChange = { reminderViewModel.setClockOutReminderEnabled(it) },
            onClockOutTriggerChange = { reminderViewModel.setClockOutTrigger(it) },
            onDayModeChange = { reminderViewModel.setDayMode(it) },
            onSkipRecordedChange = { reminderViewModel.setSkipIfAlreadyRecorded(it) },
            onSendTestNotification = { type -> reminderViewModel.sendTestNotification(type) },
            onBack = { navController.popBackStack() },
          )
        }
      }
    }
  }
}

@Composable
private fun AdminOnlyAccessFallback(onBack: () -> Unit) {
  androidx.activity.compose.BackHandler(onBack = onBack)
  androidx.compose.foundation.layout.Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
  ) {
    com.example.ui.components.EmptyStateView(
      icon = Icons.Outlined.AdminPanelSettings,
      title = "Akses Khusus Admin",
      description = "Pengaturan ini hanya dapat diakses oleh akun Administrator sekolah.",
    )
    Button(onClick = onBack) {
      Text("Kembali")
    }
  }
}
