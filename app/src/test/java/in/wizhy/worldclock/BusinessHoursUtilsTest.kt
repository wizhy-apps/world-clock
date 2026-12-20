package `in`.wizhy.worldclock

import `in`.wizhy.worldclock.util.BusinessHoursSchedule
import `in`.wizhy.worldclock.util.BusinessHoursStatus
import `in`.wizhy.worldclock.util.BusinessHoursUtils
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessHoursUtilsTest {

  private val utc = ZoneId.of("UTC")

  @Test
  fun evaluatesStandardMonToFriBoundariesCorrectly() {
    val schedule = BusinessHoursSchedule.DEFAULT // Mon-Fri 09:00-17:00

    // Thursday Nov 26, 2026
    val before = ZonedDateTime.of(LocalDateTime.of(2026, 11, 26, 8, 59), utc)
    val startExact = ZonedDateTime.of(LocalDateTime.of(2026, 11, 26, 9, 0), utc)
    val midday = ZonedDateTime.of(LocalDateTime.of(2026, 11, 26, 14, 30), utc)
    val endExact = ZonedDateTime.of(LocalDateTime.of(2026, 11, 26, 17, 0), utc)
    val saturday = ZonedDateTime.of(LocalDateTime.of(2026, 11, 28, 12, 0), utc)
    val sunday = ZonedDateTime.of(LocalDateTime.of(2026, 11, 29, 12, 0), utc)

    assertEquals(BusinessHoursStatus.BEFORE_HOURS, BusinessHoursUtils.evaluateStatus(before, schedule))
    assertEquals(BusinessHoursStatus.OPEN, BusinessHoursUtils.evaluateStatus(startExact, schedule))
    assertEquals(BusinessHoursStatus.OPEN, BusinessHoursUtils.evaluateStatus(midday, schedule))
    assertEquals(BusinessHoursStatus.AFTER_HOURS, BusinessHoursUtils.evaluateStatus(endExact, schedule))
    assertEquals(BusinessHoursStatus.WEEKEND, BusinessHoursUtils.evaluateStatus(saturday, schedule))
    assertEquals(BusinessHoursStatus.WEEKEND, BusinessHoursUtils.evaluateStatus(sunday, schedule))
  }

  @Test
  fun respectsNonSaturdaySundayWeekends() {
    val dubaiSchedule = BusinessHoursSchedule(
      startHour = 8,
      startMinute = 30,
      endHour = 17,
      endMinute = 30,
      workingDays = BusinessHoursSchedule.SUN_TO_THU,
    )

    val dubaiZone = ZoneId.of("Asia/Dubai")
    // Friday Nov 27, 2026 -> Weekend in Sun-Thu schedule
    val friday = ZonedDateTime.of(LocalDateTime.of(2026, 11, 27, 11, 0), dubaiZone)
    // Saturday Nov 28, 2026 -> Weekend
    val saturday = ZonedDateTime.of(LocalDateTime.of(2026, 11, 28, 11, 0), dubaiZone)
    // Sunday Nov 29, 2026 -> Working day
    val sundayOpen = ZonedDateTime.of(LocalDateTime.of(2026, 11, 29, 10, 0), dubaiZone)

    assertEquals(BusinessHoursStatus.WEEKEND, BusinessHoursUtils.evaluateStatus(friday, dubaiSchedule))
    assertEquals(BusinessHoursStatus.WEEKEND, BusinessHoursUtils.evaluateStatus(saturday, dubaiSchedule))
    assertEquals(BusinessHoursStatus.OPEN, BusinessHoursUtils.evaluateStatus(sundayOpen, dubaiSchedule))
  }

  @Test
  fun evaluatesOvernightScheduleAcrossMidnightAndWeekends() {
    val overnight = BusinessHoursSchedule(
      startHour = 22,
      startMinute = 0,
      endHour = 6,
      endMinute = 0,
      workingDays = BusinessHoursSchedule.MON_TO_FRI,
    )
    assertTrue(overnight.isOvernight)

    // Monday 23:00 -> OPEN
    val mondayNight = ZonedDateTime.of(LocalDateTime.of(2026, 11, 23, 23, 0), utc)
    // Tuesday 03:00 -> OPEN (continuation of Monday's overnight shift)
    val tuesdayEarly = ZonedDateTime.of(LocalDateTime.of(2026, 11, 24, 3, 0), utc)
    // Tuesday 14:00 -> BEFORE_HOURS (between shifts)
    val tuesdayMidday = ZonedDateTime.of(LocalDateTime.of(2026, 11, 24, 14, 0), utc)
    // Saturday 03:00 -> OPEN (continuation of Friday night's shift)
    val saturdayEarly = ZonedDateTime.of(LocalDateTime.of(2026, 11, 28, 3, 0), utc)
    // Saturday 10:00 -> WEEKEND
    val saturdayMidday = ZonedDateTime.of(LocalDateTime.of(2026, 11, 28, 10, 0), utc)
    // Monday 03:00 -> BEFORE_HOURS (Sunday was not a working day)
    val mondayEarly = ZonedDateTime.of(LocalDateTime.of(2026, 11, 23, 3, 0), utc)

    assertEquals(BusinessHoursStatus.OPEN, BusinessHoursUtils.evaluateStatus(mondayNight, overnight))
    assertEquals(BusinessHoursStatus.OPEN, BusinessHoursUtils.evaluateStatus(tuesdayEarly, overnight))
    assertEquals(BusinessHoursStatus.BEFORE_HOURS, BusinessHoursUtils.evaluateStatus(tuesdayMidday, overnight))
    assertEquals(BusinessHoursStatus.OPEN, BusinessHoursUtils.evaluateStatus(saturdayEarly, overnight))
    assertEquals(BusinessHoursStatus.WEEKEND, BusinessHoursUtils.evaluateStatus(saturdayMidday, overnight))
    assertEquals(BusinessHoursStatus.BEFORE_HOURS, BusinessHoursUtils.evaluateStatus(mondayEarly, overnight))
  }

  @Test
  fun encodesAndDecodesScheduleCleanly() {
    val custom = BusinessHoursSchedule(
      startHour = 8,
      startMinute = 30,
      endHour = 18,
      endMinute = 15,
      workingDays = setOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
    )
    val encoded = custom.encode()
    val decoded = BusinessHoursSchedule.decodeOrNull(encoded)
    assertEquals(custom, decoded)
    assertNull(BusinessHoursSchedule.decodeOrNull("corrupted"))
  }
}
