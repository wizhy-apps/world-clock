package `in`.wizhy.worldclock

import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.data.CityRepository
import `in`.wizhy.worldclock.data.ClockStylePreference
import `in`.wizhy.worldclock.data.DataStorePreferencesRepository
import `in`.wizhy.worldclock.data.PreferencesRepository
import `in`.wizhy.worldclock.data.RemovedCitySnapshot
import `in`.wizhy.worldclock.data.ThemePreference
import `in`.wizhy.worldclock.data.TimeFormatPreference
import `in`.wizhy.worldclock.data.UserPreferences
import `in`.wizhy.worldclock.data.WorldRegion
import `in`.wizhy.worldclock.util.BusinessHoursSchedule
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemoryPreferencesRepository(
  initial: UserPreferences = UserPreferences(),
) : PreferencesRepository {

  private val state = MutableStateFlow(initial)
  override val userPreferencesFlow: Flow<UserPreferences> = state

  override suspend fun addCity(city: City, cityRepository: CityRepository): Boolean {
    val existing = cityRepository.resolveSavedCities(
      state.value.savedCityIds,
      state.value.customCities,
    )
    val recent = (listOf(city.id) + state.value.recentCityIds.filterNot { it == city.id })
      .take(DataStorePreferencesRepository.MAX_RECENT_CITIES)
    if (existing.any { it.id == city.id }) {
      state.value = state.value.copy(recentCityIds = recent)
      return false
    }
    state.value = state.value.copy(
      savedCityIds = existing.map { it.id } + city.id,
      recentCityIds = recent,
    )
    return true
  }

  override suspend fun addCustomCity(
    name: String,
    country: String,
    timeZoneId: String,
  ): City {
    val cleanName = name.trim()
    val cleanCountry = country.trim().ifEmpty {
      timeZoneId.substringBefore("/", missingDelimiterValue = "Custom")
    }
    val city = City(
      id = "custom_${UUID.randomUUID().toString().replace("-", "").take(12)}",
      name = cleanName,
      country = cleanCountry,
      countryCode = "",
      timeZoneId = timeZoneId.trim(),
      region = WorldRegion.UTC,
    )
    val recent = (listOf(city.id) + state.value.recentCityIds.filterNot { it == city.id })
      .take(DataStorePreferencesRepository.MAX_RECENT_CITIES)
    state.value = state.value.copy(
      savedCityIds = state.value.savedCityIds + city.id,
      customCities = state.value.customCities + city,
      recentCityIds = recent,
    )
    return city
  }

  override suspend fun removeCity(cityId: String) {
    state.value = state.value.copy(
      savedCityIds = state.value.savedCityIds.filterNot { it == cityId },
      customCities = state.value.customCities.filterNot { it.id == cityId },
      recentCityIds = state.value.recentCityIds.filterNot { it == cityId },
      favoriteCityIds = state.value.favoriteCityIds - cityId,
      referenceCityId = if (state.value.referenceCityId == cityId) null else state.value.referenceCityId,
      cityBusinessHoursOverrides = state.value.cityBusinessHoursOverrides - cityId,
      cityNicknames = state.value.cityNicknames - cityId,
    )
  }

  override suspend fun restoreRemovedCity(snapshot: RemovedCitySnapshot) {
    val cur = state.value
    val updatedIds = cur.savedCityIds.toMutableList()
    if (!updatedIds.contains(snapshot.city.id)) {
      updatedIds.add(snapshot.originalIndex.coerceIn(0, updatedIds.size), snapshot.city.id)
    }
    val updatedCustom = if (snapshot.isCustomCity && cur.customCities.none { it.id == snapshot.city.id }) {
      cur.customCities + snapshot.city
    } else {
      cur.customCities
    }
    val updatedFavs = if (snapshot.wasFavorite) cur.favoriteCityIds + snapshot.city.id else cur.favoriteCityIds
    val updatedRef = if (snapshot.wasReferenceCity) snapshot.city.id else cur.referenceCityId
    val updatedNicknames = if (!snapshot.nickname.isNullOrBlank()) {
      cur.cityNicknames + (snapshot.city.id to snapshot.nickname)
    } else {
      cur.cityNicknames
    }
    val updatedOverrides = if (snapshot.businessHoursOverride != null) {
      cur.cityBusinessHoursOverrides + (snapshot.city.id to snapshot.businessHoursOverride)
    } else {
      cur.cityBusinessHoursOverrides
    }
    state.value = cur.copy(
      savedCityIds = updatedIds,
      customCities = updatedCustom,
      favoriteCityIds = updatedFavs,
      referenceCityId = updatedRef,
      cityNicknames = updatedNicknames,
      cityBusinessHoursOverrides = updatedOverrides,
    )
  }

  override suspend fun reorderCities(orderedCityIds: List<String>) {
    state.value = state.value.copy(savedCityIds = orderedCityIds)
  }

  override suspend fun toggleFavoriteCity(cityId: String) {
    val current = state.value.favoriteCityIds
    val updated = if (current.contains(cityId)) current - cityId else current + cityId
    state.value = state.value.copy(favoriteCityIds = updated)
  }

  override suspend fun setSortFavoritesFirst(enabled: Boolean) {
    state.value = state.value.copy(sortFavoritesFirst = enabled)
  }

  override suspend fun setShowSeconds(enabled: Boolean) {
    state.value = state.value.copy(showSeconds = enabled)
  }

  override suspend fun setCompactMode(enabled: Boolean) {
    state.value = state.value.copy(compactMode = enabled)
  }

  override suspend fun setCityNickname(cityId: String, nickname: String?) {
    val clean = nickname?.trim()?.take(DataStorePreferencesRepository.MAX_NICKNAME_LENGTH).orEmpty()
    val updated = if (clean.isEmpty()) {
      state.value.cityNicknames - cityId
    } else {
      state.value.cityNicknames + (cityId to clean)
    }
    state.value = state.value.copy(cityNicknames = updated)
  }

  override suspend fun setReferenceCityId(cityId: String?) {
    state.value = state.value.copy(referenceCityId = cityId)
  }

  override suspend fun setDefaultBusinessHours(schedule: BusinessHoursSchedule) {
    state.value = state.value.copy(defaultBusinessHours = schedule)
  }

  override suspend fun setCityBusinessHours(cityId: String, schedule: BusinessHoursSchedule?) {
    val updated = if (schedule == null) {
      state.value.cityBusinessHoursOverrides - cityId
    } else {
      state.value.cityBusinessHoursOverrides + (cityId to schedule)
    }
    state.value = state.value.copy(cityBusinessHoursOverrides = updated)
  }

  override suspend fun recordRecentCity(cityId: String) {
    val recent = (listOf(cityId) + state.value.recentCityIds.filterNot { it == cityId })
      .take(DataStorePreferencesRepository.MAX_RECENT_CITIES)
    state.value = state.value.copy(recentCityIds = recent)
  }

  override suspend fun clearRecentCities() {
    state.value = state.value.copy(recentCityIds = emptyList())
  }

  override suspend fun setTimeFormat(format: TimeFormatPreference) {
    state.value = state.value.copy(timeFormat = format)
  }

  override suspend fun setClockStyle(style: ClockStylePreference) {
    state.value = state.value.copy(clockStyle = style)
  }

  override suspend fun setTheme(theme: ThemePreference) {
    state.value = state.value.copy(theme = theme)
  }
}

class CityRepositoryAndPreferencesTest {

  private val repository = CityRepository()
  private val winterInstant = Instant.parse("2026-01-15T12:00:00Z")
  private val summerInstant = Instant.parse("2026-07-15T12:00:00Z")

  @Test
  fun expandedCatalogContainsHundredsOfGlobalCitiesAndPopularList() {
    val allCities = repository.getAllCities()
    assertTrue("Expected >300 searchable global cities, found ${allCities.size}", allCities.size > 300)

    val popular = repository.getPopularCities()
    assertTrue(popular.size >= 10)
    assertTrue(popular.any { it.id == "new_york" })
    assertTrue(popular.any { it.id == "london" })
    assertTrue(popular.any { it.id == "tokyo" })
    assertTrue(popular.any { it.id == "new_delhi" })

    // Verify an IANA-expanded city outside the curated list is searchable
    val tbilisi = repository.searchCities("tbilisi", instant = winterInstant)
    assertTrue(tbilisi.any { it.timeZoneId == "Asia/Tbilisi" })
  }

  @Test
  fun searchMatchesByCityCountryTimeZoneAbbreviationOffsetAndIanaId() {
    val londonResults = repository.searchCities("lon", instant = winterInstant)
    assertEquals("London", londonResults.first().name)

    val indiaResults = repository.searchCities("india", instant = winterInstant)
    assertTrue(indiaResults.any { it.name == "New Delhi" })

    // Search by IANA time zone ID
    val ianaResults = repository.searchCities("America/New_York", instant = winterInstant)
    assertTrue(ianaResults.any { it.id == "new_york" })

    // Search by UTC offset (+5:30 and UTC+05:30 and -5)
    val offsetIndia = repository.searchCities("+5:30", instant = winterInstant)
    assertTrue(offsetIndia.any { it.id == "new_delhi" })

    val offsetNyWinter = repository.searchCities("UTC-05:00", instant = winterInstant)
    assertTrue(offsetNyWinter.any { it.id == "new_york" })

    // Search by live DST-aware abbreviation (EDT in summer, EST in winter)
    val edtSummer = repository.searchCities("EDT", instant = summerInstant)
    assertTrue(edtSummer.any { it.id == "new_york" })

    val bstSummer = repository.searchCities("BST", instant = summerInstant)
    assertTrue(bstSummer.any { it.id == "london" })

    // Diacritic-insensitive search
    val saoResults = repository.searchCities("sao", instant = winterInstant)
    assertTrue(saoResults.any { it.name == "São Paulo" })

    // Search by ISO country code (case-insensitive)
    val jpResults = repository.searchCities("JP", instant = winterInstant)
    assertTrue(jpResults.any { it.id == "tokyo" })
    val gbResults = repository.searchCities("gb", instant = winterInstant)
    assertTrue(gbResults.any { it.id == "london" })
    val inResults = repository.searchCities("IN", instant = winterInstant)
    assertTrue(inResults.any { it.id == "new_delhi" })

    // Region filter
    val oceaniaResults = repository.searchCities("", WorldRegion.OCEANIA, instant = winterInstant)
    assertTrue(oceaniaResults.isNotEmpty())
    assertTrue(oceaniaResults.all { it.region == WorldRegion.OCEANIA })
  }

  @Test
  fun resolveSavedCitiesAllowsMultipleCitiesInSameZoneAndDropsInvalidEntries() {
    val customPune = City(
      id = "custom_pune",
      name = "Pune",
      country = "India",
      countryCode = "IN",
      timeZoneId = "Asia/Kolkata",
    )
    val resolved = repository.resolveSavedCities(
      savedIds = listOf("new_delhi", "invalid_corrupted_id", "mumbai", "custom_pune", "tokyo", "tokyo", ""),
      customCities = listOf(customPune),
    )
    assertEquals(listOf("new_delhi", "mumbai", "custom_pune", "tokyo"), resolved.map { it.id })
  }

  @Test
  fun supportsUnlimitedCitiesRecentHistoryClearAndSettings() = runTest {
    val prefs = InMemoryPreferencesRepository()
    val newDelhi = repository.getCityById("new_delhi")!!
    val mumbai = repository.getCityById("mumbai")!!
    val newYork = repository.getCityById("new_york")!!
    val tokyo = repository.getCityById("tokyo")!!

    assertTrue(prefs.addCity(newDelhi, repository))
    assertFalse("Exact same city should not be duplicated", prefs.addCity(newDelhi, repository))
    assertTrue("Different city in same IANA zone should be allowed", prefs.addCity(mumbai, repository))
    assertTrue(prefs.addCity(newYork, repository))
    assertTrue(prefs.addCity(tokyo, repository))

    // Most recently added city is first in recent history
    assertEquals(listOf("tokyo", "new_york", "mumbai", "new_delhi"), prefs.userPreferencesFlow.first().recentCityIds)

    prefs.clearRecentCities()
    assertTrue(prefs.userPreferencesFlow.first().recentCityIds.isEmpty())

    val customAustin = prefs.addCustomCity("Austin", "United States", "America/Chicago")
    val saved = prefs.userPreferencesFlow.first()
    assertEquals(listOf("new_delhi", "mumbai", "new_york", "tokyo", customAustin.id), saved.savedCityIds)
    assertEquals(listOf(customAustin.id), saved.recentCityIds)

    prefs.reorderCities(listOf(customAustin.id, "tokyo", "new_delhi", "mumbai", "new_york"))
    assertEquals(
      listOf(customAustin.id, "tokyo", "new_delhi", "mumbai", "new_york"),
      prefs.userPreferencesFlow.first().savedCityIds,
    )

    prefs.removeCity(customAustin.id)
    assertTrue(prefs.userPreferencesFlow.first().customCities.isEmpty())

    prefs.toggleFavoriteCity("tokyo")
    prefs.toggleFavoriteCity("new_york")
    assertEquals(setOf("tokyo", "new_york"), prefs.userPreferencesFlow.first().favoriteCityIds)
    prefs.toggleFavoriteCity("new_york")
    assertEquals(setOf("tokyo"), prefs.userPreferencesFlow.first().favoriteCityIds)

    prefs.setTheme(ThemePreference.DARK)
    prefs.setClockStyle(ClockStylePreference.ANALOG)
    prefs.setTimeFormat(TimeFormatPreference.HOUR_24)
    prefs.setShowSeconds(true)
    prefs.setSortFavoritesFirst(false)
    val customSchedule = BusinessHoursSchedule(
      startHour = 10,
      startMinute = 0,
      endHour = 18,
      endMinute = 30,
      workingDays = BusinessHoursSchedule.SUN_TO_THU,
    )
    prefs.setReferenceCityId("new_delhi")
    prefs.setDefaultBusinessHours(customSchedule)
    prefs.setCityBusinessHours("tokyo", customSchedule)

    val latest = prefs.userPreferencesFlow.first()
    assertEquals(ThemePreference.DARK, latest.theme)
    assertEquals(ClockStylePreference.ANALOG, latest.clockStyle)
    assertEquals(TimeFormatPreference.HOUR_24, latest.timeFormat)
    assertTrue(latest.showSeconds)
    assertFalse(latest.sortFavoritesFirst)
    assertEquals("new_delhi", latest.referenceCityId)
    assertEquals(customSchedule, latest.defaultBusinessHours)
    assertEquals(customSchedule, latest.cityBusinessHoursOverrides["tokyo"])
  }
}
