package com.example

import com.example.data.model.AttendanceStatus
import com.example.data.model.LeaveStatus
import com.example.data.model.LeaveType
import com.example.data.model.ScheduleWindowStatus
import com.example.data.model.WorkSchedule
import com.example.util.DateTimeHelper
import com.example.util.FaceEmbeddingHelper
import com.example.util.LocationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AttendanceLogicTest {

  @Test
  fun haversineDistance_sameCoordinates_isZero() {
    val distance = LocationHelper.haversineDistanceMeters(
      startLat = -6.2088,
      startLng = 106.8456,
      endLat = -6.2088,
      endLng = 106.8456,
    )
    assertEquals(0.0, distance, 0.001)
  }

  @Test
  fun haversineDistance_knownShortOffset_isAccurate() {
    // 0.001 degree latitude is ~111.19 meters
    val distance = LocationHelper.haversineDistanceMeters(
      startLat = -6.2088,
      startLng = 106.8456,
      endLat = -6.2098,
      endLng = 106.8456,
    )
    assertTrue("Expected ~111m but got $distance", distance in 108.0..115.0)
  }

  @Test
  fun cosineSimilarity_identicalNormalizedVectors_returnsOne() {
    val normalized = FaceEmbeddingHelper.l2Normalize(floatArrayOf(3f, 4f, 0f))
    val score = FaceEmbeddingHelper.cosineSimilarity(normalized, normalized)
    assertEquals(1.0f, score, 0.0001f)
  }

  @Test
  fun cosineSimilarity_orthogonalVectors_returnsZeroAndDoesNotMatch() {
    val a = floatArrayOf(1f, 0f, 0f)
    val b = floatArrayOf(0f, 1f, 0f)
    val result = FaceEmbeddingHelper.compareEmbeddings(a, b, threshold = 0.70f)
    assertEquals(0.0f, result.similarity, 0.0001f)
    assertFalse(result.isMatched)
  }

  @Test
  fun embeddingSerialization_roundTripPreservesValues() {
    val original = floatArrayOf(0.125f, -0.5f, 0.75f, 0.0f)
    val json = FaceEmbeddingHelper.serializeEmbedding(original)
    val restored = FaceEmbeddingHelper.deserializeEmbedding(json)
    assertEquals(original.size, restored.size)
    for (i in original.indices) {
      assertEquals(original[i], restored[i], 0.00001f)
    }
  }

  @Test
  fun dateTimeHelper_lateCutoffCheck_worksInWib() {
    val wib = TimeZone.getTimeZone("Asia/Jakarta")
    val onTime = Calendar.getInstance(wib).apply {
      set(Calendar.HOUR_OF_DAY, 7)
      set(Calendar.MINUTE, 10)
    }.time
    val late = Calendar.getInstance(wib).apply {
      set(Calendar.HOUR_OF_DAY, 7)
      set(Calendar.MINUTE, 20)
    }.time
    assertFalse(DateTimeHelper.isLateClockIn(cutoffHour = 7, cutoffMinute = 15, timestamp = onTime))
    assertTrue(DateTimeHelper.isLateClockIn(cutoffHour = 7, cutoffMinute = 15, timestamp = late))
  }

  @Test
  fun dateTimeHelper_isValidIsoDate_validatesFormatAndCalendar() {
    assertTrue(DateTimeHelper.isValidIsoDate("2026-12-22"))
    assertFalse(DateTimeHelper.isValidIsoDate("2026-13-01"))
    assertFalse(DateTimeHelper.isValidIsoDate("22-12-2026"))
  }

  @Test
  fun enumMappings_parseDatabaseValuesSafely() {
    assertEquals(AttendanceStatus.TERLAMBAT, AttendanceStatus.fromDbValue("terlambat"))
    assertEquals(AttendanceStatus.HADIR, AttendanceStatus.fromDbValue("unknown"))
    assertEquals(LeaveType.SAKIT, LeaveType.fromDbValue("sakit"))
    assertEquals(LeaveStatus.APPROVED, LeaveStatus.fromDbValue("approved"))
  }

  @Test
  fun workSchedule_defaultClockInWindow_opensAndClosesOnExactBoundaries() {
    val schedule = WorkSchedule(
      clockInOpenTime = "06:00",
      clockInCloseTime = "09:00",
      workStartTime = "07:00",
      lateToleranceMinutes = 15,
      workEndTime = "14:00",
      clockOutOpenTime = "13:00",
      clockOutCloseTime = "18:00",
    )
    assertEquals(ScheduleWindowStatus.BEFORE_OPEN, schedule.clockInWindowStatus(5 * 60 + 59))
    assertEquals(ScheduleWindowStatus.OPEN, schedule.clockInWindowStatus(6 * 60))
    assertEquals(ScheduleWindowStatus.OPEN, schedule.clockInWindowStatus(7 * 60))
    assertEquals(ScheduleWindowStatus.OPEN, schedule.clockInWindowStatus(9 * 60))
    assertEquals(ScheduleWindowStatus.AFTER_CLOSE, schedule.clockInWindowStatus(9 * 60 + 1))

    assertFalse(schedule.isLateAt(7 * 60 + 15))
    assertTrue(schedule.isLateAt(7 * 60 + 16))
  }

  @Test
  fun workSchedule_updatedSchedule_changesOpenWindowImmediately() {
    val shifted = WorkSchedule(
      clockInOpenTime = "18:00:00",
      clockInCloseTime = "20:00:00",
      workStartTime = "18:30:00",
      lateToleranceMinutes = 10,
      workEndTime = "22:00:00",
      clockOutOpenTime = "21:30:00",
      clockOutCloseTime = "23:30:00",
    )
    assertEquals("18:00", shifted.displayClockInOpen)
    assertEquals("20:00", shifted.displayClockInClose)
    assertEquals("18:30", shifted.displayWorkStart)
    assertEquals("18:40", shifted.lateCutoffFormatted)
    assertEquals(ScheduleWindowStatus.OPEN, shifted.clockInWindowStatus(18 * 60 + 45))
    assertEquals(ScheduleWindowStatus.BEFORE_OPEN, shifted.clockInWindowStatus(7 * 60))
  }

  @Test
  fun workSchedule_crossMidnightWindow_staysOpenAcrossMidnight() {
    val overnight = WorkSchedule(
      clockInOpenTime = "22:00",
      clockInCloseTime = "02:00",
      clockOutOpenTime = "06:00",
      clockOutCloseTime = "08:00",
    )
    assertEquals(ScheduleWindowStatus.OPEN, overnight.clockInWindowStatus(23 * 60))
    assertEquals(ScheduleWindowStatus.OPEN, overnight.clockInWindowStatus(1 * 60))
    assertEquals(ScheduleWindowStatus.BEFORE_OPEN, overnight.clockInWindowStatus(12 * 60))
  }
}
