package `in`.wizhy.worldclock

import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.data.CityRepository
import `in`.wizhy.worldclock.data.ClockStylePreference
import `in`.wizhy.worldclock.data.TimeFormatPreference
import `in`.wizhy.worldclock.data.UserPreferences
import `in`.wizhy.worldclock.util.BusinessHoursSchedule
import `in`.wizhy.worldclock.util.CityTimeResult
import `in`.wizhy.worldclock.util.ConversionResult
import `in`.wizhy.worldclock.util.MeetingPlannerUtils
import `in`.wizhy.worldclock.util.RelativeDay
import `in`.wizhy.worldclock.util.TimeConverterUtils
import `in`.wizhy.worldclock.util.TimeZoneUtils
import `in`.wizhy.worldclock.widget.WidgetDataRepository
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 7 mandatory 10-zone time-zone accuracy verification matrix.
 * Validates all 10 reference zones dynamically against JVM/Android java.time ZoneRules
 * across Northern & Southern Hemisphere DST transitions, non-integer offsets (+05:30, +05:45),
 * midnight rollovers, International Date Line crossings, converter, meeting planner, and widgets.
 */
class TimeZoneAccuracyMatrixTest {

  private val required10Zones = listOf(
    "Asia/Kolkata",
    "Europe/London",
    "America/New_York",
    "America/Los_Angeles",
    "Asia/Tokyo",
    "Asia/Dubai",
    "Asia/Kathmandu",
    "Australia/Sydney",
    "Pacific/Auckland",
    "UTC",
  )

  private val seasonalInstants = listOf(
    Instant.parse("2026-01-15T12:00:00Z"), // North winter / South summer
    Instant.parse("2026-03-08T07:30:00Z"), // US spring-forward day
    Instant.parse("2026-03-29T01:30:00Z"), // UK/Europe spring-forward day
    Instant.parse("2026-04-05T15:30:00Z"), // Sydney & Auckland autumn fall-back day
    Instant.parse("2026-07-15T12:00:00Z"), // North summer / South winter
    Instant.parse("2026-10-04T15:30:00Z"), // Sydney & Auckland spring-forward day
    Instant.parse("2026-11-26T23:30:00Z"), // Midnight rollover & Date Line crossing
    Instant.parse("2026-12-31T23:30:00Z"), // Year-end midnight rollover
  )

  @Test
  fun allTenRequiredZones_matchZoneRulesAcrossAllSeasonalAndTransitionInstants() {
    val referenceZones = listOf(
      ZoneId.of("UTC"),
      ZoneId.of("Asia/Kolkata"),
      ZoneId.of("America/Los_Angeles"),
      ZoneId.of("Pacific/Auckland"),
    )

    for (instant in seasonalInstants) {
      for (refZone in referenceZones) {
        val refZdt = instant.atZone(refZone)
        val refOffsetSec = refZone.rules.getOffset(instant).totalSeconds

        for (zoneStr in required10Zones) {
          val zoneId = ZoneId.of(zoneStr)
          val expectedZdt = instant.atZone(zoneId)
          val expectedOffset = zoneId.rules.getOffset(instant)
          val expectedDst = zoneId.rules.isDaylightSavings(instant)

          val result = TimeZoneUtils.computeCityTime(
            timeZoneId = zoneStr,
            instant = instant,
            use24Hour = true,
            localZoneId = refZone,
            locale = Locale.US,
          ) as CityTimeResult.Valid

          assertEquals("Zone $zoneStr at $instant", expectedZdt.toLocalDate(), result.zonedDateTime.toLocalDate())
          assertEquals("Hour $zoneStr at $instant", expectedZdt.hour, result.zonedDateTime.hour)
          assertEquals("Minute $zoneStr at $instant", expectedZdt.minute, result.zonedDateTime.minute)
          assertEquals("Offset $zoneStr at $instant", TimeZoneUtils.formatUtcOffset(expectedOffset), result.utcOffsetFormatted)
          assertEquals("DST $zoneStr at $instant", expectedDst, result.isDstActive)

          val expectedDiffText = TimeZoneUtils.formatRelativeOffsetDiff(expectedOffset.totalSeconds - refOffsetSec)
          assertEquals("Diff $zoneStr vs $refZone at $instant", expectedDiffText, result.relativeTimeDiff)

          val expectedRelDay = when {
            expectedZdt.toLocalDate().isAfter(refZdt.toLocalDate()) -> RelativeDay.TOMORROW
            expectedZdt.toLocalDate().isBefore(refZdt.toLocalDate()) -> RelativeDay.YESTERDAY
            else -> RelativeDay.TODAY
          }
          assertEquals("RelativeDay $zoneStr vs $refZone at $instant", expectedRelDay, result.relativeDay)
        }
      }
    }
  }

  @Test
  fun verifiesSpecialOffsetsAndSouthernHemisphereDstExplicitly() {
    val jan = Instant.parse("2026-01-15T12:00:00Z")
    val jul = Instant.parse("2026-07-15T12:00:00Z")

    // UTC+05:30 (Asia/Kolkata), UTC+05:45 (Asia/Kathmandu), UTC+09:00 (Asia/Tokyo)
    val kolkata = TimeZoneUtils.computeCityTime("Asia/Kolkata", jan, true, ZoneId.of("UTC"), Locale.US) as CityTimeResult.Valid
    val kathmandu = TimeZoneUtils.computeCityTime("Asia/Kathmandu", jan, true, ZoneId.of("UTC"), Locale.US) as CityTimeResult.Valid
    val tokyo = TimeZoneUtils.computeCityTime("Asia/Tokyo", jan, true, ZoneId.of("UTC"), Locale.US) as CityTimeResult.Valid

    assertEquals("UTC+05:30", kolkata.utcOffsetFormatted)
    assertEquals("UTC+05:45", kathmandu.utcOffsetFormatted)
    assertEquals("UTC+09:00", tokyo.utcOffsetFormatted)
    assertFalse(kolkata.isDstActive)
    assertFalse(kathmandu.isDstActive)
    assertFalse(tokyo.isDstActive)

    // Southern Hemisphere DST: Auckland (Jan = NZDT UTC+13:00, Jul = NZST UTC+12:00)
    val aucklandJan = TimeZoneUtils.computeCityTime("Pacific/Auckland", jan, true, ZoneId.of("UTC"), Locale.US) as CityTimeResult.Valid
    val aucklandJul = TimeZoneUtils.computeCityTime("Pacific/Auckland", jul, true, ZoneId.of("UTC"), Locale.US) as CityTimeResult.Valid
    assertTrue("Auckland should observe DST in January", aucklandJan.isDstActive)
    assertEquals(TimeZoneUtils.formatUtcOffset(ZoneId.of("Pacific/Auckland").rules.getOffset(jan)), aucklandJan.utcOffsetFormatted)
    assertFalse("Auckland should be on standard time in July", aucklandJul.isDstActive)
    assertEquals(TimeZoneUtils.formatUtcOffset(ZoneId.of("Pacific/Auckland").rules.getOffset(jul)), aucklandJul.utcOffsetFormatted)
  }

  @Test
  fun converter_handlesInternationalDateLineMidnightAndSouthernHemisphereDst() {
    val cityRepo = CityRepository()
    val la = cityRepo.getCityById("los_angeles")!!
    val auckland = cityRepo.getCityById("auckland")!!
    val sydney = cityRepo.getCityById("sydney")!!
    val kolkata = cityRepo.getCityById("new_delhi")!!
    val kathmandu = cityRepo.getCityById("kathmandu")!!
    val utc = cityRepo.getCityById("utc")!!

    // Dec 31, 2026 23:30 in Los Angeles (UTC-8) -> 2027-01-01T07:30Z -> Auckland is already Jan 1, 2027 (20:30 NZDT)!
    val dateLineResult = TimeConverterUtils.convert(
      sourceCity = la,
      sourceDate = LocalDate.of(2026, 12, 31),
      sourceTime = LocalTime.of(23, 30),
      destinationCities = listOf(auckland, sydney, kolkata, kathmandu, utc),
      use24Hour = true,
      locale = Locale.US,
    ) as ConversionResult.Converted

    val expectedInstant = LocalDate.of(2026, 12, 31)
      .atTime(23, 30)
      .atZone(ZoneId.of("America/Los_Angeles"))
      .toInstant()
    assertEquals(expectedInstant, dateLineResult.resolvedInstant)

    val aucklandDest = dateLineResult.destinations.first { it.city.id == "auckland" }
    val expectedAucklandZdt = expectedInstant.atZone(ZoneId.of("Pacific/Auckland"))
    assertEquals(expectedAucklandZdt.toLocalDate(), aucklandDest.zonedDateTime.toLocalDate())
    assertEquals(RelativeDay.TOMORROW, aucklandDest.relativeDay)

    // Southern Hemisphere DST spring-forward gap in Australia/Sydney (Oct 4, 2026 02:30 does not exist)
    val sydneyGap = TimeConverterUtils.convert(
      sourceCity = sydney,
      sourceDate = LocalDate.of(2026, 10, 4),
      sourceTime = LocalTime.of(2, 30),
      destinationCities = listOf(utc),
      use24Hour = true,
      locale = Locale.US,
    )
    assertTrue("Expected DST gap in Sydney on Oct 4 02:30", sydneyGap is ConversionResult.DstGap)

    // Southern Hemisphere DST fall-back overlap in Australia/Sydney (Apr 5, 2026 02:30 occurs twice)
    val sydneyOverlap = TimeConverterUtils.convert(
      sourceCity = sydney,
      sourceDate = LocalDate.of(2026, 4, 5),
      sourceTime = LocalTime.of(2, 30),
      destinationCities = listOf(utc),
      use24Hour = true,
      locale = Locale.US,
    )
    assertTrue("Expected DST overlap in Sydney on Apr 5 02:30", sydneyOverlap is ConversionResult.DstOverlapPendingChoice)
  }

  @Test
  fun meetingPlannerAndWidgetSnapshot_shareAuthoritativeTimeZoneLayerAcrossAllTenZones() {
    val cityRepo = CityRepository()
    val tenCities: List<City> = required10Zones.mapNotNull { zone ->
      cityRepo.getAllCities().firstOrNull { it.timeZoneId == zone }
    }
    assertEquals("All 10 QA zones must exist in CityCatalog", 10, tenCities.size)

    // 1. Meeting planner respects London/India seasonal DST shift
    val london = cityRepo.getCityById("london")!!
    val newDelhi = cityRepo.getCityById("new_delhi")!!
    val winterPlan = MeetingPlannerUtils.calculateSlots(
      cities = listOf(london, newDelhi),
      date = LocalDate.of(2026, 1, 15), // London GMT (UTC+0), India UTC+5:30 -> 5h30m diff
      durationMinutes = 60,
      defaultWorkingHours = BusinessHoursSchedule.DEFAULT,
      anchorZoneId = ZoneId.of("Europe/London"),
      use24Hour = true,
      locale = Locale.US,
    )
    val summerPlan = MeetingPlannerUtils.calculateSlots(
      cities = listOf(london, newDelhi),
      date = LocalDate.of(2026, 7, 15), // London BST (UTC+1), India UTC+5:30 -> 4h30m diff
      durationMinutes = 60,
      defaultWorkingHours = BusinessHoursSchedule.DEFAULT,
      anchorZoneId = ZoneId.of("Europe/London"),
      use24Hour = true,
      locale = Locale.US,
    )
    assertTrue(winterPlan.hasOverlap)
    assertTrue(summerPlan.hasOverlap)
    assertTrue(
      "Summer BST overlap between London and India must be wider than winter GMT overlap",
      summerPlan.bestOverlappingSlots.size > winterPlan.bestOverlappingSlots.size,
    )

    // 2. Widget snapshot uses exact same TimeZoneUtils calculation across all 10 zones
    val instant = Instant.parse("2026-07-15T12:00:00Z")
    val snapshot = WidgetDataRepository.resolveRenderSnapshot(
      userPreferences = UserPreferences(
        savedCityIds = tenCities.map { it.id },
        timeFormat = TimeFormatPreference.HOUR_24,
        clockStyle = ClockStylePreference.DIGITAL,
      ),
      widgetConfig = null,
      cityRepository = cityRepo,
      maxCities = 10,
      deviceIs24Hour = true,
      deviceIsDark = false,
      instant = instant,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    )
    assertEquals(10, snapshot.cities.size)
    snapshot.cities.forEach { widgetDisplay ->
      val direct = TimeZoneUtils.computeCityTime(
        timeZoneId = widgetDisplay.city.timeZoneId,
        instant = instant,
        use24Hour = true,
        localZoneId = ZoneId.of("UTC"),
        locale = Locale.US,
      ) as CityTimeResult.Valid
      assertEquals(direct.timeDigits, widgetDisplay.timeDigits)
      assertEquals(direct.offsetSummary, widgetDisplay.offsetSummary)
      assertEquals(direct.isDaytime, widgetDisplay.isDaytime)
    }
  }
}
