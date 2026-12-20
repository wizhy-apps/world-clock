package `in`.wizhy.worldclock.util

import `in`.wizhy.worldclock.data.City
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class DstOffsetOption(
  val offset: ZoneOffset,
  val zonedDateTime: ZonedDateTime,
  val abbreviation: String,
  val utcOffsetFormatted: String,
  val isDaylightSavings: Boolean,
  val isEarlierOccurrence: Boolean,
) {
  val labelSummary: String
    get() = if (abbreviation.isNotBlank()) {
      "$abbreviation ($utcOffsetFormatted)"
    } else {
      utcOffsetFormatted
    }
}

data class DstOverlapContext(
  val earlierOption: DstOffsetOption,
  val laterOption: DstOffsetOption,
  val selectedOffset: ZoneOffset,
)

data class ConvertedDestination(
  val city: City,
  val timeDigits: String,
  val amPmMarker: String?,
  val fullFormattedTime: String,
  val dayOfWeek: String,
  val formattedDate: String,
  val timeZoneAbbreviation: String,
  val utcOffsetFormatted: String,
  val offsetSummary: String,
  val relativeTimeDiff: String,
  val dayDeltaFromSource: Long,
  val relativeDay: RelativeDay,
  val isDaytime: Boolean,
  val isDstActive: Boolean,
  val zonedDateTime: ZonedDateTime,
)

sealed interface ConversionResult {
  data class Converted(
    val sourceCity: City,
    val sourceZonedDateTime: ZonedDateTime,
    val sourceFormattedTime: String,
    val sourceDayOfWeek: String,
    val sourceFormattedDate: String,
    val sourceOffsetSummary: String,
    val sourceIsDst: Boolean,
    val resolvedInstant: Instant,
    val destinations: List<ConvertedDestination>,
    val overlapContext: DstOverlapContext? = null,
  ) : ConversionResult

  data class DstGap(
    val sourceCity: City,
    val attemptedDateTime: LocalDateTime,
    val transitionBeforeTimeFormatted: String,
    val transitionAfterTimeFormatted: String,
    val offsetBeforeFormatted: String,
    val offsetAfterFormatted: String,
    val suggestedValidDateTime: LocalDateTime,
    val suggestedValidTimeFormatted: String,
  ) : ConversionResult

  data class DstOverlapPendingChoice(
    val sourceCity: City,
    val attemptedDateTime: LocalDateTime,
    val earlierOption: DstOffsetOption,
    val laterOption: DstOffsetOption,
  ) : ConversionResult

  data class InvalidZone(
    val timeZoneId: String,
  ) : ConversionResult
}

/**
 * Pure offline Time Zone Converter powered exclusively by java.time (ZoneId, LocalDateTime,
 * ZonedDateTime, ZoneRules, ZoneOffset, Instant) and delegating formatting to TimeZoneUtils.
 * Explicitly detects and surfaces DST spring-forward gaps and fall-back overlaps.
 */
object TimeConverterUtils {

  const val MAX_DESTINATIONS = 10

  fun resolveInitialCities(
    savedCities: List<City>,
    popularCities: List<City>,
    defaultDestinationCount: Int = 4,
  ): Pair<City, List<City>> {
    val allOrdered = LinkedHashMap<String, City>()
    savedCities.forEach { allOrdered[it.id] = it }
    val preferred = listOf("new_delhi", "london", "new_york", "tokyo", "dubai", "sydney")
    preferred.forEach { id ->
      popularCities.firstOrNull { it.id == id }?.let { allOrdered.putIfAbsent(it.id, it) }
    }
    popularCities.forEach { allOrdered.putIfAbsent(it.id, it) }

    val list = allOrdered.values.toList()
    val source = list.first()
    val destinations = list.drop(1).take(defaultDestinationCount)
    return source to destinations
  }

  fun convert(
    sourceCity: City,
    sourceDate: LocalDate,
    sourceTime: LocalTime,
    destinationCities: List<City>,
    use24Hour: Boolean,
    selectedOverlapOffset: ZoneOffset? = null,
    locale: Locale = Locale.getDefault(),
  ): ConversionResult {
    val sourceZone = TimeZoneUtils.parseZoneIdOrNull(sourceCity.timeZoneId)
      ?: return ConversionResult.InvalidZone(sourceCity.timeZoneId)

    val cleanTime = LocalTime.of(sourceTime.hour, sourceTime.minute)
    val localDateTime = LocalDateTime.of(sourceDate, cleanTime)
    val rules = sourceZone.rules
    val validOffsets = rules.getValidOffsets(localDateTime)

    // 1. DST Spring-Forward Gap (nonexistent local wall time)
    if (validOffsets.isEmpty()) {
      val transition = rules.getTransition(localDateTime)
      val beforeDt = transition?.dateTimeBefore ?: localDateTime
      val afterDt = transition?.dateTimeAfter ?: localDateTime.plusHours(1)
      val offsetBefore = transition?.offsetBefore ?: rules.getOffset(localDateTime.minusHours(2).toInstant(ZoneOffset.UTC))
      val offsetAfter = transition?.offsetAfter ?: rules.getOffset(localDateTime.plusHours(2).toInstant(ZoneOffset.UTC))

      return ConversionResult.DstGap(
        sourceCity = sourceCity,
        attemptedDateTime = localDateTime,
        transitionBeforeTimeFormatted = TimeZoneUtils.formatLocalTime(beforeDt.toLocalTime(), use24Hour, locale),
        transitionAfterTimeFormatted = TimeZoneUtils.formatLocalTime(afterDt.toLocalTime(), use24Hour, locale),
        offsetBeforeFormatted = TimeZoneUtils.formatUtcOffset(offsetBefore),
        offsetAfterFormatted = TimeZoneUtils.formatUtcOffset(offsetAfter),
        suggestedValidDateTime = afterDt,
        suggestedValidTimeFormatted = TimeZoneUtils.formatLocalTime(afterDt.toLocalTime(), use24Hour, locale),
      )
    }

    // 2. DST Fall-Back Overlap (ambiguous local wall time occurs twice)
    var overlapContext: DstOverlapContext? = null
    val resolvedOffset: ZoneOffset = if (validOffsets.size == 2) {
      val earlierOpt = buildOffsetOption(
        localDateTime = localDateTime,
        zoneId = sourceZone,
        offset = validOffsets[0],
        isEarlier = true,
        locale = locale,
      )
      val laterOpt = buildOffsetOption(
        localDateTime = localDateTime,
        zoneId = sourceZone,
        offset = validOffsets[1],
        isEarlier = false,
        locale = locale,
      )
      val chosen = selectedOverlapOffset?.takeIf { it == earlierOpt.offset || it == laterOpt.offset }
      if (chosen == null) {
        return ConversionResult.DstOverlapPendingChoice(
          sourceCity = sourceCity,
          attemptedDateTime = localDateTime,
          earlierOption = earlierOpt,
          laterOption = laterOpt,
        )
      }
      overlapContext = DstOverlapContext(
        earlierOption = earlierOpt,
        laterOption = laterOpt,
        selectedOffset = chosen,
      )
      chosen
    } else {
      validOffsets.first()
    }

    // 3. Unambiguous (or user-resolved) Instant conversion
    val sourceZdt = ZonedDateTime.ofLocal(localDateTime, sourceZone, resolvedOffset)
    val instant = sourceZdt.toInstant()

    val sourceInfo = TimeZoneUtils.computeCityTime(
      timeZoneId = sourceCity.timeZoneId,
      instant = instant,
      use24Hour = use24Hour,
      localZoneId = sourceZone,
      locale = locale,
    ) as? CityTimeResult.Valid
      ?: return ConversionResult.InvalidZone(sourceCity.timeZoneId)

    val convertedDestinations = destinationCities
      .take(MAX_DESTINATIONS)
      .mapNotNull { dest ->
        val destResult = TimeZoneUtils.computeCityTime(
          timeZoneId = dest.timeZoneId,
          instant = instant,
          use24Hour = use24Hour,
          localZoneId = sourceZone,
          locale = locale,
        ) as? CityTimeResult.Valid ?: return@mapNotNull null

        val dayDelta = ChronoUnit.DAYS.between(
          sourceZdt.toLocalDate(),
          destResult.zonedDateTime.toLocalDate(),
        )
        ConvertedDestination(
          city = dest,
          timeDigits = destResult.timeDigits,
          amPmMarker = destResult.amPmMarker,
          fullFormattedTime = destResult.fullFormattedTime,
          dayOfWeek = destResult.dayOfWeek,
          formattedDate = destResult.formattedDate,
          timeZoneAbbreviation = destResult.timeZoneAbbreviation,
          utcOffsetFormatted = destResult.utcOffsetFormatted,
          offsetSummary = destResult.offsetSummary,
          relativeTimeDiff = destResult.relativeTimeDiff,
          dayDeltaFromSource = dayDelta,
          relativeDay = destResult.relativeDay,
          isDaytime = destResult.isDaytime,
          isDstActive = destResult.isDstActive,
          zonedDateTime = destResult.zonedDateTime,
        )
      }

    return ConversionResult.Converted(
      sourceCity = sourceCity,
      sourceZonedDateTime = sourceZdt,
      sourceFormattedTime = sourceInfo.fullFormattedTime,
      sourceDayOfWeek = sourceInfo.dayOfWeek,
      sourceFormattedDate = sourceInfo.formattedDate,
      sourceOffsetSummary = sourceInfo.offsetSummary,
      sourceIsDst = sourceInfo.isDstActive,
      resolvedInstant = instant,
      destinations = convertedDestinations,
      overlapContext = overlapContext,
    )
  }

  fun parseManualTimeOrNull(
    hourText: String,
    minuteText: String,
    use24Hour: Boolean,
    isPm: Boolean = false,
  ): LocalTime? {
    val rawHour = hourText.trim().toIntOrNull() ?: return null
    val rawMinute = minuteText.trim().toIntOrNull() ?: return null
    if (rawMinute !in 0..59) return null

    val hour24 = if (use24Hour) {
      if (rawHour !in 0..23) return null
      rawHour
    } else {
      if (rawHour !in 1..12) return null
      when {
        rawHour == 12 && !isPm -> 0
        rawHour == 12 && isPm -> 12
        isPm -> rawHour + 12
        else -> rawHour
      }
    }
    return LocalTime.of(hour24, rawMinute)
  }

  fun formatRelativeDayTag(dayDelta: Long): String = when {
    dayDelta == -1L -> "Yesterday"
    dayDelta == 0L -> "Today"
    dayDelta == 1L -> "Tomorrow"
    dayDelta < -1L -> "${dayDelta} days"
    else -> "+${dayDelta} days"
  }

  fun formatDateDisplay(
    date: LocalDate,
    locale: Locale = Locale.getDefault(),
  ): String = date.format(DateTimeFormatter.ofPattern("EEE, d MMMM yyyy", locale))

  fun formatShareableConversion(
    result: ConversionResult.Converted,
    locale: Locale = Locale.getDefault(),
  ): String {
    val sourceDateFull = result.sourceZonedDateTime.format(
      DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", locale),
    )
    return buildString {
      appendLine("World Clock Time Conversion")
      appendLine(
        "From ${result.sourceCity.name}, ${result.sourceCity.country}: " +
          "${result.sourceFormattedTime} (${result.sourceOffsetSummary}), $sourceDateFull",
      )
      if (result.destinations.isNotEmpty()) {
        appendLine()
        result.destinations.forEach { dest ->
          val relDay = formatRelativeDayTag(dest.dayDeltaFromSource)
          appendLine(
            "• ${dest.city.name}, ${dest.city.country}: ${dest.fullFormattedTime} " +
              "($relDay, ${dest.dayOfWeek}, ${dest.formattedDate}) — ${dest.offsetSummary}",
          )
        }
      }
    }.trimEnd()
  }

  private fun buildOffsetOption(
    localDateTime: LocalDateTime,
    zoneId: ZoneId,
    offset: ZoneOffset,
    isEarlier: Boolean,
    locale: Locale,
  ): DstOffsetOption {
    val zdt = ZonedDateTime.ofLocal(localDateTime, zoneId, offset)
    val instant = zdt.toInstant()
    val info = TimeZoneUtils.computeCityTime(
      timeZoneId = zoneId.id,
      instant = instant,
      use24Hour = true,
      localZoneId = zoneId,
      locale = locale,
    ) as? CityTimeResult.Valid
    val isDst = try {
      zoneId.rules.isDaylightSavings(instant)
    } catch (_: Exception) {
      false
    }
    return DstOffsetOption(
      offset = offset,
      zonedDateTime = zdt,
      abbreviation = info?.timeZoneAbbreviation.orEmpty(),
      utcOffsetFormatted = TimeZoneUtils.formatUtcOffset(offset),
      isDaylightSavings = isDst,
      isEarlierOccurrence = isEarlier,
    )
  }
}
