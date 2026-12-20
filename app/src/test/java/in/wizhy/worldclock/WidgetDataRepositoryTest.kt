package `in`.wizhy.worldclock

import `in`.wizhy.worldclock.data.CityRepository
import `in`.wizhy.worldclock.data.ClockStylePreference
import `in`.wizhy.worldclock.data.ThemePreference
import `in`.wizhy.worldclock.data.TimeFormatPreference
import `in`.wizhy.worldclock.data.UserPreferences
import `in`.wizhy.worldclock.widget.AnalogWidgetBitmapRenderer
import `in`.wizhy.worldclock.widget.WidgetClockStyle
import `in`.wizhy.worldclock.widget.WidgetDataRepository
import `in`.wizhy.worldclock.widget.WidgetInstanceConfig
import `in`.wizhy.worldclock.widget.WidgetThemeMode
import `in`.wizhy.worldclock.widget.WidgetTimeFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetDataRepositoryTest {

  private val cityRepository = CityRepository()
  private val fixedInstant = Instant.parse("2026-11-26T12:00:00Z")

  @Test
  fun widgetInstanceConfig_roundTripsEncodeAndDecode() {
    val original = WidgetInstanceConfig(
      selectedCityIds = listOf("new_york", "london", "tokyo"),
      clockStyle = WidgetClockStyle.ANALOG,
      timeFormat = WidgetTimeFormat.HOUR_24,
      themeMode = WidgetThemeMode.DARK,
    )
    val encoded = original.encode()
    val decoded = WidgetInstanceConfig.decodeOrNull(encoded)

    assertEquals(original, decoded)
    assertNull(WidgetInstanceConfig.decodeOrNull(null))
    assertNull(WidgetInstanceConfig.decodeOrNull(""))
    assertNull(WidgetInstanceConfig.decodeOrNull("malformed"))
  }

  @Test
  fun singleCitySnapshot_respectsSelectedCityAndOverrides() {
    val prefs = UserPreferences(
      savedCityIds = listOf("new_york", "london", "tokyo"),
      timeFormat = TimeFormatPreference.HOUR_12,
      clockStyle = ClockStylePreference.DIGITAL,
      theme = ThemePreference.LIGHT,
    )
    val config = WidgetInstanceConfig(
      selectedCityIds = listOf("tokyo"),
      clockStyle = WidgetClockStyle.ANALOG,
      timeFormat = WidgetTimeFormat.HOUR_24,
      themeMode = WidgetThemeMode.DARK,
    )

    val snapshot = WidgetDataRepository.resolveRenderSnapshot(
      userPreferences = prefs,
      widgetConfig = config,
      cityRepository = cityRepository,
      maxCities = 1,
      deviceIs24Hour = false,
      deviceIsDark = false,
      instant = fixedInstant,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    )

    assertFalse(snapshot.isEmpty)
    assertEquals(1, snapshot.cities.size)
    assertEquals("tokyo", snapshot.cities[0].city.id)
    assertEquals("21:00", snapshot.cities[0].timeDigits)
    assertNull(snapshot.cities[0].amPmMarker)
    assertEquals(ClockStylePreference.ANALOG, snapshot.clockStyle)
    assertTrue(snapshot.use24Hour)
    assertTrue(snapshot.isDarkTheme)
  }

  @Test
  fun multiCitySnapshot_fallsBackGracefullyWhenConfiguredCityWasRemoved() {
    val prefs = UserPreferences(
      savedCityIds = listOf("london", "new_delhi", "sydney"),
      favoriteCityIds = setOf("sydney"),
      sortFavoritesFirst = true,
      timeFormat = TimeFormatPreference.HOUR_12,
      clockStyle = ClockStylePreference.DIGITAL,
      theme = ThemePreference.SYSTEM,
    )
    // Configured city "tokyo" was deleted from the app -> should fall back to saved cities with favourite first
    val config = WidgetInstanceConfig(
      selectedCityIds = listOf("tokyo"),
      clockStyle = WidgetClockStyle.FOLLOW_APP,
      timeFormat = WidgetTimeFormat.FOLLOW_APP,
      themeMode = WidgetThemeMode.FOLLOW_APP,
    )

    val snapshot = WidgetDataRepository.resolveRenderSnapshot(
      userPreferences = prefs,
      widgetConfig = config,
      cityRepository = cityRepository,
      maxCities = 4,
      deviceIs24Hour = true,
      deviceIsDark = true,
      instant = fixedInstant,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    )

    assertEquals(listOf("sydney", "london", "new_delhi"), snapshot.cities.map { it.city.id })
    assertFalse(snapshot.use24Hour) // App preference is HOUR_12
    assertTrue(snapshot.isDarkTheme) // App preference SYSTEM + deviceIsDark = true
  }

  @Test
  fun snapshot_returnsEmptyWhenNoSavedCitiesExist() {
    val snapshot = WidgetDataRepository.resolveRenderSnapshot(
      userPreferences = UserPreferences(savedCityIds = emptyList()),
      widgetConfig = null,
      cityRepository = cityRepository,
      maxCities = 4,
      deviceIs24Hour = false,
      deviceIsDark = false,
      instant = fixedInstant,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    )

    assertTrue(snapshot.isEmpty)
    assertEquals(0, snapshot.cities.size)
  }

  @Test
  fun analogWidgetBitmapRenderer_producesCompactNonNullBitmapInLightAndDark() {
    val lightDial = AnalogWidgetBitmapRenderer.renderDial(
      hour24 = 10,
      minute = 10,
      isDarkTheme = false,
    )
    val darkDial = AnalogWidgetBitmapRenderer.renderDial(
      hour24 = 22,
      minute = 45,
      isDarkTheme = true,
      sizePx = 140,
    )

    assertNotNull(lightDial)
    assertEquals(160, lightDial.width)
    assertEquals(160, lightDial.height)

    assertNotNull(darkDial)
    assertEquals(140, darkDial.width)
    assertEquals(140, darkDial.height)
  }
}
