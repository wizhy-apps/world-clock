package `in`.wizhy.worldclock.util

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.Locale

enum class BusinessHoursStatus {
  OPEN,
  BEFORE_HOURS,
  AFTER_HOURS,
  WEEKEND,
}

data class BusinessHoursSchedule(
  val startHour: Int = 9,
  val startMinute: Int = 0,
  val endHour: Int = 17,
  val endMinute: Int = 0,
  val workingDays: Set<DayOfWeek> = MON_TO_FRI,
) {
  val startTime: LocalTime
    get() = LocalTime.of(startHour.coerceIn(0, 23), startMinute.coerceIn(0, 59))

  val endTime: LocalTime
    get() = LocalTime.of(endHour.coerceIn(0, 23), endMinute.coerceIn(0, 59))

  val isOvernight: Boolean
    get() = endTime.isBefore(startTime)

  fun encode(): String {
    val days = workingDays.sortedBy { it.value }.joinToString(",") { it.value.toString() }
    return String.format(
      Locale.US,
      "%02d:%02d|%02d:%02d|%s",
      startHour.coerceIn(0, 23),
      startMinute.coerceIn(0, 59),
      endHour.coerceIn(0, 23),
      endMinute.coerceIn(0, 59),
      days,
    )
  }

  companion object {
    val MON_TO_FRI: Set<DayOfWeek> = setOf(
      DayOfWeek.MONDAY,
      DayOfWeek.TUESDAY,
      DayOfWeek.WEDNESDAY,
      DayOfWeek.THURSDAY,
      DayOfWeek.FRIDAY,
    )

    val SUN_TO_THU: Set<DayOfWeek> = setOf(
      DayOfWeek.SUNDAY,
      DayOfWeek.MONDAY,
      DayOfWeek.TUESDAY,
      DayOfWeek.WEDNESDAY,
      DayOfWeek.THURSDAY,
    )

    val DEFAULT = BusinessHoursSchedule()

    fun decodeOrNull(raw: String?): BusinessHoursSchedule? {
      if (raw.isNullOrBlank()) return null
      val parts = raw.split("|")
      if (parts.size < 3) return null
      val startParts = parts[0].split(":")
      val endParts = parts[1].split(":")
      if (startParts.size != 2 || endParts.size != 2) return null
      val sHour = startParts[0].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
      val sMin = startParts[1].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
      val eHour = endParts[0].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
      val eMin = endParts[1].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
      val days = parts[2]
        .split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .map { DayOfWeek.of(it) }
        .toSet()
      return BusinessHoursSchedule(
        startHour = sHour,
        startMinute = sMin,
        endHour = eHour,
        endMinute = eMin,
        workingDays = days,
      )
    }
  }
}

data class BusinessHoursEvaluation(
  val status: BusinessHoursStatus,
  val schedule: BusinessHoursSchedule,
  val isCustomOverride: Boolean,
)

/**
 * Offline business-hours calculation utility powered by java.time.
 * Evaluates local city wall time, custom working days (including non-Sat/Sun weekends),
 * and overnight schedules cleanly without external APIs.
 */
object BusinessHoursUtils {

  fun evaluate(
    cityZonedDateTime: ZonedDateTime,
    schedule: BusinessHoursSchedule,
    isCustomOverride: Boolean = false,
  ): BusinessHoursEvaluation {
    val status = evaluateStatus(cityZonedDateTime, schedule)
    return BusinessHoursEvaluation(
      status = status,
      schedule = schedule,
      isCustomOverride = isCustomOverride,
    )
  }

  fun evaluateStatus(
    cityZonedDateTime: ZonedDateTime,
    schedule: BusinessHoursSchedule,
  ): BusinessHoursStatus {
    if (schedule.workingDays.isEmpty()) {
      return BusinessHoursStatus.WEEKEND
    }

    val currentDay = cityZonedDateTime.dayOfWeek
    val currentTime = cityZonedDateTime.toLocalTime()
    val start = schedule.startTime
    val end = schedule.endTime

    // 24-hour working schedule on active working days
    if (start == end) {
      return if (schedule.workingDays.contains(currentDay)) {
        BusinessHoursStatus.OPEN
      } else {
        BusinessHoursStatus.WEEKEND
      }
    }

    // Overnight schedule (e.g., 22:00 -> 06:00 next day)
    if (end.isBefore(start)) {
      val previousDay = currentDay.minus(1)
      val inOvernightContinuation =
        currentTime.isBefore(end) && schedule.workingDays.contains(previousDay)
      if (inOvernightContinuation) {
        return BusinessHoursStatus.OPEN
      }
      val inEveningShift =
        !currentTime.isBefore(start) && schedule.workingDays.contains(currentDay)
      if (inEveningShift) {
        return BusinessHoursStatus.OPEN
      }
      return if (!schedule.workingDays.contains(currentDay)) {
        BusinessHoursStatus.WEEKEND
      } else {
        BusinessHoursStatus.BEFORE_HOURS
      }
    }

    // Standard same-day schedule (e.g., 09:00 -> 17:00)
    if (!schedule.workingDays.contains(currentDay)) {
      return BusinessHoursStatus.WEEKEND
    }

    return when {
      currentTime.isBefore(start) -> BusinessHoursStatus.BEFORE_HOURS
      currentTime.isBefore(end) -> BusinessHoursStatus.OPEN
      else -> BusinessHoursStatus.AFTER_HOURS
    }
  }

  fun formatScheduleSummary(
    schedule: BusinessHoursSchedule,
    use24Hour: Boolean,
    locale: Locale = Locale.getDefault(),
  ): String {
    val daysLabel = formatWorkingDaysLabel(schedule.workingDays)
    val startStr = TimeZoneUtils.formatLocalTime(schedule.startTime, use24Hour, locale)
    val endStr = TimeZoneUtils.formatLocalTime(schedule.endTime, use24Hour, locale)
    return "$daysLabel • $startStr – $endStr"
  }

  fun formatWorkingDaysLabel(workingDays: Set<DayOfWeek>): String {
    return when {
      workingDays.isEmpty() -> "No work days"
      workingDays.size == 7 -> "Every day"
      workingDays == BusinessHoursSchedule.MON_TO_FRI -> "Mon–Fri"
      workingDays == BusinessHoursSchedule.SUN_TO_THU -> "Sun–Thu"
      else -> {
        val ordered = listOf(
          DayOfWeek.MONDAY to "Mon",
          DayOfWeek.TUESDAY to "Tue",
          DayOfWeek.WEDNESDAY to "Wed",
          DayOfWeek.THURSDAY to "Thu",
          DayOfWeek.FRIDAY to "Fri",
          DayOfWeek.SATURDAY to "Sat",
          DayOfWeek.SUNDAY to "Sun",
        )
        ordered.filter { workingDays.contains(it.first) }.joinToString(", ") { it.second }
      }
    }
  }
}
