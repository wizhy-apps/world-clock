package `in`.wizhy.worldclock.util

import `in`.wizhy.worldclock.data.TimeFormatPreference
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

enum class RelativeDay {
  YESTERDAY,
  TODAY,
  TOMORROW,
}

sealed interface CityTimeResult {
  data class Valid(
    val timeDigits: String,
    val amPmMarker: String?,
    val fullFormattedTime: String,
    val dayOfWeek: String,
    val formattedDate: String,
    val timeZoneAbbreviation: String,
    val utcOffsetFormatted: String,
    val offsetSummary: String,
    val relativeTimeDiff: String,
    val relativeDay: RelativeDay,
    val isDaytime: Boolean,
    val localHour: Int,
    val isDstActive: Boolean,
    val zonedDateTime: ZonedDateTime,
  ) : CityTimeResult

  data class Invalid(
    val timeZoneId: String,
  ) : CityTimeResult
}

data class LocalClockSnapshot(
  val timeDigits: String,
  val amPmMarker: String?,
  val fullFormattedTime: String,
  val dayAndDate: String,
  val zoneDisplayName: String,
  val timeZoneAbbreviation: String,
  val utcOffsetFormatted: String,
  val isDaytime: Boolean,
  val localHour: Int,
  val localMinute: Int,
  val localSecond: Int = 0,
)

/**
 * Authoritative time-zone utility powered exclusively by java.time (IANA Time Zone Database).
 * Never uses manually hard-coded UTC offsets.
 */
object TimeZoneUtils {

  private const val TYP_MINUS = "\u2212"

  private val formatterCache = ConcurrentHashMap<Pair<String, Locale>, DateTimeFormatter>()

  internal fun cachedFormatter(pattern: String, locale: Locale): DateTimeFormatter =
    formatterCache.getOrPut(pattern to locale) { DateTimeFormatter.ofPattern(pattern, locale) }

  private val canonicalZoneIds: List<String> by lazy {
    val allowedPrefixes = setOf(
      "Africa/",
      "America/",
      "Antarctica/",
      "Asia/",
      "Atlantic/",
      "Australia/",
      "Europe/",
      "Indian/",
      "Pacific/",
    )
    ZoneId.getAvailableZoneIds()
      .asSequence()
      .filter { id ->
        id == "UTC" || allowedPrefixes.any { prefix -> id.startsWith(prefix) }
      }
      .sorted()
      .toList()
  }

  fun resolveIs24Hour(
    preference: TimeFormatPreference,
    deviceIs24Hour: Boolean,
  ): Boolean = when (preference) {
    TimeFormatPreference.DEVICE_DEFAULT -> deviceIs24Hour
    TimeFormatPreference.HOUR_12 -> false
    TimeFormatPreference.HOUR_24 -> true
  }

  fun computeCityTime(
    timeZoneId: String,
    instant: Instant = Instant.now(),
    use24Hour: Boolean,
    localZoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
    showSeconds: Boolean = false,
  ): CityTimeResult {
    val zoneId = parseZoneIdOrNull(timeZoneId) ?: return CityTimeResult.Invalid(timeZoneId)
    val cityZdt = instant.atZone(zoneId)
    val localZdt = instant.atZone(localZoneId)

    val (digits, amPm, fullTime) = formatClockTime(cityZdt, use24Hour, locale, showSeconds)
    val dayOfWeek = cityZdt.format(cachedFormatter("EEEE", locale))
    val formattedDate = cityZdt.format(cachedFormatter("MMM d, yyyy", locale))

    val utcOffset = cityZdt.offset
    val utcOffsetFormatted = formatUtcOffset(utcOffset)
    val abbreviation = resolveZoneAbbreviation(cityZdt, zoneId, locale)
    val offsetSummary = when {
      abbreviation.equals("UTC", ignoreCase = true) && utcOffset == ZoneOffset.UTC ->
        "UTC • UTC+00:00"
      abbreviation.isNotEmpty() && !isNumericOffsetAbbreviation(abbreviation) ->
        "$abbreviation • $utcOffsetFormatted"
      else -> utcOffsetFormatted
    }

    val diffSeconds = Duration.between(
      localZdt.toLocalDateTime(),
      cityZdt.toLocalDateTime(),
    ).seconds.toInt()
    val relativeDiff = formatRelativeOffsetDiff(diffSeconds)
    val dayDelta = ChronoUnit.DAYS.between(localZdt.toLocalDate(), cityZdt.toLocalDate())
    val relativeDay = when {
      dayDelta > 0 -> RelativeDay.TOMORROW
      dayDelta < 0 -> RelativeDay.YESTERDAY
      else -> RelativeDay.TODAY
    }

    val hour = cityZdt.hour
    val isDaytime = isDaytimeHour(hour)
    val isDst = try {
      zoneId.rules.isDaylightSavings(instant)
    } catch (_: Exception) {
      false
    }

    return CityTimeResult.Valid(
      timeDigits = digits,
      amPmMarker = amPm,
      fullFormattedTime = fullTime,
      dayOfWeek = dayOfWeek,
      formattedDate = formattedDate,
      timeZoneAbbreviation = abbreviation,
      utcOffsetFormatted = utcOffsetFormatted,
      offsetSummary = offsetSummary,
      relativeTimeDiff = relativeDiff,
      relativeDay = relativeDay,
      isDaytime = isDaytime,
      localHour = hour,
      isDstActive = isDst,
      zonedDateTime = cityZdt,
    )
  }

  fun computeLocalClock(
    instant: Instant = Instant.now(),
    use24Hour: Boolean,
    localZoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
    showSeconds: Boolean = false,
  ): LocalClockSnapshot {
    val zdt = instant.atZone(localZoneId)
    val (digits, amPm, fullTime) = formatClockTime(zdt, use24Hour, locale, showSeconds)
    val dayAndDate = zdt.format(cachedFormatter("EEEE, MMM d, yyyy", locale))
    val utcOffsetFormatted = formatUtcOffset(zdt.offset)
    val abbreviation = resolveZoneAbbreviation(zdt, localZoneId, locale)
    val zoneDisplayName = formatReadableZoneName(localZoneId, zdt, locale)
    return LocalClockSnapshot(
      timeDigits = digits,
      amPmMarker = amPm,
      fullFormattedTime = fullTime,
      dayAndDate = dayAndDate,
      zoneDisplayName = zoneDisplayName,
      timeZoneAbbreviation = abbreviation,
      utcOffsetFormatted = utcOffsetFormatted,
      isDaytime = isDaytimeHour(zdt.hour),
      localHour = zdt.hour,
      localMinute = zdt.minute,
      localSecond = zdt.second,
    )
  }

  fun parseZoneIdOrNull(timeZoneId: String): ZoneId? {
    val trimmed = timeZoneId.trim()
    if (trimmed.isEmpty()) return null
    return try {
      ZoneId.of(trimmed)
    } catch (_: Exception) {
      null
    }
  }

  fun isDaytimeHour(hour24: Int): Boolean = hour24 in 6..17

  fun formatUtcOffset(offset: ZoneOffset): String {
    val totalSeconds = offset.totalSeconds
    if (totalSeconds == 0) {
      return "UTC+00:00"
    }
    val sign = if (totalSeconds >= 0) "+" else TYP_MINUS
    val absSeconds = abs(totalSeconds)
    val hours = absSeconds / 3600
    val minutes = (absSeconds % 3600) / 60
    return String.format(Locale.US, "UTC%s%02d:%02d", sign, hours, minutes)
  }

  fun formatRelativeOffsetDiff(diffSeconds: Int): String {
    if (diffSeconds == 0) return "Same time"
    val direction = if (diffSeconds > 0) "ahead" else "behind"
    val absMinutes = abs(diffSeconds) / 60
    val hours = absMinutes / 60
    val minutes = absMinutes % 60
    return when {
      hours > 0 && minutes > 0 -> "${hours}h ${minutes}m $direction"
      hours > 0 -> "${hours}h $direction"
      else -> "${minutes}m $direction"
    }
  }

  /**
   * Computes milliseconds until the next clock boundary (minute or second when seconds are enabled)
   * for battery-efficient foreground ticks.
   */
  fun millisUntilNextTick(
    showSeconds: Boolean,
    now: Instant = Instant.now(),
  ): Long {
    if (!showSeconds) return millisUntilNextMinute(now)
    val millisIntoSecond = now.toEpochMilli() % 1_000L
    val remaining = 1_000L - millisIntoSecond
    return if (remaining <= 0L) 1_000L else remaining + 25L
  }

  /**
   * Computes milliseconds until the next top-of-minute boundary for battery-efficient clock ticks.
   */
  fun millisUntilNextMinute(now: Instant = Instant.now()): Long {
    val millisIntoMinute = now.toEpochMilli() % 60_000L
    val remaining = 60_000L - millisIntoMinute
    return if (remaining <= 0L) 60_000L else remaining + 50L
  }

  fun formatLocalTime(
    localTime: LocalTime,
    use24Hour: Boolean,
    locale: Locale = Locale.getDefault(),
  ): String {
    return if (use24Hour) {
      localTime.format(cachedFormatter("HH:mm", locale))
    } else {
      val digits = localTime.format(cachedFormatter("hh:mm", locale))
      val amPm = localTime.format(cachedFormatter("a", locale)).uppercase(locale)
      "$digits $amPm"
    }
  }

  fun formatClockTime(
    zdt: ZonedDateTime,
    use24Hour: Boolean,
    locale: Locale = Locale.getDefault(),
    showSeconds: Boolean = false,
  ): Triple<String, String?, String> {
    return if (use24Hour) {
      val pattern = if (showSeconds) "HH:mm:ss" else "HH:mm"
      val digits = zdt.format(cachedFormatter(pattern, locale))
      Triple(digits, null, digits)
    } else {
      val pattern = if (showSeconds) "hh:mm:ss" else "hh:mm"
      val digits = zdt.format(cachedFormatter(pattern, locale))
      val amPm = zdt.format(cachedFormatter("a", locale)).uppercase(locale)
      Triple(digits, amPm, "$digits $amPm")
    }
  }

  /**
   * Formats a city's current local time for clipboard copy using the exact instant of the action.
   * Example:
   * New York, United States
   * Wednesday, November 26, 2026
   * 08:45 PM EST (UTC−05:00)
   */
  fun formatCityTimeForCopy(
    cityName: String,
    country: String,
    timeZoneId: String,
    instant: Instant = Instant.now(),
    use24Hour: Boolean,
    locale: Locale = Locale.getDefault(),
  ): String? {
    val result = computeCityTime(
      timeZoneId = timeZoneId,
      instant = instant,
      use24Hour = use24Hour,
      locale = locale,
      showSeconds = false,
    ) as? CityTimeResult.Valid ?: return null

    val fullDate = result.zonedDateTime.format(
      cachedFormatter("EEEE, MMMM d, yyyy", locale),
    )
    val zoneLabel = formatZoneForText(result)
    val locationLine = if (country.isNotBlank()) "$cityName, $country" else cityName
    return buildString {
      appendLine(locationLine)
      appendLine(fullDate)
      append("${result.fullFormattedTime} $zoneLabel")
    }
  }

  /**
   * Formats a city's current local time for Android Sharesheet using the exact instant of the action.
   * Example:
   * Current time in London, United Kingdom: 02:45 PM GMT (UTC+00:00), Wednesday, November 26, 2026.
   */
  fun formatCityTimeForShare(
    cityName: String,
    country: String,
    timeZoneId: String,
    instant: Instant = Instant.now(),
    use24Hour: Boolean,
    locale: Locale = Locale.getDefault(),
  ): String? {
    val result = computeCityTime(
      timeZoneId = timeZoneId,
      instant = instant,
      use24Hour = use24Hour,
      locale = locale,
      showSeconds = false,
    ) as? CityTimeResult.Valid ?: return null

    val fullDate = result.zonedDateTime.format(
      cachedFormatter("EEEE, MMMM d, yyyy", locale),
    )
    val zoneLabel = formatZoneForText(result)
    val location = if (country.isNotBlank()) "$cityName, $country" else cityName
    return "Current time in $location: ${result.fullFormattedTime} $zoneLabel, $fullDate."
  }

  private fun formatZoneForText(result: CityTimeResult.Valid): String {
    val abbr = result.timeZoneAbbreviation
    return if (abbr.isNotBlank() && !isNumericOffsetAbbreviation(abbr)) {
      "$abbr (${result.utcOffsetFormatted})"
    } else {
      "(${result.utcOffsetFormatted})"
    }
  }

  private fun resolveZoneAbbreviation(
    zdt: ZonedDateTime,
    zoneId: ZoneId,
    locale: Locale,
  ): String {
    if (zoneId.id.equals("UTC", ignoreCase = true) || zoneId.id.equals("Etc/UTC", ignoreCase = true)) {
      return "UTC"
    }
    return try {
      val formatted = zdt.format(cachedFormatter("zzz", locale))
      if (formatted.isNotBlank()) formatted else zoneId.getDisplayName(TextStyle.SHORT, locale)
    } catch (_: Exception) {
      ""
    }
  }

  private fun isNumericOffsetAbbreviation(abbreviation: String): Boolean {
    val upper = abbreviation.uppercase(Locale.US)
    return upper.startsWith("GMT+") ||
      upper.startsWith("GMT-") ||
      upper.startsWith("GMT\u2212") ||
      upper.startsWith("UTC+") ||
      upper.startsWith("UTC-") ||
      upper.startsWith("UTC\u2212")
  }

  fun getAvailableCanonicalZoneIds(): List<String> = canonicalZoneIds

  private fun formatReadableZoneName(
    zoneId: ZoneId,
    zdt: ZonedDateTime,
    locale: Locale,
  ): String {
    val id = zoneId.id
    if (id.contains("/")) {
      return id.substringAfterLast("/").replace('_', ' ')
    }
    return try {
      zdt.format(cachedFormatter("zzzz", locale))
    } catch (_: Exception) {
      id
    }
  }
}
