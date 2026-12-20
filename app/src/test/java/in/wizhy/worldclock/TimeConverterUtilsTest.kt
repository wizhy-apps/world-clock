package `in`.wizhy.worldclock

import `in`.wizhy.worldclock.data.CityCatalog
import `in`.wizhy.worldclock.util.ConversionResult
import `in`.wizhy.worldclock.util.RelativeDay
import `in`.wizhy.worldclock.util.TimeConverterUtils
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeConverterUtilsTest {

  private fun city(id: String) =
    CityCatalog.allCities.first { it.id == id }

  @Test
  fun normalConversion_newDelhiToMultipleDestinations() {
    val result = TimeConverterUtils.convert(
      sourceCity = city("new_delhi"),
      sourceDate = LocalDate.of(2026, 11, 26),
      sourceTime = LocalTime.of(9, 0),
      destinationCities = listOf(
        city("london"),
        city("new_york"),
        city("tokyo"),
        city("dubai"),
        city("sydney"),
      ),
      use24Hour = true,
      locale = Locale.US,
    )

    assertTrue(result is ConversionResult.Converted)
    val converted = result as ConversionResult.Converted
    assertEquals("09:00", converted.sourceFormattedTime)
    assertEquals(5, converted.destinations.size)

    // Nov 26, 2026 09:00 IST (UTC+05:30) == 03:30 UTC
    val byId = converted.destinations.associateBy { it.city.id }
    assertEquals("03:30", byId["london"]!!.fullFormattedTime)
    assertEquals(RelativeDay.TODAY, byId["london"]!!.relativeDay)

    // New York EST (UTC-05:00): 22:30 previous day (Yesterday!)
    assertEquals("22:30", byId["new_york"]!!.fullFormattedTime)
    assertEquals(RelativeDay.YESTERDAY, byId["new_york"]!!.relativeDay)
    assertEquals(-1L, byId["new_york"]!!.dayDeltaFromSource)

    // Tokyo JST (UTC+09:00): 12:30 same day
    assertEquals("12:30", byId["tokyo"]!!.fullFormattedTime)
    assertEquals(RelativeDay.TODAY, byId["tokyo"]!!.relativeDay)

    // Dubai GST (UTC+04:00): 07:30 same day
    assertEquals("07:30", byId["dubai"]!!.fullFormattedTime)

    // Sydney AEDT (UTC+11:00 in Nov): 14:30 same day
    assertEquals("14:30", byId["sydney"]!!.fullFormattedTime)
  }

  @Test
  fun halfHourAndFortyFiveMinuteOffsets_convertAccurately() {
    // UTC 10:00 on Jan 15, 2026 -> New Delhi 15:30 (+05:30), Kathmandu 15:45 (+05:45), St. John's 06:30 (-03:30)
    val result = TimeConverterUtils.convert(
      sourceCity = city("utc"),
      sourceDate = LocalDate.of(2026, 1, 15),
      sourceTime = LocalTime.of(10, 0),
      destinationCities = listOf(city("new_delhi"), city("kathmandu"), city("st_johns")),
      use24Hour = true,
      locale = Locale.US,
    ) as ConversionResult.Converted

    val byId = result.destinations.associateBy { it.city.id }
    assertEquals("15:30", byId["new_delhi"]!!.fullFormattedTime)
    assertEquals("15:45", byId["kathmandu"]!!.fullFormattedTime)
    assertEquals("06:30", byId["st_johns"]!!.fullFormattedTime)
  }

  @Test
  fun midnightCrossingAndDifferentLocalDates_detectTomorrowAndYesterday() {
    // London 23:30 GMT on Nov 26, 2026 -> Tokyo 08:30 Tomorrow; New York 18:30 Today
    val result = TimeConverterUtils.convert(
      sourceCity = city("london"),
      sourceDate = LocalDate.of(2026, 11, 26),
      sourceTime = LocalTime.of(23, 30),
      destinationCities = listOf(city("tokyo"), city("new_york")),
      use24Hour = true,
      locale = Locale.US,
    ) as ConversionResult.Converted

    val byId = result.destinations.associateBy { it.city.id }
    assertEquals("08:30", byId["tokyo"]!!.fullFormattedTime)
    assertEquals(RelativeDay.TOMORROW, byId["tokyo"]!!.relativeDay)
    assertEquals(1L, byId["tokyo"]!!.dayDeltaFromSource)
    assertEquals("Nov 27, 2026", byId["tokyo"]!!.formattedDate)

    assertEquals("18:30", byId["new_york"]!!.fullFormattedTime)
    assertEquals(RelativeDay.TODAY, byId["new_york"]!!.relativeDay)
  }

  @Test
  fun dstSpringForwardGap_detectedExplicitlyWithoutSilentWrongConversion() {
    // Sunday March 8, 2026 02:30 AM does NOT exist in America/New_York (jumps 02:00 EST -> 03:00 EDT)
    val result = TimeConverterUtils.convert(
      sourceCity = city("new_york"),
      sourceDate = LocalDate.of(2026, 3, 8),
      sourceTime = LocalTime.of(2, 30),
      destinationCities = listOf(city("london")),
      use24Hour = true,
      locale = Locale.US,
    )

    assertTrue(result is ConversionResult.DstGap)
    val gap = result as ConversionResult.DstGap
    assertEquals("02:00", gap.transitionBeforeTimeFormatted)
    assertEquals("03:00", gap.transitionAfterTimeFormatted)
    assertEquals(LocalTime.of(3, 0), gap.suggestedValidDateTime.toLocalTime())
  }

  @Test
  fun dstFallBackOverlap_requiresChoiceAndProducesDistinctInstantsPerOffset() {
    val ny = city("new_york")
    val london = city("london")
    val date = LocalDate.of(2026, 11, 1) // US fall-back Sunday: 01:30 occurs twice
    val time = LocalTime.of(1, 30)

    // Without chosen offset -> explicit pending choice
    val pending = TimeConverterUtils.convert(
      sourceCity = ny,
      sourceDate = date,
      sourceTime = time,
      destinationCities = listOf(london),
      use24Hour = true,
      selectedOverlapOffset = null,
      locale = Locale.US,
    )
    assertTrue(pending is ConversionResult.DstOverlapPendingChoice)
    val overlap = pending as ConversionResult.DstOverlapPendingChoice
    assertEquals(ZoneOffset.ofHours(-4), overlap.earlierOption.offset)
    assertEquals(ZoneOffset.ofHours(-5), overlap.laterOption.offset)

    // Choosing 1st occurrence (EDT, UTC-04:00) -> 05:30 GMT in London
    val firstChoice = TimeConverterUtils.convert(
      sourceCity = ny,
      sourceDate = date,
      sourceTime = time,
      destinationCities = listOf(london),
      use24Hour = true,
      selectedOverlapOffset = overlap.earlierOption.offset,
      locale = Locale.US,
    ) as ConversionResult.Converted
    assertNotNull(firstChoice.overlapContext)
    assertEquals("05:30", firstChoice.destinations.first().fullFormattedTime)

    // Choosing 2nd occurrence (EST, UTC-05:00) -> 06:30 GMT in London (1 hour later!)
    val secondChoice = TimeConverterUtils.convert(
      sourceCity = ny,
      sourceDate = date,
      sourceTime = time,
      destinationCities = listOf(london),
      use24Hour = true,
      selectedOverlapOffset = overlap.laterOption.offset,
      locale = Locale.US,
    ) as ConversionResult.Converted
    assertEquals("06:30", secondChoice.destinations.first().fullFormattedTime)
    assertEquals(3600L, secondChoice.resolvedInstant.epochSecond - firstChoice.resolvedInstant.epochSecond)
  }

  @Test
  fun futureDateConversion_reflectsSummerDstCorrectly() {
    // July 15, 2027: London is BST (+01:00), New York is EDT (-04:00) -> 5h diff; Sydney is AEST (+10:00)
    val result = TimeConverterUtils.convert(
      sourceCity = city("london"),
      sourceDate = LocalDate.of(2027, 7, 15),
      sourceTime = LocalTime.of(14, 0),
      destinationCities = listOf(city("new_york"), city("sydney")),
      use24Hour = false,
      locale = Locale.US,
    ) as ConversionResult.Converted

    val byId = result.destinations.associateBy { it.city.id }
    assertEquals("09:00 AM", byId["new_york"]!!.fullFormattedTime)
    assertEquals("11:00 PM", byId["sydney"]!!.fullFormattedTime)
    assertTrue(result.sourceIsDst)
  }

  @Test
  fun manualTimeParsingAndShareableFormatting_workFor12hAnd24h() {
    assertEquals(LocalTime.of(0, 15), TimeConverterUtils.parseManualTimeOrNull("12", "15", use24Hour = false, isPm = false))
    assertEquals(LocalTime.of(12, 30), TimeConverterUtils.parseManualTimeOrNull("12", "30", use24Hour = false, isPm = true))
    assertEquals(LocalTime.of(21, 5), TimeConverterUtils.parseManualTimeOrNull("9", "05", use24Hour = false, isPm = true))
    assertEquals(LocalTime.of(23, 59), TimeConverterUtils.parseManualTimeOrNull("23", "59", use24Hour = true))
    assertNull(TimeConverterUtils.parseManualTimeOrNull("24", "00", use24Hour = true))
    assertNull(TimeConverterUtils.parseManualTimeOrNull("13", "00", use24Hour = false, isPm = false))

    val converted = TimeConverterUtils.convert(
      sourceCity = city("new_delhi"),
      sourceDate = LocalDate.of(2026, 11, 26),
      sourceTime = LocalTime.of(9, 0),
      destinationCities = listOf(city("london")),
      use24Hour = false,
      locale = Locale.US,
    ) as ConversionResult.Converted
    val shared = TimeConverterUtils.formatShareableConversion(converted, Locale.US)
    assertTrue(shared.contains("World Clock Time Conversion"))
    assertTrue(shared.contains("New Delhi, India"))
    assertTrue(shared.contains("London, United Kingdom"))
    assertTrue(shared.contains("09:00 AM"))
    assertTrue(shared.contains("03:30 AM"))
  }
}
