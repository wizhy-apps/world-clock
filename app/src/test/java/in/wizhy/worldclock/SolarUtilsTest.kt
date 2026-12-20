package `in`.wizhy.worldclock

import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.util.GeoPoint
import `in`.wizhy.worldclock.util.SolarPhase
import `in`.wizhy.worldclock.util.SolarUtils
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SolarUtilsTest {

  @Test
  fun solarPhaseForHour_classifiesAllFourPhasesAccurately() {
    assertEquals(SolarPhase.NIGHT, SolarUtils.solarPhaseForHour(0))
    assertEquals(SolarPhase.NIGHT, SolarUtils.solarPhaseForHour(4))
    assertEquals(SolarPhase.DAWN, SolarUtils.solarPhaseForHour(5))
    assertEquals(SolarPhase.DAWN, SolarUtils.solarPhaseForHour(7))
    assertEquals(SolarPhase.DAY, SolarUtils.solarPhaseForHour(8))
    assertEquals(SolarPhase.DAY, SolarUtils.solarPhaseForHour(12))
    assertEquals(SolarPhase.DAY, SolarUtils.solarPhaseForHour(16))
    assertEquals(SolarPhase.DUSK, SolarUtils.solarPhaseForHour(17))
    assertEquals(SolarPhase.DUSK, SolarUtils.solarPhaseForHour(19))
    assertEquals(SolarPhase.NIGHT, SolarUtils.solarPhaseForHour(20))
    assertEquals(SolarPhase.NIGHT, SolarUtils.solarPhaseForHour(23))
  }

  @Test
  fun dayProgressFraction_computesExact24HourPositions() {
    assertEquals(0f, SolarUtils.dayProgressFraction(0, 0), 0.0001f)
    assertEquals(0.25f, SolarUtils.dayProgressFraction(6, 0), 0.0001f)
    assertEquals(0.50f, SolarUtils.dayProgressFraction(12, 0), 0.0001f)
    assertEquals(0.75f, SolarUtils.dayProgressFraction(18, 0), 0.0001f)
    assertTrue(SolarUtils.dayProgressFraction(23, 59) > 0.99f)
  }

  @Test
  fun computeSolarState_tracksSubsolarLongitudeAndSeasonalDeclination() {
    // June solstice at 12:00 UTC -> Sun near 0 deg lon, Northern Hemisphere (~+23.4 deg)
    val juneNoon = SolarUtils.computeSolarState(Instant.parse("2026-06-21T12:00:00Z"))
    assertEquals(0.0, juneNoon.subsolarLongitudeDeg, 0.5)
    assertTrue("Expected positive northern declination in June, got ${juneNoon.declinationDeg}", juneNoon.declinationDeg > 20.0)

    // December solstice at 00:00 UTC -> Sun near +/-180 deg lon, Southern Hemisphere (~-23.4 deg)
    val decMidnight = SolarUtils.computeSolarState(Instant.parse("2026-12-21T00:00:00Z"))
    assertTrue(kotlin.math.abs(decMidnight.subsolarLongitudeDeg) > 179.0)
    assertTrue("Expected negative southern declination in December, got ${decMidnight.declinationDeg}", decMidnight.declinationDeg < -20.0)

    // Verify London is in daylight at June 12:00 UTC and Tokyo is at night
    assertTrue(SolarUtils.isPointInDaylight(GeoPoint(51.51, -0.13), juneNoon))
    assertFalse(SolarUtils.isPointInDaylight(GeoPoint(35.68, 139.65), juneNoon))
  }

  @Test
  fun terminatorLatitudeAndCityCoordinateFallback_stayWithinSafeBounds() {
    val equinox = SolarUtils.computeSolarState(Instant.parse("2026-03-20T12:00:00Z"))
    for (lon in -180..180 step 15) {
      val lat = SolarUtils.terminatorLatitudeDeg(lon.toDouble(), equinox)
      assertTrue("Terminator latitude $lat out of bounds at lon=$lon", lat in -85.0..85.0)
    }

    val tokyo = City("tokyo", "Tokyo", "Japan", "JP", "Asia/Tokyo")
    val tokyoPos = SolarUtils.resolveCityCoordinates(tokyo)
    assertEquals(35.68, tokyoPos.latitude, 0.5)
    assertEquals(139.65, tokyoPos.longitude, 0.5)

    val customCity = City("custom_xyz", "Custom Town", "India", "", "Asia/Kolkata")
    val customPos = SolarUtils.resolveCityCoordinates(customCity, Instant.parse("2026-11-26T12:00:00Z"))
    assertTrue(customPos.longitude in 70.0..90.0)
  }
}
