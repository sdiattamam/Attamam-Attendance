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
