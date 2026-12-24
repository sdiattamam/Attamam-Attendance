package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateTimeHelper {
  private val localeId = Locale.forLanguageTag("id-ID")
  private val wibTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")
  private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")

  fun todayIsoDate(): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = wibTimeZone
    }
    return formatter.format(Date())
  }

  fun nowIsoUtc(): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
      timeZone = utcTimeZone
    }
    return formatter.format(Date())
  }

  fun monthDateRange(year: Int, monthOneBased: Int): Pair<String, String> {
    val calendar = Calendar.getInstance(wibTimeZone).apply {
      clear()
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, (monthOneBased - 1).coerceIn(0, 11))
      set(Calendar.DAY_OF_MONTH, 1)
    }
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = wibTimeZone
    }
    val startDate = formatter.format(calendar.time)
    val lastDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    calendar.set(Calendar.DAY_OF_MONTH, lastDay)
    val endDate = formatter.format(calendar.time)
    return startDate to endDate
  }

  fun currentYearMonthWib(): Pair<Int, Int> {
    val calendar = Calendar.getInstance(wibTimeZone)
    return calendar.get(Calendar.YEAR) to (calendar.get(Calendar.MONTH) + 1)
  }

  fun isLateClockIn(
    cutoffHour: Int = 7,
    cutoffMinute: Int = 15,
    timestamp: Date = Date(),
  ): Boolean {
    val calendar = Calendar.getInstance(wibTimeZone).apply {
      time = timestamp
    }
    val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    val cutoffMinutes = cutoffHour * 60 + cutoffMinute
    return currentMinutes > cutoffMinutes
  }

  fun formatDisplayTime(isoTimestamp: String?): String {
    val date = parseIsoTimestamp(isoTimestamp) ?: return "--:--"
    val formatter = SimpleDateFormat("HH:mm", localeId).apply {
      timeZone = wibTimeZone
    }
    return "${formatter.format(date)} WIB"
  }

  fun formatDisplayDate(isoDate: String?): String {
    if (isoDate.isNullOrBlank()) return "-"
    val input = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = wibTimeZone
    }
    val output = SimpleDateFormat("EEEE, d MMM yyyy", localeId).apply {
      timeZone = wibTimeZone
    }
    return runCatching {
      val parsed = input.parse(isoDate.take(10))
      if (parsed != null) output.format(parsed) else isoDate
    }.getOrDefault(isoDate)
  }

  fun formatMonthLabel(year: Int, monthOneBased: Int): String {
    val calendar = Calendar.getInstance(wibTimeZone).apply {
      clear()
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, (monthOneBased - 1).coerceIn(0, 11))
      set(Calendar.DAY_OF_MONTH, 1)
    }
    val output = SimpleDateFormat("MMMM yyyy", localeId).apply {
      timeZone = wibTimeZone
    }
    return output.format(calendar.time)
  }

  fun isValidIsoDate(value: String): Boolean {
    if (!Regex("""^\d{4}-\d{2}-\d{2}$""").matches(value)) return false
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      isLenient = false
      timeZone = wibTimeZone
    }
    return runCatching { formatter.parse(value) != null }.getOrDefault(false)
  }

  fun shiftIsoDate(isoDate: String, deltaDays: Int): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = wibTimeZone
    }
    val parsed = runCatching { formatter.parse(isoDate.take(10)) }.getOrNull() ?: Date()
    val calendar = Calendar.getInstance(wibTimeZone).apply {
      time = parsed
      add(Calendar.DAY_OF_MONTH, deltaDays)
    }
    return formatter.format(calendar.time)
  }

  fun semesterDateRange(year: Int, semesterNumber: Int): Pair<String, String> {
    return if (semesterNumber == 1) {
      // Semester Ganjil (Semester 1): 1 Juli - 31 Desember
      "$year-07-01" to "$year-12-31"
    } else {
      // Semester Genap (Semester 2): 1 Januari - 30 Juni
      "$year-01-01" to "$year-06-30"
    }
  }

  fun formatSemesterLabel(year: Int, semesterNumber: Int): String {
    return if (semesterNumber == 1) {
      "Semester 1 (Ganjil) Jul–Des $year"
    } else {
      "Semester 2 (Genap) Jan–Jun $year"
    }
  }

  fun currentSemesterInfoWib(): Pair<Int, Int> {
    val (year, month) = currentYearMonthWib()
    return if (month >= 7) year to 1 else year to 2
  }

  fun shiftYearMonth(year: Int, monthOneBased: Int, deltaMonths: Int): Pair<Int, Int> {
    val calendar = Calendar.getInstance(wibTimeZone).apply {
      clear()
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, (monthOneBased - 1).coerceIn(0, 11))
      set(Calendar.DAY_OF_MONTH, 1)
      add(Calendar.MONTH, deltaMonths)
    }
    return calendar.get(Calendar.YEAR) to (calendar.get(Calendar.MONTH) + 1)
  }

  fun shiftSemester(year: Int, semesterNumber: Int, delta: Int): Pair<Int, Int> {
    var y = year
    var s = semesterNumber
    val steps = if (delta >= 0) delta else -delta
    repeat(steps) {
      if (delta > 0) {
        if (s == 1) {
          s = 2
          y += 1
        } else {
          s = 1
        }
      } else {
        if (s == 2) {
          s = 1
          y -= 1
        } else {
          s = 2
        }
      }
    }
    return y to s
  }

  fun currentMinutesOfDayWib(timestamp: Date = Date()): Int {
    val calendar = Calendar.getInstance(wibTimeZone).apply { time = timestamp }
    return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
  }

  fun parseHhMmToMinutes(raw: String?): Int? {
    if (raw.isNullOrBlank()) return null
    val match = Regex("""^(\d{1,2}):(\d{2})""").find(raw.trim()) ?: return null
    val h = match.groupValues[1].toIntOrNull() ?: return null
    val m = match.groupValues[2].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
  }

  fun formatMinutesHhMm(minutesOfDay: Int): String {
    val clamped = minutesOfDay.coerceIn(0, 23 * 60 + 59)
    return String.format(Locale.US, "%02d:%02d", clamped / 60, clamped % 60)
  }

  fun normalizeHhMm(raw: String?, fallback: String): String {
    val minutes = parseHhMmToMinutes(raw) ?: return fallback
    return formatMinutesHhMm(minutes)
  }

  fun isDeviceTimeZoneDifferentFromWib(timestamp: Date = Date()): Boolean {
    val deviceTz = TimeZone.getDefault()
    return deviceTz.getOffset(timestamp.time) != wibTimeZone.getOffset(timestamp.time)
  }

  fun deviceTimeZoneOffsetLabel(timestamp: Date = Date()): String {
    val offsetMs = TimeZone.getDefault().getOffset(timestamp.time)
    val totalMinutes = offsetMs / 60_000
    val sign = if (totalMinutes >= 0) "+" else "-"
    val absMinutes = kotlin.math.abs(totalMinutes)
    val hours = absMinutes / 60
    val minutes = absMinutes % 60
    return if (minutes == 0) {
      "UTC$sign$hours"
    } else {
      String.format(Locale.US, "UTC%s%d:%02d", sign, hours, minutes)
    }
  }

  fun clockInMinutesWib(isoTimestamp: String?): Int? {
    val date = parseIsoTimestamp(isoTimestamp) ?: return null
    val calendar = Calendar.getInstance(wibTimeZone).apply { time = date }
    return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
  }

  fun formatMinutesAsTime(minutesOfDay: Double?): String {
    if (minutesOfDay == null || minutesOfDay.isNaN()) return "--:--"
    val rounded = Math.round(minutesOfDay).toInt().coerceIn(0, 23 * 60 + 59)
    val h = rounded / 60
    val m = rounded % 60
    return String.format(Locale.US, "%02d:%02d WIB", h, m)
  }

  fun formatNowDisplayWib(): String {
    val formatter = SimpleDateFormat("d MMM yyyy, HH:mm 'WIB'", localeId).apply {
      timeZone = wibTimeZone
    }
    return formatter.format(Date())
  }

  fun formatShortDate(isoDate: String?): String {
    if (isoDate.isNullOrBlank()) return "-"
    val input = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = wibTimeZone
    }
    val output = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
      timeZone = wibTimeZone
    }
    return runCatching {
      val parsed = input.parse(isoDate.take(10))
      if (parsed != null) output.format(parsed) else isoDate
    }.getOrDefault(isoDate)
  }

  private fun parseIsoTimestamp(raw: String?): Date? {
    if (raw.isNullOrBlank()) return null
    val patterns = listOf(
      "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
      "yyyy-MM-dd'T'HH:mm:ssXXX",
      "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
      "yyyy-MM-dd'T'HH:mm:ss",
    )
    for (pattern in patterns) {
      val parser = SimpleDateFormat(pattern, Locale.US).apply {
        timeZone = utcTimeZone
      }
      val parsed = runCatching { parser.parse(raw) }.getOrNull()
      if (parsed != null) return parsed
    }
    return null
  }
}
