package `in`.wizhy.worldclock.util

import `in`.wizhy.worldclock.data.City
import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Four-phase atmospheric solar classification based on local wall-clock hour.
 */
enum class SolarPhase {
  DAWN,
  DAY,
  DUSK,
  NIGHT,
}

data class GeoPoint(
  val latitude: Double,
  val longitude: Double,
)

data class SolarState(
  val declinationDeg: Double,
  val subsolarLatitudeDeg: Double,
  val subsolarLongitudeDeg: Double,
)

/**
 * Pure offline astronomical & solar phase calculations using java.time.
 * Zero network calls and zero external dependencies.
 */
object SolarUtils {

  fun solarPhaseForHour(hour24: Int): SolarPhase {
    val normalized = ((hour24 % 24) + 24) % 24
    return when (normalized) {
      in 5..7 -> SolarPhase.DAWN
      in 8..16 -> SolarPhase.DAY
      in 17..19 -> SolarPhase.DUSK
      else -> SolarPhase.NIGHT
    }
  }

  /**
   * Returns a 0f..1f progress fraction across the 24-hour day (00:00 = 0f, 12:00 = 0.5f, 23:59 ~= 1f).
   */
  fun dayProgressFraction(hour24: Int, minute: Int): Float {
    val h = hour24.coerceIn(0, 23)
    val m = minute.coerceIn(0, 59)
    return ((h * 60 + m) / 1440f).coerceIn(0f, 1f)
  }

  /**
   * Computes approximate subsolar latitude (declination) and longitude for any UTC instant.
   * Accurate within ~1-2 degrees across the year — ideal for real-time daylight terminator rendering.
   */
  fun computeSolarState(instant: Instant): SolarState {
    val utcZdt = instant.atZone(ZoneOffset.UTC)
    val dayOfYear = utcZdt.dayOfYear
    val utcHours = utcZdt.hour + (utcZdt.minute / 60.0) + (utcZdt.second / 3600.0)

    // Axial tilt ~23.44 deg, solstice offset ~10 days before Jan 1
    val angleRad = (2.0 * PI / 365.24) * (dayOfYear + 10.0)
    val declinationDeg = -23.44 * cos(angleRad)

    // At 12:00 UTC the Sun is near 0 deg longitude; Earth rotates 15 deg/hour westward
    var subsolarLon = (12.0 - utcHours) * 15.0
    while (subsolarLon > 180.0) subsolarLon -= 360.0
    while (subsolarLon < -180.0) subsolarLon += 360.0

    return SolarState(
      declinationDeg = declinationDeg,
      subsolarLatitudeDeg = declinationDeg,
      subsolarLongitudeDeg = subsolarLon,
    )
  }

  /**
   * Returns the latitude (in degrees, -85..+85) of the day/night solar terminator at a given longitude.
   */
  fun terminatorLatitudeDeg(longitudeDeg: Double, solarState: SolarState): Double {
    val declRad = Math.toRadians(solarState.declinationDeg)
    val tanDecl = tan(declRad)
    val hourAngleRad = Math.toRadians(longitudeDeg - solarState.subsolarLongitudeDeg)
    // Near equinoxes tan(decl) approaches 0 — clamp safely to avoid division instability
    val safeTanDecl = when {
      tanDecl in -0.008..0.008 -> if (tanDecl >= 0.0) 0.008 else -0.008
      else -> tanDecl
    }
    val latRad = atan(-cos(hourAngleRad) / safeTanDecl)
    return Math.toDegrees(latRad).coerceIn(-85.0, 85.0)
  }

  /**
   * Returns true if the given geographic point is currently in daylight at [solarState].
   */
  fun isPointInDaylight(point: GeoPoint, solarState: SolarState): Boolean {
    val latRad = Math.toRadians(point.latitude)
    val declRad = Math.toRadians(solarState.declinationDeg)
    val hourAngleRad = Math.toRadians(point.longitude - solarState.subsolarLongitudeDeg)
    val sinElevation = sin(latRad) * sin(declRad) + cos(latRad) * cos(declRad) * cos(hourAngleRad)
    return sinElevation >= 0.0
  }

  /**
   * Offline coordinate lookup for catalog cities and IANA time zones, with graceful fallback
   * estimating longitude from the zone's live UTC offset for custom user cities.
   */
  fun resolveCityCoordinates(city: City, instant: Instant = Instant.now()): GeoPoint {
    CITY_COORDINATES[city.id]?.let { return it }
    ZONE_COORDINATES[city.timeZoneId]?.let { return it }

    // Fallback: estimate longitude from the zone's live UTC offset (15 deg per hour)
    val zoneId = TimeZoneUtils.parseZoneIdOrNull(city.timeZoneId)
    val offsetHours = if (zoneId != null) {
      instant.atZone(zoneId).offset.totalSeconds / 3600.0
    } else {
      0.0
    }
    val estimatedLon = (offsetHours * 15.0).coerceIn(-175.0, 175.0)
    val estimatedLat = when {
      city.timeZoneId.startsWith("Australia/") -> -31.0
      city.timeZoneId.startsWith("Pacific/Auckland") -> -36.8
      city.timeZoneId.startsWith("Europe/") -> 48.0
      city.timeZoneId.startsWith("Africa/") -> -2.0
      city.timeZoneId.startsWith("America/Argentina") || city.timeZoneId.startsWith("America/Sao") -> -28.0
      city.timeZoneId.startsWith("America/") -> 36.0
      city.timeZoneId.startsWith("Asia/") -> 26.0
      else -> 18.0
    }
    return GeoPoint(estimatedLat, estimatedLon)
  }

  private val CITY_COORDINATES: Map<String, GeoPoint> = mapOf(
    "utc" to GeoPoint(51.48, 0.0),
    // Asia
    "new_delhi" to GeoPoint(28.61, 77.21),
    "mumbai" to GeoPoint(19.08, 72.88),
    "bengaluru" to GeoPoint(12.97, 77.59),
    "kolkata" to GeoPoint(22.57, 88.36),
    "chennai" to GeoPoint(13.08, 80.27),
    "hyderabad" to GeoPoint(17.39, 78.49),
    "tokyo" to GeoPoint(35.68, 139.65),
    "seoul" to GeoPoint(37.57, 126.98),
    "singapore" to GeoPoint(1.35, 103.82),
    "hong_kong" to GeoPoint(22.32, 114.17),
    "shanghai" to GeoPoint(31.23, 121.47),
    "beijing" to GeoPoint(39.90, 116.41),
    "taipei" to GeoPoint(25.03, 121.57),
    "bangkok" to GeoPoint(13.76, 100.50),
    "jakarta" to GeoPoint(-6.21, 106.85),
    "bali" to GeoPoint(-8.65, 115.22),
    "kuala_lumpur" to GeoPoint(3.14, 101.69),
    "manila" to GeoPoint(14.60, 120.98),
    "ho_chi_minh" to GeoPoint(10.82, 106.63),
    "dhaka" to GeoPoint(23.81, 90.41),
    "karachi" to GeoPoint(24.86, 67.00),
    "colombo" to GeoPoint(6.93, 79.86),
    "kathmandu" to GeoPoint(27.72, 85.32),
    "yangon" to GeoPoint(16.87, 96.20),
    "kabul" to GeoPoint(34.56, 69.21),
    "almaty" to GeoPoint(43.24, 76.89),
    "tashkent" to GeoPoint(41.30, 69.24),
    // Middle East
    "dubai" to GeoPoint(25.20, 55.27),
    "riyadh" to GeoPoint(24.71, 46.68),
    "doha" to GeoPoint(25.29, 51.53),
    "kuwait_city" to GeoPoint(29.38, 47.98),
    "muscat" to GeoPoint(23.59, 58.41),
    "tehran" to GeoPoint(35.69, 51.39),
    "jerusalem" to GeoPoint(31.77, 35.21),
    "amman" to GeoPoint(31.95, 35.93),
    "beirut" to GeoPoint(33.89, 35.50),
    // Europe
    "london" to GeoPoint(51.51, -0.13),
    "paris" to GeoPoint(48.86, 2.35),
    "berlin" to GeoPoint(52.52, 13.41),
    "madrid" to GeoPoint(40.42, -3.70),
    "rome" to GeoPoint(41.90, 12.50),
    "amsterdam" to GeoPoint(52.37, 4.90),
    "brussels" to GeoPoint(50.85, 4.35),
    "zurich" to GeoPoint(47.37, 8.54),
    "vienna" to GeoPoint(48.21, 16.37),
    "stockholm" to GeoPoint(59.33, 18.07),
    "oslo" to GeoPoint(59.91, 10.75),
    "copenhagen" to GeoPoint(55.68, 12.57),
    "helsinki" to GeoPoint(60.17, 24.94),
    "dublin" to GeoPoint(53.35, -6.26),
    "lisbon" to GeoPoint(38.72, -9.14),
    "warsaw" to GeoPoint(52.23, 21.01),
    "prague" to GeoPoint(50.08, 14.44),
    "budapest" to GeoPoint(47.50, 19.04),
    "athens" to GeoPoint(37.98, 23.73),
    "bucharest" to GeoPoint(44.43, 26.10),
    "kyiv" to GeoPoint(50.45, 30.52),
    "istanbul" to GeoPoint(41.01, 28.98),
    "moscow" to GeoPoint(55.76, 37.62),
    "reykjavik" to GeoPoint(64.15, -21.94),
    // Americas
    "new_york" to GeoPoint(40.71, -74.01),
    "los_angeles" to GeoPoint(34.05, -118.24),
    "san_francisco" to GeoPoint(37.77, -122.42),
    "chicago" to GeoPoint(41.88, -87.63),
    "new_orleans" to GeoPoint(29.95, -90.07),
    "denver" to GeoPoint(39.74, -104.99),
    "phoenix" to GeoPoint(33.45, -112.07),
    "anchorage" to GeoPoint(61.22, -149.90),
    "honolulu" to GeoPoint(21.31, -157.86),
    "toronto" to GeoPoint(43.65, -79.38),
    "vancouver" to GeoPoint(49.28, -123.12),
    "calgary" to GeoPoint(51.05, -114.07),
    "halifax" to GeoPoint(44.65, -63.57),
    "st_johns" to GeoPoint(47.56, -52.71),
    "mexico_city" to GeoPoint(19.43, -99.13),
    "bogota" to GeoPoint(4.71, -74.07),
    "lima" to GeoPoint(-12.05, -77.04),
    "santiago" to GeoPoint(-33.45, -70.67),
    "buenos_aires" to GeoPoint(-34.60, -58.38),
    "sao_paulo" to GeoPoint(-23.55, -46.63),
    // Africa
    "cairo" to GeoPoint(30.04, 31.24),
    "johannesburg" to GeoPoint(-26.20, 28.05),
    "lagos" to GeoPoint(6.52, 3.38),
    "nairobi" to GeoPoint(-1.29, 36.82),
    "casablanca" to GeoPoint(33.57, -7.59),
    "accra" to GeoPoint(5.60, -0.19),
    "addis_ababa" to GeoPoint(9.03, 38.74),
    // Oceania
    "sydney" to GeoPoint(-33.87, 151.21),
    "melbourne" to GeoPoint(-37.81, 144.96),
    "brisbane" to GeoPoint(-27.47, 153.03),
    "perth" to GeoPoint(-31.95, 115.86),
    "adelaide" to GeoPoint(-34.93, 138.60),
    "auckland" to GeoPoint(-36.85, 174.76),
    "fiji" to GeoPoint(-18.14, 178.44),
    "samoa" to GeoPoint(-13.83, -171.76),
  )

  private val ZONE_COORDINATES: Map<String, GeoPoint> = mapOf(
    "UTC" to GeoPoint(51.48, 0.0),
    "Asia/Kolkata" to GeoPoint(22.57, 78.96),
    "Asia/Tokyo" to GeoPoint(35.68, 139.65),
    "Asia/Dubai" to GeoPoint(25.20, 55.27),
    "Asia/Singapore" to GeoPoint(1.35, 103.82),
    "Asia/Kathmandu" to GeoPoint(27.72, 85.32),
    "Europe/London" to GeoPoint(51.51, -0.13),
    "Europe/Paris" to GeoPoint(48.86, 2.35),
    "Europe/Berlin" to GeoPoint(52.52, 13.41),
    "America/New_York" to GeoPoint(40.71, -74.01),
    "America/Los_Angeles" to GeoPoint(34.05, -118.24),
    "America/Chicago" to GeoPoint(41.88, -87.63),
    "Australia/Sydney" to GeoPoint(-33.87, 151.21),
    "Pacific/Auckland" to GeoPoint(-36.85, 174.76),
  )
}
