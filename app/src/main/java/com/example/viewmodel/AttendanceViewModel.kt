package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Attendance
import com.example.data.model.AttendanceSummary
import com.example.data.model.OfficeLocation
import com.example.data.model.WorkSchedule
import com.example.data.repository.AttendanceRepository
import com.example.util.DateTimeHelper
import com.example.util.FaceEmbeddingHelper
import com.example.util.GeofenceStatus
import com.example.util.LocationHelper
import com.example.util.UiState
import com.example.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AttendanceUiState(
  val officeLocation: OfficeLocation? = null,
  val workSchedule: WorkSchedule = WorkSchedule.DEFAULT,
  val scheduleSyncError: String? = null,
  val todayAttendance: Attendance? = null,
  val monthlySummary: AttendanceSummary = AttendanceSummary(),
  val geofenceStatus: GeofenceStatus? = null,
  val isLoadingDashboard: Boolean = false,
  val dashboardError: String? = null,
  val locationCheckState: UiState<GeofenceStatus> = UiState.Idle,
  val attendanceSubmitState: UiState<Attendance> = UiState.Idle,
  val lastSimilarityScore: Float? = null,
)

class AttendanceViewModel(
  private val attendanceRepository: AttendanceRepository = AttendanceRepository(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(AttendanceUiState())
  val uiState: StateFlow<AttendanceUiState> = _uiState.asStateFlow()

  fun applyWorkSchedule(schedule: WorkSchedule) {
    _uiState.value = _uiState.value.copy(
      workSchedule = schedule,
      scheduleSyncError = null,
    )
  }

  fun loadDashboard(userId: String) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isLoadingDashboard = true, dashboardError = null)
      val current = _uiState.value
      val (year, month) = DateTimeHelper.currentYearMonthWib()

      val scheduleResult = attendanceRepository.fetchActiveWorkSchedule()
      val updatedSchedule = scheduleResult.getOrElse { current.workSchedule }
      val scheduleErr = scheduleResult.exceptionOrNull()?.let { err ->
        if (err is CancellationException) throw err
        err.toUserMessage("Gagal mengambil jadwal jam kerja terbaru dari server.")
      }

      var firstError: String? = null
      val office = try {
        attendanceRepository.getActiveOfficeLocation()
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        firstError = firstError ?: e.toUserMessage("Gagal memuat ringkasan absensi.")
        current.officeLocation
      }

      val today = try {
        attendanceRepository.getTodayAttendance(userId)
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        firstError = firstError ?: e.toUserMessage("Gagal memuat status presensi hari ini.")
        current.todayAttendance
      }

      val summary = try {
        attendanceRepository.getMonthlySummary(userId, year, month)
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        firstError = firstError ?: e.toUserMessage("Gagal memuat ringkasan bulanan.")
        current.monthlySummary
      }

      _uiState.value = _uiState.value.copy(
        officeLocation = office,
        workSchedule = updatedSchedule,
        scheduleSyncError = scheduleErr,
        todayAttendance = today,
        monthlySummary = summary,
        isLoadingDashboard = false,
        dashboardError = firstError,
      )
    }
  }

  fun verifyCurrentLocation(locationHelper: LocationHelper) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(locationCheckState = UiState.Loading)
      try {
        val office = _uiState.value.officeLocation
          ?: attendanceRepository.getActiveOfficeLocation()
          ?: throw IllegalStateException(
            "Lokasi sekolah aktif belum tersedia di database Supabase."
          )
        val location = locationHelper.fetchLatestLocation()
        val geofence = locationHelper.checkGeofence(
          userLatitude = location.latitude,
          userLongitude = location.longitude,
          office = office,
        )
        _uiState.value = _uiState.value.copy(
          officeLocation = office,
          geofenceStatus = geofence,
          locationCheckState = UiState.Success(geofence),
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          locationCheckState = UiState.Error(e.toUserMessage("Gagal memvalidasi lokasi GPS."), e)
        )
      }
    }
  }

  fun submitClockInWithFace(
    userId: String,
    referenceEmbeddingJson: String?,
    probeEmbedding: FloatArray,
    locationHelper: LocationHelper,
    photoBytes: ByteArray?,
    notes: String? = null,
    threshold: Float = FaceEmbeddingHelper.DEFAULT_MATCH_THRESHOLD,
  ) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(attendanceSubmitState = UiState.Loading)
      try {
        if (referenceEmbeddingJson.isNullOrBlank()) {
          throw IllegalStateException(
            "Data wajah Anda belum terdaftar. Silakan lakukan registrasi wajah di halaman Profil terlebih dahulu."
          )
        }

        val referenceEmbedding = FaceEmbeddingHelper.deserializeEmbedding(referenceEmbeddingJson)
        val match = FaceEmbeddingHelper.compareEmbeddings(
          probe = probeEmbedding,
          reference = referenceEmbedding,
          threshold = threshold,
        )
        _uiState.value = _uiState.value.copy(lastSimilarityScore = match.similarity)

        if (!match.isMatched) {
          val percent = (match.similarity * 100f).coerceIn(0f, 100f).toInt()
          throw IllegalStateException(
            "Wajah tidak cocok (skor kemiripan $percent%). Pastikan pencahayaan cukup dan wajah menghadap kamera."
          )
        }

        val office = _uiState.value.officeLocation
          ?: attendanceRepository.getActiveOfficeLocation()
          ?: throw IllegalStateException("Titik koordinat sekolah belum diatur di server.")

        val location = locationHelper.fetchLatestLocation()
        val geofence = locationHelper.checkGeofence(
          userLatitude = location.latitude,
          userLongitude = location.longitude,
          office = office,
        )
        _uiState.value = _uiState.value.copy(
          officeLocation = office,
          geofenceStatus = geofence,
        )

        if (!geofence.insideSchoolRadius) {
          val formattedDistance = LocationHelper.formatMetersId(geofence.distanceInMeters)
          throw IllegalStateException(
            "Anda berada di luar area ${office.name} (jarak $formattedDistance, batas ${office.radiusMeters} m)."
          )
        }

        val schedule = attendanceRepository.fetchActiveWorkSchedule().getOrElse { err ->
          if (err is CancellationException) throw err
          _uiState.value.workSchedule
        }
        _uiState.value = _uiState.value.copy(workSchedule = schedule, scheduleSyncError = null)

        val saved = attendanceRepository.clockIn(
          userId = userId,
          latitude = location.latitude,
          longitude = location.longitude,
          similarityScore = match.similarity.toDouble(),
          photoBytes = photoBytes,
          schedule = schedule,
          notes = notes,
        )
        val (year, month) = DateTimeHelper.currentYearMonthWib()
        val updatedSummary = attendanceRepository.getMonthlySummary(userId, year, month)
        _uiState.value = _uiState.value.copy(
          todayAttendance = saved,
          monthlySummary = updatedSummary,
          attendanceSubmitState = UiState.Success(saved),
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          attendanceSubmitState = UiState.Error(e.toUserMessage("Absensi masuk gagal dicatat."), e)
        )
      }
    }
  }

  fun submitClockOutWithFace(
    userId: String,
    referenceEmbeddingJson: String?,
    probeEmbedding: FloatArray,
    locationHelper: LocationHelper,
    notes: String? = null,
    threshold: Float = FaceEmbeddingHelper.DEFAULT_MATCH_THRESHOLD,
  ) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(attendanceSubmitState = UiState.Loading)
      try {
        if (referenceEmbeddingJson.isNullOrBlank()) {
          throw IllegalStateException(
            "Data wajah Anda belum terdaftar. Silakan lakukan registrasi wajah terlebih dahulu."
          )
        }

        val referenceEmbedding = FaceEmbeddingHelper.deserializeEmbedding(referenceEmbeddingJson)
        val match = FaceEmbeddingHelper.compareEmbeddings(
          probe = probeEmbedding,
          reference = referenceEmbedding,
          threshold = threshold,
        )
        _uiState.value = _uiState.value.copy(lastSimilarityScore = match.similarity)

        if (!match.isMatched) {
          val percent = (match.similarity * 100f).coerceIn(0f, 100f).toInt()
          throw IllegalStateException(
            "Wajah tidak cocok (skor kemiripan $percent%). Coba kembali dengan pencahayaan lebih baik."
          )
        }

        val office = _uiState.value.officeLocation
          ?: attendanceRepository.getActiveOfficeLocation()
          ?: throw IllegalStateException("Titik koordinat sekolah belum diatur di server.")

        val location = locationHelper.fetchLatestLocation()
        val geofence = locationHelper.checkGeofence(
          userLatitude = location.latitude,
          userLongitude = location.longitude,
          office = office,
        )
        _uiState.value = _uiState.value.copy(
          officeLocation = office,
          geofenceStatus = geofence,
        )

        if (!geofence.insideSchoolRadius) {
          val formattedDistance = LocationHelper.formatMetersId(geofence.distanceInMeters)
          throw IllegalStateException(
            "Anda berada di luar area ${office.name} (jarak $formattedDistance, batas ${office.radiusMeters} m)."
          )
        }

        val schedule = attendanceRepository.fetchActiveWorkSchedule().getOrElse { err ->
          if (err is CancellationException) throw err
          _uiState.value.workSchedule
        }
        _uiState.value = _uiState.value.copy(workSchedule = schedule, scheduleSyncError = null)

        val saved = attendanceRepository.clockOut(
          userId = userId,
          latitude = location.latitude,
          longitude = location.longitude,
          schedule = schedule,
          notes = notes,
        )
        _uiState.value = _uiState.value.copy(
          todayAttendance = saved,
          attendanceSubmitState = UiState.Success(saved),
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          attendanceSubmitState = UiState.Error(e.toUserMessage("Absensi pulang gagal dicatat."), e)
        )
      }
    }
  }

  fun clearSubmitState() {
    _uiState.value = _uiState.value.copy(attendanceSubmitState = UiState.Idle)
  }

  fun clearLocationState() {
    _uiState.value = _uiState.value.copy(locationCheckState = UiState.Idle)
  }
}
