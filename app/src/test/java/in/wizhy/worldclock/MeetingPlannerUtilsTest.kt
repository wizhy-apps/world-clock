package `in`.wizhy.worldclock

import `in`.wizhy.worldclock.data.CityCatalog
import `in`.wizhy.worldclock.util.BusinessHoursSchedule
import `in`.wizhy.worldclock.util.MeetingPlannerUtils
import `in`.wizhy.worldclock.util.ParticipantSlotStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MeetingPlannerUtilsTest {

  private fun city(id: String) =
    CityCatalog.allCities.first { it.id == id }

  @Test
  fun indiaAndUk_findsAccurateWinterAndSummerOverlaps() {
    val newDelhi = city("new_delhi")
    val london = city("london")

    // Winter (GMT = UTC+00:00, IST = UTC+05:30 -> 5h30m diff):
    // 09:00-11:30 London == 14:30-17:00 New Delhi -> 60m slots start 09:00..10:30 London (4 half-hour starts)
    val winterResult = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newDelhi, london),
      date = LocalDate.of(2026, 1, 15), // Thursday
      durationMinutes = 60,
      defaultWorkingHours = BusinessHoursSchedule.DEFAULT, // 09:00-17:00 Mon-Fri
      anchorZoneId = ZoneId.of("Europe/London"),
      use24Hour = true,
      locale = Locale.US,
    )
    assertTrue(winterResult.hasOverlap)
    assertEquals(4, winterResult.bestOverlappingSlots.size)
    val firstWinter = winterResult.bestOverlappingSlots.first()
    assertEquals("14:30 – 15:30", firstWinter.participants[0].timeRangeFormatted)
    assertEquals("09:00 – 10:00", firstWinter.participants[1].timeRangeFormatted)
    assertTrue(firstWinter.participants.all { it.status == ParticipantSlotStatus.WORKING_HOURS })

    // Summer (BST = UTC+01:00, IST = UTC+05:30 -> 4h30m diff):
    // 09:00-12:30 London == 13:30-17:00 New Delhi -> 60m slots start 09:00..11:30 London (6 half-hour starts)
    val summerResult = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newDelhi, london),
      date = LocalDate.of(2026, 7, 16), // Thursday
      durationMinutes = 60,
      defaultWorkingHours = BusinessHoursSchedule.DEFAULT,
      anchorZoneId = ZoneId.of("Europe/London"),
      use24Hour = true,
      locale = Locale.US,
    )
    assertTrue(summerResult.hasOverlap)
    assertEquals(6, summerResult.bestOverlappingSlots.size)
    val firstSummer = summerResult.bestOverlappingSlots.first()
    assertEquals("13:30 – 14:30", firstSummer.participants[0].timeRangeFormatted)
    assertEquals("09:00 – 10:00", firstSummer.participants[1].timeRangeFormatted)
  }

  @Test
  fun indiaAndUsa_noStandardOverlapInWinter_andOverlapsWithExtendedWorkday() {
    val newDelhi = city("new_delhi")
    val newYork = city("new_york")

    // Winter: IST (+05:30) vs EST (-05:00) = 10h30m diff -> zero 9-5 overlap
    val strictWinter = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newDelhi, newYork),
      date = LocalDate.of(2026, 1, 15), // Thursday
      durationMinutes = 60,
      defaultWorkingHours = BusinessHoursSchedule.DEFAULT,
      anchorZoneId = ZoneId.of("America/New_York"),
      use24Hour = true,
      locale = Locale.US,
    )
    assertFalse(strictWinter.hasOverlap)
    assertTrue(strictWinter.bestOverlappingSlots.isEmpty())
    assertTrue(strictWinter.alternativeSlots.isNotEmpty())

    // With custom working hours 08:00-20:00, overlap appears cleanly
    val wideSchedule = BusinessHoursSchedule(startHour = 8, startMinute = 0, endHour = 20, endMinute = 0)
    val wideWinter = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newDelhi, newYork),
      date = LocalDate.of(2026, 1, 15),
      durationMinutes = 60,
      defaultWorkingHours = wideSchedule,
      anchorZoneId = ZoneId.of("America/New_York"),
      use24Hour = true,
      locale = Locale.US,
    )
    assertTrue(wideWinter.hasOverlap)
    val first = wideWinter.bestOverlappingSlots.first()
    assertEquals("18:30 – 19:30", first.participants[0].timeRangeFormatted)
    assertEquals("08:00 – 09:00", first.participants[1].timeRangeFormatted)
  }

  @Test
  fun indiaAndAustralia_handlesSouthernHemisphereDst() {
    val newDelhi = city("new_delhi")
    val sydney = city("sydney")

    // Jan 15, 2026: Sydney is AEDT (UTC+11:00), India is IST (UTC+05:30) -> 5h30m ahead
    // 09:00-11:30 IST == 14:30-17:00 AEDT
    val sydneySummer = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newDelhi, sydney),
      date = LocalDate.of(2026, 1, 15),
      durationMinutes = 60,
      defaultWorkingHours = BusinessHoursSchedule.DEFAULT,
      anchorZoneId = ZoneId.of("Asia/Kolkata"),
      use24Hour = true,
      locale = Locale.US,
    )
    assertTrue(sydneySummer.hasOverlap)
    assertEquals(4, sydneySummer.bestOverlappingSlots.size)
    assertEquals("14:30 – 15:30", sydneySummer.bestOverlappingSlots.first().participants[1].timeRangeFormatted)

    // Jul 16, 2026: Sydney is AEST (UTC+10:00), India is IST (UTC+05:30) -> 4h30m ahead
    // 09:00-12:30 IST == 13:30-17:00 AEST
    val sydneyWinter = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newDelhi, sydney),
      date = LocalDate.of(2026, 7, 16),
      durationMinutes = 60,
      defaultWorkingHours = BusinessHoursSchedule.DEFAULT,
      anchorZoneId = ZoneId.of("Asia/Kolkata"),
      use24Hour = true,
      locale = Locale.US,
    )
    assertTrue(sydneyWinter.hasOverlap)
    assertEquals(6, sydneyWinter.bestOverlappingSlots.size)
    assertEquals("13:30 – 14:30", sydneyWinter.bestOverlappingSlots.first().participants[1].timeRangeFormatted)
  }

  @Test
  fun usaAndUk_dstTransitionGapBetweenUsAndUkChangesOverlap() {
    val newYork = city("new_york")
    val london = city("london")

    // March 12, 2026 (Thursday): US already switched to EDT (-04:00 on Mar 8), UK still on GMT (+00:00 until Mar 29) -> 4h diff!
    val betweenDstSwitch = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newYork, london),
      date = LocalDate.of(2026, 3, 12),
      durationMinutes = 60,
      defaultWorkingHours = BusinessHoursSchedule.DEFAULT,
      anchorZoneId = ZoneId.of("America/New_York"),
      use24Hour = true,
      locale = Locale.US,
    )
    assertTrue(betweenDstSwitch.hasOverlap)
    // 09:00-13:00 EDT == 13:00-17:00 GMT -> 60m starts 09:00..12:00 (7 half-hour slots)
    assertEquals(7, betweenDstSwitch.bestOverlappingSlots.size)
    assertEquals("13:00 – 14:00", betweenDstSwitch.bestOverlappingSlots.first().participants[1].timeRangeFormatted)

    // January 15, 2026 (Thursday): Both standard time (EST -05:00 vs GMT +00:00) -> 5h diff!
    val bothStandard = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newYork, london),
      date = LocalDate.of(2026, 1, 15),
      durationMinutes = 60,
      defaultWorkingHours = BusinessHoursSchedule.DEFAULT,
      anchorZoneId = ZoneId.of("America/New_York"),
      use24Hour = true,
      locale = Locale.US,
    )
    assertTrue(bothStandard.hasOverlap)
    // 09:00-12:00 EST == 14:00-17:00 GMT -> 60m starts 09:00..11:00 (5 half-hour slots)
    assertEquals(5, bothStandard.bestOverlappingSlots.size)
    assertEquals("14:00 – 15:00", bothStandard.bestOverlappingSlots.first().participants[1].timeRangeFormatted)
  }

  @Test
  fun threeOrMoreCities_andPerCityDifferentWorkingDays() {
    val newDelhi = city("new_delhi")
    val london = city("london")
    val dubai = city("dubai")

    // Monday Jan 12, 2026: Dubai (Sun-Thu), London (Mon-Fri), New Delhi (Mon-Fri) all work -> overlap exists
    val perCity = mapOf(
      dubai.id to BusinessHoursSchedule(9, 0, 17, 0, BusinessHoursSchedule.SUN_TO_THU),
    )
    val mondayResult = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newDelhi, london, dubai),
      date = LocalDate.of(2026, 1, 12),
      durationMinutes = 30,
      defaultWorkingHours = BusinessHoursSchedule.DEFAULT,
      perCityWorkingHours = perCity,
      anchorZoneId = ZoneId.of("Europe/London"),
      use24Hour = false,
      locale = Locale.US,
    )
    assertTrue(mondayResult.hasOverlap)
    assertTrue(mondayResult.bestOverlappingSlots.any { it.isTopPick })

    // Friday Jan 16, 2026: Dubai is on weekend (Sun-Thu) -> zero full overlap
    val fridayResult = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newDelhi, london, dubai),
      date = LocalDate.of(2026, 1, 16),
      durationMinutes = 30,
      defaultWorkingHours = BusinessHoursSchedule.DEFAULT,
      perCityWorkingHours = perCity,
      anchorZoneId = ZoneId.of("Europe/London"),
      use24Hour = false,
      locale = Locale.US,
    )
    assertFalse(fridayResult.hasOverlap)
    assertTrue(fridayResult.alternativeSlots.all { it.weekendCount >= 1 })
  }

  @Test
  fun meetingCrossingMidnightAndRelativeDateChange_flaggedCorrectly() {
    val newYork = city("new_york")
    val sydney = city("sydney")

    // Wide 24h schedule on Thursday Jan 15, 2026 in New York -> 07:30-08:30 EST == 23:30-00:30 AEDT (crosses midnight!)
    val everyDay24h = BusinessHoursSchedule(
      startHour = 0,
      startMinute = 0,
      endHour = 0,
      endMinute = 0,
      workingDays = DayOfWeek.entries.toSet(),
    )
    val result = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newYork, sydney),
      date = LocalDate.of(2026, 1, 15),
      durationMinutes = 60,
      defaultWorkingHours = everyDay24h,
      anchorZoneId = ZoneId.of("America/New_York"),
      use24Hour = true,
      locale = Locale.US,
    )
    val midnightCrossing = result.bestOverlappingSlots.firstOrNull { slot ->
      slot.participants[1].crossesMidnight
    }
    assertTrue(midnightCrossing != null)
    assertEquals("23:30 – 00:30", midnightCrossing!!.participants[1].timeRangeFormatted)

    val tomorrowSlot = result.bestOverlappingSlots.firstOrNull { slot ->
      slot.participants[1].relativeDayLabel == "Tomorrow"
    }
    assertTrue(tomorrowSlot != null)
  }

  @Test
  fun dstSpringForwardDay_handles23HourDayWithoutInvalidInstants() {
    val newYork = city("new_york")
    val london = city("london")

    // Sunday March 8, 2026: America/New_York springs forward (23-hour day, 02:00-02:59 doesn't exist)
    val allDaysSchedule = BusinessHoursSchedule(
      startHour = 0,
      startMinute = 0,
      endHour = 0,
      endMinute = 0,
      workingDays = DayOfWeek.entries.toSet(),
    )
    val springForward = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newYork, london),
      date = LocalDate.of(2026, 3, 8),
      durationMinutes = 30,
      defaultWorkingHours = allDaysSchedule,
      anchorZoneId = ZoneId.of("America/New_York"),
      use24Hour = true,
      locale = Locale.US,
      stepMinutes = 30,
    )
    // 23 hours * 2 slots/hour = 46 valid real instants
    assertEquals(46, springForward.bestOverlappingSlots.size)
    // Confirm 02:00 or 02:30 never appears as a start time in New York
    val nyStartTimes = springForward.bestOverlappingSlots.map { it.participants[0].startTimeFormatted }
    assertFalse(nyStartTimes.contains("02:00"))
    assertFalse(nyStartTimes.contains("02:30"))
  }

  @Test
  fun formatShareableSchedule_includesAllParticipantsAndZones() {
    val newDelhi = city("new_delhi")
    val london = city("london")
    val date = LocalDate.of(2026, 1, 15)
    val result = MeetingPlannerUtils.calculateSlots(
      cities = listOf(newDelhi, london),
      date = date,
      durationMinutes = 60,
      anchorZoneId = ZoneId.of("Europe/London"),
      use24Hour = false,
      locale = Locale.US,
    )
    val slot = result.bestOverlappingSlots.first()
    val text = MeetingPlannerUtils.formatShareableSchedule(slot, date, Locale.US)

    assertTrue(text.contains("World Clock Meeting Plan"))
    assertTrue(text.contains("60 min"))
    assertTrue(text.contains("New Delhi, India"))
    assertTrue(text.contains("London, United Kingdom"))
    assertTrue(text.contains("UTC+05:30"))
    assertTrue(text.contains("UTC+00:00"))
  }
}
