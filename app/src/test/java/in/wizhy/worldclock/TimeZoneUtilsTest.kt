package `in`.wizhy.worldclock

import `in`.wizhy.worldclock.data.CityCatalog
import `in`.wizhy.worldclock.data.TimeFormatPreference
import `in`.wizhy.worldclock.util.CityTimeResult
import `in`.wizhy.worldclock.util.RelativeDay
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeZoneUtilsTest {

  private val winterInstant = Instant.parse("2026-01-15T12:00:00Z")
  private val summerInstant = Instant.parse("2026-07-15T12:00:00Z")
  private val dateRolloverInstant = Instant.parse("2026-11-26T20:00:00Z")

  @Test
  fun allCatalogCitiesResolveToValidIanaTimeZones() {
    for (city in CityCatalog.allCities) {
      val result = TimeZoneUtils.computeCityTime(
        timeZoneId = city.timeZoneId,
        instant = winterInstant,
        use24Hour = true,
        localZoneId = ZoneId.of("UTC"),
        locale = Locale.US,
      )
      assertTrue(
        "Expected valid zone for ${city.name} (${city.timeZoneId})",
        result is CityTimeResult.Valid,
      )
    }
  }

  @Test
  fun required14ReferenceCitiesArePresentAndAccurate() {
    val requiredZones = mapOf(
      "New Delhi" to "Asia/Kolkata",
      "London" to "Europe/London",
      "New York" to "America/New_York",
      "Los Angeles" to "America/Los_Angeles",
      "Tokyo" to "Asia/Tokyo",
      "Dubai" to "Asia/Dubai",
      "Singapore" to "Asia/Singapore",
      "Sydney" to "Australia/Sydney",
      "Paris" to "Europe/Paris",
      "Toronto" to "America/Toronto",
      "Chicago" to "America/Chicago",
      "São Paulo" to "America/Sao_Paulo",
      "Honolulu" to "Pacific/Honolulu",
      "UTC" to "UTC",
    )

    for ((cityName, zoneId) in requiredZones) {
      val city = CityCatalog.allCities.firstOrNull {
        it.name == cityName && it.timeZoneId == zoneId
      }
      assertNotNull("Missing required city $cityName ($zoneId)", city)
      val result = TimeZoneUtils.computeCityTime(
        timeZoneId = zoneId,
        instant = winterInstant,
        use24Hour = true,
        localZoneId = ZoneId.of("UTC"),
        locale = Locale.US,
      )
      assertTrue(result is CityTimeResult.Valid)
    }
  }

  @Test
  fun handlesNorthernHemisphereDstForNewYorkAndLondon() {
    val nyWinter = TimeZoneUtils.computeCityTime(
      timeZoneId = "America/New_York",
      instant = winterInstant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    ) as CityTimeResult.Valid
    val nySummer = TimeZoneUtils.computeCityTime(
      timeZoneId = "America/New_York",
      instant = summerInstant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    ) as CityTimeResult.Valid

    assertEquals("UTC\u221205:00", nyWinter.utcOffsetFormatted)
    assertEquals("07:00", nyWinter.timeDigits)
    assertFalse(nyWinter.isDstActive)

    assertEquals("UTC\u221204:00", nySummer.utcOffsetFormatted)
    assertEquals("08:00", nySummer.timeDigits)
    assertTrue(nySummer.isDstActive)

    val londonWinter = TimeZoneUtils.computeCityTime(
      timeZoneId = "Europe/London",
      instant = winterInstant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    ) as CityTimeResult.Valid
    val londonSummer = TimeZoneUtils.computeCityTime(
      timeZoneId = "Europe/London",
      instant = summerInstant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    ) as CityTimeResult.Valid

    assertEquals("UTC+00:00", londonWinter.utcOffsetFormatted)
    assertFalse(londonWinter.isDstActive)
    assertEquals("UTC+01:00", londonSummer.utcOffsetFormatted)
    assertTrue(londonSummer.isDstActive)
  }

  @Test
  fun handlesSouthernHemisphereDstForSydney() {
    val sydneyJan = TimeZoneUtils.computeCityTime(
      timeZoneId = "Australia/Sydney",
      instant = winterInstant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    ) as CityTimeResult.Valid
    val sydneyJul = TimeZoneUtils.computeCityTime(
      timeZoneId = "Australia/Sydney",
      instant = summerInstant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    ) as CityTimeResult.Valid

    // January is Southern Hemisphere summer (AEDT UTC+11:00)
    assertEquals("UTC+11:00", sydneyJan.utcOffsetFormatted)
    assertTrue(sydneyJan.isDstActive)
    assertEquals("23:00", sydneyJan.timeDigits)

    // July is Southern Hemisphere winter (AEST UTC+10:00)
    assertEquals("UTC+10:00", sydneyJul.utcOffsetFormatted)
    assertFalse(sydneyJul.isDstActive)
    assertEquals("22:00", sydneyJul.timeDigits)
  }

  @Test
  fun handlesHalfHourAnd45MinuteOffsets() {
    val kolkata = TimeZoneUtils.computeCityTime(
      timeZoneId = "Asia/Kolkata",
      instant = winterInstant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    ) as CityTimeResult.Valid
    assertEquals("UTC+05:30", kolkata.utcOffsetFormatted)
    assertEquals("17:30", kolkata.timeDigits)
    assertEquals("5h 30m ahead", kolkata.relativeTimeDiff)

    val kathmandu = TimeZoneUtils.computeCityTime(
      timeZoneId = "Asia/Kathmandu",
      instant = winterInstant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    ) as CityTimeResult.Valid
    assertEquals("UTC+05:45", kathmandu.utcOffsetFormatted)
    assertEquals("17:45", kathmandu.timeDigits)
    assertEquals("5h 45m ahead", kathmandu.relativeTimeDiff)

    val chatham = TimeZoneUtils.computeCityTime(
      timeZoneId = "Pacific/Chatham",
      instant = summerInstant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    ) as CityTimeResult.Valid
    assertEquals("UTC+12:45", chatham.utcOffsetFormatted)
  }

  @Test
  fun handlesNonDstZonesConsistentlyAcrossSeasons() {
    val nonDstZones = listOf(
      "Asia/Tokyo" to "UTC+09:00",
      "Asia/Singapore" to "UTC+08:00",
      "Asia/Dubai" to "UTC+04:00",
      "Asia/Kolkata" to "UTC+05:30",
      "Pacific/Honolulu" to "UTC\u221210:00",
    )
    for ((zone, expectedOffset) in nonDstZones) {
      val jan = TimeZoneUtils.computeCityTime(zone, winterInstant, true, ZoneId.of("UTC"), Locale.US) as CityTimeResult.Valid
      val jul = TimeZoneUtils.computeCityTime(zone, summerInstant, true, ZoneId.of("UTC"), Locale.US) as CityTimeResult.Valid
      assertEquals(expectedOffset, jan.utcOffsetFormatted)
      assertEquals(expectedOffset, jul.utcOffsetFormatted)
      assertFalse(jan.isDstActive)
      assertFalse(jul.isDstActive)
    }
  }

  @Test
  fun handlesMidnightRolloverAndInternationalDateLine() {
    // 2026-11-26T20:00:00Z:
    // New York (UTC-5): Thursday, Nov 26, 2026 03:00 PM
    // Tokyo (UTC+9): Friday, Nov 27, 2026 05:00 AM (Tomorrow relative to NY)
    // Pago Pago (UTC-11): Thursday, Nov 26, 2026 09:00 AM
    // Kiritimati (UTC+14): Friday, Nov 27, 2026 10:00 AM
    val nyZone = ZoneId.of("America/New_York")

    val ny = TimeZoneUtils.computeCityTime("America/New_York", dateRolloverInstant, false, nyZone, Locale.US) as CityTimeResult.Valid
    val tokyo = TimeZoneUtils.computeCityTime("Asia/Tokyo", dateRolloverInstant, false, nyZone, Locale.US) as CityTimeResult.Valid
    val kiritimati = TimeZoneUtils.computeCityTime("Pacific/Kiritimati", dateRolloverInstant, true, ZoneId.of("Pacific/Pago_Pago"), Locale.US) as CityTimeResult.Valid

    assertEquals("Thursday", ny.dayOfWeek)
    assertEquals("Nov 26, 2026", ny.formattedDate)
    assertEquals("03:00 PM", ny.fullFormattedTime)
    assertEquals(RelativeDay.TODAY, ny.relativeDay)

    assertEquals("Friday", tokyo.dayOfWeek)
    assertEquals("Nov 27, 2026", tokyo.formattedDate)
    assertEquals("05:00 AM", tokyo.fullFormattedTime)
    assertEquals(RelativeDay.TOMORROW, tokyo.relativeDay)

    assertEquals("Friday", kiritimati.dayOfWeek)
    assertEquals("Nov 27, 2026", kiritimati.formattedDate)
    assertEquals("10:00", kiritimati.timeDigits)
    assertEquals(RelativeDay.TOMORROW, kiritimati.relativeDay)
  }

  @Test
  fun formats12HourAnd24HourCorrectly() {
    val instant = Instant.parse("2026-11-26T20:45:00Z")
    val format12 = TimeZoneUtils.computeCityTime("UTC", instant, use24Hour = false, localZoneId = ZoneId.of("UTC"), locale = Locale.US) as CityTimeResult.Valid
    val format24 = TimeZoneUtils.computeCityTime("UTC", instant, use24Hour = true, localZoneId = ZoneId.of("UTC"), locale = Locale.US) as CityTimeResult.Valid

    assertEquals("08:45", format12.timeDigits)
    assertEquals("PM", format12.amPmMarker)
    assertEquals("08:45 PM", format12.fullFormattedTime)

    assertEquals("20:45", format24.timeDigits)
    assertEquals(null, format24.amPmMarker)
    assertEquals("20:45", format24.fullFormattedTime)

    assertTrue(TimeZoneUtils.resolveIs24Hour(TimeFormatPreference.HOUR_24, deviceIs24Hour = false))
    assertFalse(TimeZoneUtils.resolveIs24Hour(TimeFormatPreference.HOUR_12, deviceIs24Hour = true))
    assertTrue(TimeZoneUtils.resolveIs24Hour(TimeFormatPreference.DEVICE_DEFAULT, deviceIs24Hour = true))
    assertFalse(TimeZoneUtils.resolveIs24Hour(TimeFormatPreference.DEVICE_DEFAULT, deviceIs24Hour = false))
  }

  @Test
  fun determinesDayAndNightAccurately() {
    assertFalse(TimeZoneUtils.isDaytimeHour(5))
    assertTrue(TimeZoneUtils.isDaytimeHour(6))
    assertTrue(TimeZoneUtils.isDaytimeHour(12))
    assertTrue(TimeZoneUtils.isDaytimeHour(17))
    assertFalse(TimeZoneUtils.isDaytimeHour(18))
    assertFalse(TimeZoneUtils.isDaytimeHour(0))
  }

  @Test
  fun handlesInvalidTimeZoneGracefullyWithoutCrashing() {
    val result = TimeZoneUtils.computeCityTime(
      timeZoneId = "Mars/Olympus_Mons",
      instant = winterInstant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    )
    assertTrue(result is CityTimeResult.Invalid)
  }

  @Test
  fun formatsOptionalSecondsAndTickIntervals() {
    val instant = Instant.parse("2026-11-26T20:45:37.250Z")
    val sec12 = TimeZoneUtils.computeCityTime(
      timeZoneId = "UTC",
      instant = instant,
      use24Hour = false,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
      showSeconds = true,
    ) as CityTimeResult.Valid
    val sec24 = TimeZoneUtils.computeCityTime(
      timeZoneId = "UTC",
      instant = instant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
      showSeconds = true,
    ) as CityTimeResult.Valid

    assertEquals("08:45:37", sec12.timeDigits)
    assertEquals("PM", sec12.amPmMarker)
    assertEquals("08:45:37 PM", sec12.fullFormattedTime)

    assertEquals("20:45:37", sec24.timeDigits)
    assertEquals(null, sec24.amPmMarker)
    assertEquals("20:45:37", sec24.fullFormattedTime)

    val localSnap = TimeZoneUtils.computeLocalClock(
      instant = instant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
      showSeconds = true,
    )
    assertEquals(37, localSnap.localSecond)
    assertEquals("20:45:37", localSnap.fullFormattedTime)

    val nextSecMs = TimeZoneUtils.millisUntilNextTick(showSeconds = true, now = instant)
    val nextMinMs = TimeZoneUtils.millisUntilNextTick(showSeconds = false, now = instant)
    assertTrue("Expected <= 1050ms for second tick, got $nextSecMs", nextSecMs in 700L..1050L)
    assertTrue("Expected > 20000ms for minute tick, got $nextMinMs", nextMinMs > 20_000L)
  }

  @Test
  fun calculatesAheadBehindAndRelativeDateAcrossDstAndOffsets() {
    val indiaZone = ZoneId.of("Asia/Kolkata")

    // Winter: NY is UTC-5, India is UTC+5:30 -> 10h 30m behind
    val nyWinterVsIndia = TimeZoneUtils.computeCityTime(
      timeZoneId = "America/New_York",
      instant = winterInstant,
      use24Hour = false,
      localZoneId = indiaZone,
      locale = Locale.US,
    ) as CityTimeResult.Valid
    assertEquals("10h 30m behind", nyWinterVsIndia.relativeTimeDiff)

    // Summer: NY is EDT (UTC-4), India stays UTC+5:30 -> 9h 30m behind (DST aware!)
    val nySummerVsIndia = TimeZoneUtils.computeCityTime(
      timeZoneId = "America/New_York",
      instant = summerInstant,
      use24Hour = false,
      localZoneId = indiaZone,
      locale = Locale.US,
    ) as CityTimeResult.Valid
    assertEquals("9h 30m behind", nySummerVsIndia.relativeTimeDiff)

    // Tokyo (UTC+9) vs India (UTC+5:30) -> 3h 30m ahead
    val tokyoVsIndia = TimeZoneUtils.computeCityTime(
      timeZoneId = "Asia/Tokyo",
      instant = winterInstant,
      use24Hour = false,
      localZoneId = indiaZone,
      locale = Locale.US,
    ) as CityTimeResult.Valid
    assertEquals("3h 30m ahead", tokyoVsIndia.relativeTimeDiff)

    // Kathmandu (UTC+5:45) vs India (UTC+5:30) -> 15m ahead
    val kathmanduVsIndia = TimeZoneUtils.computeCityTime(
      timeZoneId = "Asia/Kathmandu",
      instant = winterInstant,
      use24Hour = false,
      localZoneId = indiaZone,
      locale = Locale.US,
    ) as CityTimeResult.Valid
    assertEquals("15m ahead", kathmanduVsIndia.relativeTimeDiff)

    // Same zone -> Same time
    val indiaVsIndia = TimeZoneUtils.computeCityTime(
      timeZoneId = "Asia/Kolkata",
      instant = winterInstant,
      use24Hour = false,
      localZoneId = indiaZone,
      locale = Locale.US,
    ) as CityTimeResult.Valid
    assertEquals("Same time", indiaVsIndia.relativeTimeDiff)

    // Yesterday check: at 2026-11-26T20:00:00Z, Tokyo is Fri Nov 27 and NY is Thu Nov 26 (Yesterday vs Tokyo)
    val nyVsTokyo = TimeZoneUtils.computeCityTime(
      timeZoneId = "America/New_York",
      instant = dateRolloverInstant,
      use24Hour = false,
      localZoneId = ZoneId.of("Asia/Tokyo"),
      locale = Locale.US,
    ) as CityTimeResult.Valid
    assertEquals(RelativeDay.YESTERDAY, nyVsTokyo.relativeDay)
  }

  @Test
  fun formatsCityTimeForCopyAndShareAcrossFormatsAndDst() {
    val instantWinter = Instant.parse("2026-01-15T15:45:00Z")
    val instantSummer = Instant.parse("2026-07-15T15:45:00Z")

    val nyCopy12 = TimeZoneUtils.formatCityTimeForCopy(
      cityName = "New York",
      country = "United States",
      timeZoneId = "America/New_York",
      instant = instantWinter,
      use24Hour = false,
      locale = Locale.US,
    )
    assertNotNull(nyCopy12)
    assertTrue(nyCopy12!!.contains("New York, United States"))
    assertTrue(nyCopy12.contains("Thursday, January 15, 2026"))
    assertTrue(nyCopy12.contains("10:45 AM"))
    assertTrue(nyCopy12.contains("UTC\u221205:00"))

    val nyShare24Summer = TimeZoneUtils.formatCityTimeForShare(
      cityName = "New York",
      country = "United States",
      timeZoneId = "America/New_York",
      instant = instantSummer,
      use24Hour = true,
      locale = Locale.US,
    )
    assertNotNull(nyShare24Summer)
    assertTrue(nyShare24Summer!!.startsWith("Current time in New York, United States: 11:45 "))
    assertTrue(nyShare24Summer.contains("UTC\u221204:00"))
    assertTrue(nyShare24Summer.contains("Wednesday, July 15, 2026."))

    val invalidCopy = TimeZoneUtils.formatCityTimeForCopy(
      cityName = "Nowhere",
      country = "",
      timeZoneId = "Mars/Invalid",
      instant = instantWinter,
      use24Hour = true,
      locale = Locale.US,
    )
    assertEquals(null, invalidCopy)
  }
}
