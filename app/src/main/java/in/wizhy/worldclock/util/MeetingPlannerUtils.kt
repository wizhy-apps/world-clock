package `in`.wizhy.worldclock.util

import `in`.wizhy.worldclock.data.City
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

enum class ParticipantSlotStatus {
  WORKING_HOURS,
  EXTENDED_HOURS,
  INCONVENIENT,
  WEEKEND,
}

data class ParticipantSlotDetail(
  val city: City,
  val startZdt: ZonedDateTime,
  val endZdt: ZonedDateTime,
  val startTimeFormatted: String,
  val endTimeFormatted: String,
  val timeRangeFormatted: String,
  val localDateFormatted: String,
  val dayOfWeek: String,
  val dayDeltaFromAnchorDate: Long,
  val relativeDayLabel: String?,
  val crossesMidnight: Boolean,
  val timeZoneAbbreviation: String,
  val utcOffsetFormatted: String,
  val offsetSummary: String,
  val isDaytime: Boolean,
  val status: ParticipantSlotStatus,
  val scheduleUsed: BusinessHoursSchedule,
)

data class MeetingSlot(
  val id: String,
  val startInstant: Instant,
  val endInstant: Instant,
  val durationMinutes: Int,
  val participants: List<ParticipantSlotDetail>,
  val isFullOverlap: Boolean,
  val inWorkingHoursCount: Int,
  val extendedHoursCount: Int,
  val inconvenientCount: Int,
  val weekendCount: Int,
  val comfortScore: Int,
  val isTopPick: Boolean = false,
)

data class MeetingPlanResult(
  val anchorDate: LocalDate,
  val anchorZoneId: ZoneId,
  val durationMinutes: Int,
  val bestOverlappingSlots: List<MeetingSlot>,
  val alternativeSlots: List<MeetingSlot>,
) {
  val hasOverlap: Boolean
    get() = bestOverlappingSlots.isNotEmpty()
}

/**
 * Pure offline World Meeting Planner calculation engine powered exclusively by java.time.
 * Evaluates actual Instant intervals across every participant's IANA ZoneId, accounting for
 * DST transitions, different local dates, midnight crossings, and per-city working schedules.
 */
object MeetingPlannerUtils {

  const val MIN_PARTICIPANTS = 2
  const val MAX_PARTICIPANTS = 10
  const val MIN_CUSTOM_DURATION_MINUTES = 5
  const val MAX_CUSTOM_DURATION_MINUTES = 480
  val PRESET_DURATIONS_MINUTES: List<Int> = listOf(15, 30, 45, 60, 90, 120)

  private const val EXTENDED_START_HOUR = 7
  private const val EXTENDED_END_HOUR = 21
  private const val MAX_ALTERNATIVE_SLOTS = 6

  fun resolveInitialCities(
    savedCities: List<City>,
    popularCities: List<City>,
    maxInitial: Int = 4,
  ): List<City> {
    val selected = LinkedHashMap<String, City>()
    for (city in savedCities.take(maxInitial)) {
      selected[city.id] = city
    }
    if (selected.size < MIN_PARTICIPANTS) {
      val preferredDefaults = listOf("new_delhi", "london", "new_york", "tokyo")
      for (id in preferredDefaults) {
        if (selected.size >= MIN_PARTICIPANTS) break
        val match = popularCities.firstOrNull { it.id == id }
        if (match != null) {
          selected.putIfAbsent(match.id, match)
        }
      }
      for (city in popularCities) {
        if (selected.size >= MIN_PARTICIPANTS) break
        selected.putIfAbsent(city.id, city)
      }
    }
    return selected.values.toList()
  }

  fun calculateSlots(
    cities: List<City>,
    date: LocalDate,
    durationMinutes: Int,
    defaultWorkingHours: BusinessHoursSchedule = BusinessHoursSchedule.DEFAULT,
    perCityWorkingHours: Map<String, BusinessHoursSchedule> = emptyMap(),
    anchorZoneId: ZoneId = ZoneId.systemDefault(),
    use24Hour: Boolean = false,
    locale: Locale = Locale.getDefault(),
    stepMinutes: Int? = null,
  ): MeetingPlanResult {
    val safeDuration = durationMinutes.coerceIn(MIN_CUSTOM_DURATION_MINUTES, MAX_CUSTOM_DURATION_MINUTES)
    val validParticipants = cities
      .take(MAX_PARTICIPANTS)
      .mapNotNull { city ->
        TimeZoneUtils.parseZoneIdOrNull(city.timeZoneId)?.let { zone -> city to zone }
      }

    if (validParticipants.size < MIN_PARTICIPANTS) {
      return MeetingPlanResult(
        anchorDate = date,
        anchorZoneId = anchorZoneId,
        durationMinutes = safeDuration,
        bestOverlappingSlots = emptyList(),
        alternativeSlots = emptyList(),
      )
    }

    val effectiveStep = (stepMinutes ?: if (safeDuration % 30 != 0 && safeDuration <= 45) 15 else 30)
      .coerceIn(15, 60)
      .toLong()

    // Traverse actual Instants across the calendar date in anchorZoneId.
    // Automatically handles 23-hour spring-forward and 25-hour fall-back DST days.
    val startOfDayInstant = date.atStartOfDay(anchorZoneId).toInstant()
    val endOfDayInstant = date.plusDays(1).atStartOfDay(anchorZoneId).toInstant()
    val duration = Duration.ofMinutes(safeDuration.toLong())

    val allCandidates = mutableListOf<MeetingSlot>()
    var cursor = startOfDayInstant
    while (cursor.isBefore(endOfDayInstant)) {
      val slotEnd = cursor.plus(duration)
      val slot = evaluateCandidateSlot(
        startInstant = cursor,
        endInstant = slotEnd,
        durationMinutes = safeDuration,
        participants = validParticipants,
        anchorDate = date,
        defaultWorkingHours = defaultWorkingHours,
        perCityWorkingHours = perCityWorkingHours,
        use24Hour = use24Hour,
        locale = locale,
      )
      allCandidates.add(slot)
      cursor = cursor.plus(effectiveStep, ChronoUnit.MINUTES)
    }

    val rawOverlaps = allCandidates.filter { it.isFullOverlap }
    val bestScore = rawOverlaps.maxOfOrNull { it.comfortScore }
    val topPickIds = if (bestScore != null) {
      rawOverlaps
        .sortedByDescending { it.comfortScore }
        .filter { it.comfortScore >= bestScore - 4 }
        .take(3)
        .map { it.id }
        .toSet()
    } else {
      emptySet()
    }

    val bestOverlaps = rawOverlaps.map { slot ->
      if (topPickIds.contains(slot.id)) slot.copy(isTopPick = true) else slot
    }

    val alternatives = allCandidates
      .filterNot { it.isFullOverlap }
      .sortedWith(
        compareBy<MeetingSlot> { it.weekendCount + it.inconvenientCount }
          .thenByDescending { it.inWorkingHoursCount }
          .thenByDescending { it.comfortScore }
          .thenBy { it.startInstant },
      )
      .take(MAX_ALTERNATIVE_SLOTS)

    return MeetingPlanResult(
      anchorDate = date,
      anchorZoneId = anchorZoneId,
      durationMinutes = safeDuration,
      bestOverlappingSlots = bestOverlaps,
      alternativeSlots = alternatives,
    )
  }

  private fun evaluateCandidateSlot(
    startInstant: Instant,
    endInstant: Instant,
    durationMinutes: Int,
    participants: List<Pair<City, ZoneId>>,
    anchorDate: LocalDate,
    defaultWorkingHours: BusinessHoursSchedule,
    perCityWorkingHours: Map<String, BusinessHoursSchedule>,
    use24Hour: Boolean,
    locale: Locale,
  ): MeetingSlot {
    val shortDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", locale)
    val dayOfWeekFormatter = DateTimeFormatter.ofPattern("EEEE", locale)

    val details = participants.map { (city, zoneId) ->
      val schedule = perCityWorkingHours[city.id] ?: defaultWorkingHours
      val startZdt = startInstant.atZone(zoneId)
      val endZdt = endInstant.atZone(zoneId)

      val (_, _, startFormatted) = TimeZoneUtils.formatClockTime(startZdt, use24Hour, locale, showSeconds = false)
      val (_, _, endFormatted) = TimeZoneUtils.formatClockTime(endZdt, use24Hour, locale, showSeconds = false)

      val cityTimeInfo = TimeZoneUtils.computeCityTime(
        timeZoneId = city.timeZoneId,
        instant = startInstant,
        use24Hour = use24Hour,
        localZoneId = zoneId,
        locale = locale,
      )
      val abbr = (cityTimeInfo as? CityTimeResult.Valid)?.timeZoneAbbreviation.orEmpty()
      val utcOffset = (cityTimeInfo as? CityTimeResult.Valid)?.utcOffsetFormatted
        ?: TimeZoneUtils.formatUtcOffset(startZdt.offset)
      val offsetSummary = (cityTimeInfo as? CityTimeResult.Valid)?.offsetSummary ?: utcOffset

      val dayDelta = ChronoUnit.DAYS.between(anchorDate, startZdt.toLocalDate())
      val relativeDayLabel = when {
        dayDelta == -1L -> "Yesterday"
        dayDelta == 1L -> "Tomorrow"
        dayDelta < -1L -> "${dayDelta}d"
        dayDelta > 1L -> "+${dayDelta}d"
        else -> null
      }
      val crossesMidnight = startZdt.toLocalDate() != endZdt.minusSeconds(1).toLocalDate()
      val status = evaluateIntervalStatus(
        startInstant = startInstant,
        endInstant = endInstant,
        zoneId = zoneId,
        schedule = schedule,
      )

      ParticipantSlotDetail(
        city = city,
        startZdt = startZdt,
        endZdt = endZdt,
        startTimeFormatted = startFormatted,
        endTimeFormatted = endFormatted,
        timeRangeFormatted = "$startFormatted – $endFormatted",
        localDateFormatted = startZdt.format(shortDateFormatter),
        dayOfWeek = startZdt.format(dayOfWeekFormatter),
        dayDeltaFromAnchorDate = dayDelta,
        relativeDayLabel = relativeDayLabel,
        crossesMidnight = crossesMidnight,
        timeZoneAbbreviation = abbr,
        utcOffsetFormatted = utcOffset,
        offsetSummary = offsetSummary,
        isDaytime = TimeZoneUtils.isDaytimeHour(startZdt.hour),
        status = status,
        scheduleUsed = schedule,
      )
    }

    val workingCount = details.count { it.status == ParticipantSlotStatus.WORKING_HOURS }
    val extendedCount = details.count { it.status == ParticipantSlotStatus.EXTENDED_HOURS }
    val inconvenientCount = details.count { it.status == ParticipantSlotStatus.INCONVENIENT }
    val weekendCount = details.count { it.status == ParticipantSlotStatus.WEEKEND }
    val isFullOverlap = workingCount == details.size

    val comfortScore = computeComfortScore(details)

    return MeetingSlot(
      id = "${startInstant.epochSecond}_$durationMinutes",
      startInstant = startInstant,
      endInstant = endInstant,
      durationMinutes = durationMinutes,
      participants = details,
      isFullOverlap = isFullOverlap,
      inWorkingHoursCount = workingCount,
      extendedHoursCount = extendedCount,
      inconvenientCount = inconvenientCount,
      weekendCount = weekendCount,
      comfortScore = comfortScore,
    )
  }

  private fun evaluateIntervalStatus(
    startInstant: Instant,
    endInstant: Instant,
    zoneId: ZoneId,
    schedule: BusinessHoursSchedule,
  ): ParticipantSlotStatus {
    val lastActiveInstant = if (endInstant.isAfter(startInstant)) {
      endInstant.minusSeconds(1)
    } else {
      startInstant
    }

    val checkpoints = buildList {
      add(startInstant)
      var probe = startInstant.plus(30, ChronoUnit.MINUTES)
      while (probe.isBefore(lastActiveInstant)) {
        add(probe)
        probe = probe.plus(30, ChronoUnit.MINUTES)
      }
      if (lastActiveInstant != startInstant) {
        add(lastActiveInstant)
      }
    }

    val statuses = checkpoints.map { cp ->
      BusinessHoursUtils.evaluateStatus(cp.atZone(zoneId), schedule)
    }

    if (statuses.all { it == BusinessHoursStatus.OPEN }) {
      return ParticipantSlotStatus.WORKING_HOURS
    }
    if (statuses.any { it == BusinessHoursStatus.WEEKEND }) {
      return ParticipantSlotStatus.WEEKEND
    }

    val allWithinExtendedWakingHours = checkpoints.all { cp ->
      val localTime = cp.atZone(zoneId).toLocalTime()
      val minutesOfDay = localTime.hour * 60 + localTime.minute
      minutesOfDay in (EXTENDED_START_HOUR * 60) until (EXTENDED_END_HOUR * 60)
    }
    val crossesMidnight = startInstant.atZone(zoneId).toLocalDate() !=
      lastActiveInstant.atZone(zoneId).toLocalDate()

    return if (allWithinExtendedWakingHours && !crossesMidnight) {
      ParticipantSlotStatus.EXTENDED_HOURS
    } else {
      ParticipantSlotStatus.INCONVENIENT
    }
  }

  private fun computeComfortScore(details: List<ParticipantSlotDetail>): Int {
    if (details.isEmpty()) return 0
    var score = 0
    for (detail in details) {
      score += when (detail.status) {
        ParticipantSlotStatus.WORKING_HOURS -> 100
        ParticipantSlotStatus.EXTENDED_HOURS -> 40
        ParticipantSlotStatus.INCONVENIENT -> -80
        ParticipantSlotStatus.WEEKEND -> -100
      }
      if (detail.crossesMidnight && detail.status != ParticipantSlotStatus.WORKING_HOURS) {
        score -= 15
      }
      // Prefer times near the middle of each participant's workday
      val schedule = detail.scheduleUsed
      val startMin = schedule.startHour * 60 + schedule.startMinute
      val endMin = schedule.endHour * 60 + schedule.endMinute
      val spanMinutes = if (endMin > startMin) {
        endMin - startMin
      } else {
        (24 * 60 - startMin) + endMin
      }.coerceAtLeast(60)
      val midScheduleMin = (startMin + spanMinutes / 2) % (24 * 60)
      val meetingMidZdt = detail.startZdt.plusMinutes(
        Duration.between(detail.startZdt.toInstant(), detail.endZdt.toInstant()).toMinutes() / 2,
      )
      val meetingMidMin = meetingMidZdt.hour * 60 + meetingMidZdt.minute
      val rawDiff = abs(meetingMidMin - midScheduleMin)
      val circularDiff = minOf(rawDiff, 24 * 60 - rawDiff)
      score -= circularDiff / 20
    }
    return score
  }

  fun formatDurationLabel(durationMinutes: Int): String {
    val hours = durationMinutes / 60
    val mins = durationMinutes % 60
    return when {
      hours > 0 && mins > 0 -> "${hours}h ${mins}m"
      hours > 0 -> "${hours}h"
      else -> "${mins}m"
    }
  }

  fun formatDateDisplay(
    date: LocalDate,
    locale: Locale = Locale.getDefault(),
  ): String = date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", locale))

  fun formatShareableSchedule(
    slot: MeetingSlot,
    anchorDate: LocalDate,
    locale: Locale = Locale.getDefault(),
  ): String {
    val fullDate = anchorDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", locale))
    val durationText = "${slot.durationMinutes} min"
    return buildString {
      appendLine("World Clock Meeting Plan")
      appendLine("$fullDate • $durationText")
      appendLine()
      slot.participants.forEach { p ->
        val dayNote = buildList {
          if (p.relativeDayLabel != null) add(p.relativeDayLabel)
          if (p.crossesMidnight) add("crosses midnight")
        }.joinToString(", ")
        val statusNote = when (p.status) {
          ParticipantSlotStatus.WORKING_HOURS -> ""
          ParticipantSlotStatus.EXTENDED_HOURS -> " [Outside working hours]"
          ParticipantSlotStatus.INCONVENIENT -> " [Inconvenient time]"
          ParticipantSlotStatus.WEEKEND -> " [Weekend]"
        }
        val daySuffix = if (dayNote.isNotEmpty()) " ($dayNote)" else ""
        appendLine(
          "• ${p.city.name}, ${p.city.country}: ${p.timeRangeFormatted}$daySuffix — ${p.offsetSummary}$statusNote",
        )
      }
    }.trimEnd()
  }
}
