package `in`.wizhy.worldclock.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import `in`.wizhy.worldclock.util.BusinessHoursSchedule
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class TimeFormatPreference(val storageValue: String) {
  DEVICE_DEFAULT("device_default"),
  HOUR_12("12h"),
  HOUR_24("24h");

  companion object {
    fun fromStorageValue(value: String?): TimeFormatPreference =
      entries.firstOrNull { it.storageValue == value } ?: DEVICE_DEFAULT
  }
}

enum class ThemePreference(val storageValue: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark");

  companion object {
    fun fromStorageValue(value: String?): ThemePreference =
      entries.firstOrNull { it.storageValue == value } ?: SYSTEM
  }
}

enum class ClockStylePreference(val storageValue: String) {
  DIGITAL("digital"),
  ANALOG("analog");

  companion object {
    fun fromStorageValue(value: String?): ClockStylePreference =
      entries.firstOrNull { it.storageValue == value } ?: DIGITAL
  }
}

data class RemovedCitySnapshot(
  val city: City,
  val originalIndex: Int,
  val isCustomCity: Boolean,
  val wasFavorite: Boolean,
  val wasReferenceCity: Boolean,
  val nickname: String?,
  val businessHoursOverride: BusinessHoursSchedule?,
)

data class UserPreferences(
  val savedCityIds: List<String> = emptyList(),
  val customCities: List<City> = emptyList(),
  val recentCityIds: List<String> = emptyList(),
  val favoriteCityIds: Set<String> = emptySet(),
  val sortFavoritesFirst: Boolean = true,
  val showSeconds: Boolean = false,
  val compactMode: Boolean = false,
  val referenceCityId: String? = null,
  val defaultBusinessHours: BusinessHoursSchedule = BusinessHoursSchedule.DEFAULT,
  val cityBusinessHoursOverrides: Map<String, BusinessHoursSchedule> = emptyMap(),
  val cityNicknames: Map<String, String> = emptyMap(),
  val timeFormat: TimeFormatPreference = TimeFormatPreference.DEVICE_DEFAULT,
  val clockStyle: ClockStylePreference = ClockStylePreference.DIGITAL,
  val theme: ThemePreference = ThemePreference.SYSTEM,
)

interface PreferencesRepository {
  val userPreferencesFlow: Flow<UserPreferences>
  suspend fun addCity(city: City, cityRepository: CityRepository): Boolean
  suspend fun addCustomCity(name: String, country: String, timeZoneId: String): City
  suspend fun removeCity(cityId: String)
  suspend fun restoreRemovedCity(snapshot: RemovedCitySnapshot) {}
  suspend fun reorderCities(orderedCityIds: List<String>)
  suspend fun toggleFavoriteCity(cityId: String)
  suspend fun setSortFavoritesFirst(enabled: Boolean)
  suspend fun setShowSeconds(enabled: Boolean)
  suspend fun setCompactMode(enabled: Boolean) {}
  suspend fun setCityNickname(cityId: String, nickname: String?) {}
  suspend fun setReferenceCityId(cityId: String?)
  suspend fun setDefaultBusinessHours(schedule: BusinessHoursSchedule)
  suspend fun setCityBusinessHours(cityId: String, schedule: BusinessHoursSchedule?)
  suspend fun recordRecentCity(cityId: String)
  suspend fun clearRecentCities()
  suspend fun setTimeFormat(format: TimeFormatPreference)
  suspend fun setClockStyle(style: ClockStylePreference)
  suspend fun setTheme(theme: ThemePreference)
}

private val Context.worldClockDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "world_clock_preferences"
)

class DataStorePreferencesRepository(
  private val dataStore: DataStore<Preferences>,
) : PreferencesRepository {

  constructor(context: Context) : this(context.applicationContext.worldClockDataStore)

  override val userPreferencesFlow: Flow<UserPreferences> = dataStore.data
    .catch { exception ->
      if (exception is IOException) {
        emit(emptyPreferences())
      } else {
        throw exception
      }
    }
    .map { prefs ->
      val cityIds = parseIds(prefs[KEY_SAVED_CITIES])
      val customCities = decodeCustomCities(prefs[KEY_CUSTOM_CITIES])
      val recentIds = parseIds(prefs[KEY_RECENT_CITIES])
      val favoriteIds = parseIds(prefs[KEY_FAVORITE_CITIES]).toSet()
      val referenceId = prefs[KEY_REFERENCE_CITY_ID]?.trim()?.ifEmpty { null }
      val defaultHours = BusinessHoursSchedule.decodeOrNull(prefs[KEY_DEFAULT_BUSINESS_HOURS])
        ?: BusinessHoursSchedule.DEFAULT
      val overrides = decodeBusinessHoursOverrides(prefs[KEY_CITY_BUSINESS_HOURS])
      val nicknames = decodeNicknames(prefs[KEY_CITY_NICKNAMES])
      UserPreferences(
        savedCityIds = cityIds,
        customCities = customCities,
        recentCityIds = recentIds,
        favoriteCityIds = favoriteIds,
        sortFavoritesFirst = prefs[KEY_SORT_FAVORITES_FIRST] ?: true,
        showSeconds = prefs[KEY_SHOW_SECONDS] ?: false,
        compactMode = prefs[KEY_COMPACT_MODE] ?: false,
        referenceCityId = referenceId,
        defaultBusinessHours = defaultHours,
        cityBusinessHoursOverrides = overrides,
        cityNicknames = nicknames,
        timeFormat = TimeFormatPreference.fromStorageValue(prefs[KEY_TIME_FORMAT]),
        clockStyle = ClockStylePreference.fromStorageValue(prefs[KEY_CLOCK_STYLE]),
        theme = ThemePreference.fromStorageValue(prefs[KEY_THEME]),
      )
    }

  override suspend fun addCity(city: City, cityRepository: CityRepository): Boolean {
    var added = false
    dataStore.edit { prefs ->
      val currentIds = parseIds(prefs[KEY_SAVED_CITIES])
      val customCities = decodeCustomCities(prefs[KEY_CUSTOM_CITIES])
      val existingCities = cityRepository.resolveSavedCities(currentIds, customCities)
      val alreadyExists = existingCities.any { it.id == city.id }
      if (!alreadyExists) {
        val updated = existingCities.map { it.id } + city.id
        prefs[KEY_SAVED_CITIES] = updated.joinToString(CITY_DELIMITER)
        added = true
      }
      prefs[KEY_RECENT_CITIES] = prependRecentId(parseIds(prefs[KEY_RECENT_CITIES]), city.id)
        .joinToString(CITY_DELIMITER)
    }
    return added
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
    val newCity = City(
      id = "custom_${UUID.randomUUID().toString().replace("-", "").take(12)}",
      name = cleanName,
      country = cleanCountry,
      countryCode = "",
      timeZoneId = timeZoneId.trim(),
      region = WorldRegion.UTC,
    )
    dataStore.edit { prefs ->
      val currentIds = parseIds(prefs[KEY_SAVED_CITIES])
      val existingCustom = decodeCustomCities(prefs[KEY_CUSTOM_CITIES])
      val updatedCustom = existingCustom + newCity
      prefs[KEY_CUSTOM_CITIES] = encodeCustomCities(updatedCustom)
      prefs[KEY_SAVED_CITIES] = (currentIds + newCity.id).joinToString(CITY_DELIMITER)
      prefs[KEY_RECENT_CITIES] = prependRecentId(parseIds(prefs[KEY_RECENT_CITIES]), newCity.id)
        .joinToString(CITY_DELIMITER)
    }
    return newCity
  }

  override suspend fun removeCity(cityId: String) {
    dataStore.edit { prefs ->
      val updatedIds = parseIds(prefs[KEY_SAVED_CITIES]).filterNot { it == cityId }
      prefs[KEY_SAVED_CITIES] = updatedIds.joinToString(CITY_DELIMITER)
      val updatedCustom = decodeCustomCities(prefs[KEY_CUSTOM_CITIES]).filterNot { it.id == cityId }
      prefs[KEY_CUSTOM_CITIES] = encodeCustomCities(updatedCustom)
      val updatedRecent = parseIds(prefs[KEY_RECENT_CITIES]).filterNot { it == cityId }
      prefs[KEY_RECENT_CITIES] = updatedRecent.joinToString(CITY_DELIMITER)
      val updatedFavorites = parseIds(prefs[KEY_FAVORITE_CITIES]).filterNot { it == cityId }
      prefs[KEY_FAVORITE_CITIES] = updatedFavorites.joinToString(CITY_DELIMITER)
      if (prefs[KEY_REFERENCE_CITY_ID]?.trim() == cityId) {
        prefs[KEY_REFERENCE_CITY_ID] = ""
      }
      val updatedOverrides = decodeBusinessHoursOverrides(prefs[KEY_CITY_BUSINESS_HOURS]) - cityId
      prefs[KEY_CITY_BUSINESS_HOURS] = encodeBusinessHoursOverrides(updatedOverrides)
      val updatedNicknames = decodeNicknames(prefs[KEY_CITY_NICKNAMES]) - cityId
      prefs[KEY_CITY_NICKNAMES] = encodeNicknames(updatedNicknames)
    }
  }

  override suspend fun restoreRemovedCity(snapshot: RemovedCitySnapshot) {
    dataStore.edit { prefs ->
      if (snapshot.isCustomCity) {
        val existingCustom = decodeCustomCities(prefs[KEY_CUSTOM_CITIES])
        if (existingCustom.none { it.id == snapshot.city.id }) {
          prefs[KEY_CUSTOM_CITIES] = encodeCustomCities(existingCustom + snapshot.city)
        }
      }
      val currentIds = parseIds(prefs[KEY_SAVED_CITIES]).toMutableList()
      if (!currentIds.contains(snapshot.city.id)) {
        val insertIndex = snapshot.originalIndex.coerceIn(0, currentIds.size)
        currentIds.add(insertIndex, snapshot.city.id)
        prefs[KEY_SAVED_CITIES] = currentIds.joinToString(CITY_DELIMITER)
      }
      if (snapshot.wasFavorite) {
        val currentFavs = parseIds(prefs[KEY_FAVORITE_CITIES]).toMutableList()
        if (!currentFavs.contains(snapshot.city.id)) {
          currentFavs.add(snapshot.city.id)
          prefs[KEY_FAVORITE_CITIES] = currentFavs.joinToString(CITY_DELIMITER)
        }
      }
      if (snapshot.wasReferenceCity) {
        prefs[KEY_REFERENCE_CITY_ID] = snapshot.city.id
      }
      val cleanNickname = snapshot.nickname?.trim().orEmpty()
      if (cleanNickname.isNotEmpty()) {
        val currentNicknames = decodeNicknames(prefs[KEY_CITY_NICKNAMES]).toMutableMap()
        currentNicknames[snapshot.city.id] = cleanNickname
        prefs[KEY_CITY_NICKNAMES] = encodeNicknames(currentNicknames)
      }
      if (snapshot.businessHoursOverride != null) {
        val currentOverrides = decodeBusinessHoursOverrides(prefs[KEY_CITY_BUSINESS_HOURS]).toMutableMap()
        currentOverrides[snapshot.city.id] = snapshot.businessHoursOverride
        prefs[KEY_CITY_BUSINESS_HOURS] = encodeBusinessHoursOverrides(currentOverrides)
      }
    }
  }

  override suspend fun reorderCities(orderedCityIds: List<String>) {
    dataStore.edit { prefs ->
      val cleaned = orderedCityIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
      prefs[KEY_SAVED_CITIES] = cleaned.joinToString(CITY_DELIMITER)
    }
  }

  override suspend fun toggleFavoriteCity(cityId: String) {
    val trimmed = cityId.trim()
    if (trimmed.isEmpty()) return
    dataStore.edit { prefs ->
      val current = parseIds(prefs[KEY_FAVORITE_CITIES]).toMutableList()
      if (!current.remove(trimmed)) {
        current.add(trimmed)
      }
      prefs[KEY_FAVORITE_CITIES] = current.distinct().joinToString(CITY_DELIMITER)
    }
  }

  override suspend fun setSortFavoritesFirst(enabled: Boolean) {
    dataStore.edit { prefs ->
      prefs[KEY_SORT_FAVORITES_FIRST] = enabled
    }
  }

  override suspend fun setShowSeconds(enabled: Boolean) {
    dataStore.edit { prefs ->
      prefs[KEY_SHOW_SECONDS] = enabled
    }
  }

  override suspend fun setCompactMode(enabled: Boolean) {
    dataStore.edit { prefs ->
      prefs[KEY_COMPACT_MODE] = enabled
    }
  }

  override suspend fun setCityNickname(cityId: String, nickname: String?) {
    val trimmedId = cityId.trim()
    if (trimmedId.isEmpty()) return
    val cleanLabel = nickname?.trim()?.take(MAX_NICKNAME_LENGTH).orEmpty()
    dataStore.edit { prefs ->
      val current = decodeNicknames(prefs[KEY_CITY_NICKNAMES]).toMutableMap()
      if (cleanLabel.isEmpty()) {
        current.remove(trimmedId)
      } else {
        current[trimmedId] = cleanLabel
      }
      prefs[KEY_CITY_NICKNAMES] = encodeNicknames(current)
    }
  }

  override suspend fun setReferenceCityId(cityId: String?) {
    dataStore.edit { prefs ->
      prefs[KEY_REFERENCE_CITY_ID] = cityId?.trim().orEmpty()
    }
  }

  override suspend fun setDefaultBusinessHours(schedule: BusinessHoursSchedule) {
    dataStore.edit { prefs ->
      prefs[KEY_DEFAULT_BUSINESS_HOURS] = schedule.encode()
    }
  }

  override suspend fun setCityBusinessHours(cityId: String, schedule: BusinessHoursSchedule?) {
    val trimmed = cityId.trim()
    if (trimmed.isEmpty()) return
    dataStore.edit { prefs ->
      val current = decodeBusinessHoursOverrides(prefs[KEY_CITY_BUSINESS_HOURS]).toMutableMap()
      if (schedule == null) {
        current.remove(trimmed)
      } else {
        current[trimmed] = schedule
      }
      prefs[KEY_CITY_BUSINESS_HOURS] = encodeBusinessHoursOverrides(current)
    }
  }

  override suspend fun recordRecentCity(cityId: String) {
    val trimmed = cityId.trim()
    if (trimmed.isEmpty()) return
    dataStore.edit { prefs ->
      prefs[KEY_RECENT_CITIES] = prependRecentId(parseIds(prefs[KEY_RECENT_CITIES]), trimmed)
        .joinToString(CITY_DELIMITER)
    }
  }

  override suspend fun clearRecentCities() {
    dataStore.edit { prefs ->
      prefs[KEY_RECENT_CITIES] = ""
    }
  }

  override suspend fun setTimeFormat(format: TimeFormatPreference) {
    dataStore.edit { prefs ->
      prefs[KEY_TIME_FORMAT] = format.storageValue
    }
  }

  override suspend fun setClockStyle(style: ClockStylePreference) {
    dataStore.edit { prefs ->
      prefs[KEY_CLOCK_STYLE] = style.storageValue
    }
  }

  override suspend fun setTheme(theme: ThemePreference) {
    dataStore.edit { prefs ->
      prefs[KEY_THEME] = theme.storageValue
    }
  }

  private fun prependRecentId(existing: List<String>, cityId: String): List<String> =
    (listOf(cityId) + existing.filterNot { it == cityId }).take(MAX_RECENT_CITIES)

  private fun parseIds(raw: String?): List<String> =
    raw.orEmpty()
      .split(CITY_DELIMITER)
      .map { it.trim() }
      .filter { it.isNotEmpty() }

  private fun encodeCustomCities(cities: List<City>): String =
    cities.joinToString(RECORD_DELIMITER) { city ->
      listOf(city.id, city.name, city.country, city.countryCode, city.timeZoneId)
        .joinToString(FIELD_DELIMITER) { encodeField(it) }
    }

  private fun decodeCustomCities(raw: String?): List<City> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(RECORD_DELIMITER).mapNotNull { record ->
      val parts = record.split(FIELD_DELIMITER)
      if (parts.size < 5) return@mapNotNull null
      try {
        val id = decodeField(parts[0])
        val name = decodeField(parts[1])
        val country = decodeField(parts[2])
        val countryCode = decodeField(parts[3])
        val timeZoneId = decodeField(parts[4])
        if (id.isBlank() || name.isBlank() || timeZoneId.isBlank()) {
          null
        } else {
          City(
            id = id,
            name = name,
            country = country,
            countryCode = countryCode,
            timeZoneId = timeZoneId,
          )
        }
      } catch (_: Exception) {
        null
      }
    }
  }

  private fun encodeBusinessHoursOverrides(
    overrides: Map<String, BusinessHoursSchedule>,
  ): String = overrides.entries.joinToString(RECORD_DELIMITER) { (cityId, schedule) ->
    "${encodeField(cityId)}$FIELD_DELIMITER${schedule.encode()}"
  }

  private fun decodeBusinessHoursOverrides(
    raw: String?,
  ): Map<String, BusinessHoursSchedule> {
    if (raw.isNullOrBlank()) return emptyMap()
    val result = LinkedHashMap<String, BusinessHoursSchedule>()
    for (record in raw.split(RECORD_DELIMITER)) {
      val parts = record.split(FIELD_DELIMITER)
      if (parts.size < 2) continue
      try {
        val cityId = decodeField(parts[0]).trim()
        val schedule = BusinessHoursSchedule.decodeOrNull(parts[1])
        if (cityId.isNotEmpty() && schedule != null) {
          result[cityId] = schedule
        }
      } catch (_: Exception) {
        // Ignore corrupted override entry
      }
    }
    return result
  }

  private fun encodeNicknames(nicknames: Map<String, String>): String =
    nicknames.entries.joinToString(RECORD_DELIMITER) { (cityId, label) ->
      "${encodeField(cityId)}$FIELD_DELIMITER${encodeField(label)}"
    }

  private fun decodeNicknames(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    val result = LinkedHashMap<String, String>()
    for (record in raw.split(RECORD_DELIMITER)) {
      val parts = record.split(FIELD_DELIMITER)
      if (parts.size < 2) continue
      try {
        val cityId = decodeField(parts[0]).trim()
        val label = decodeField(parts[1]).trim()
        if (cityId.isNotEmpty() && label.isNotEmpty()) {
          result[cityId] = label
        }
      } catch (_: Exception) {
        // Ignore corrupted nickname entry
      }
    }
    return result
  }

  private fun encodeField(value: String): String =
    URLEncoder.encode(value, StandardCharsets.UTF_8.name())

  private fun decodeField(value: String): String =
    URLDecoder.decode(value, StandardCharsets.UTF_8.name())

  companion object {
    private val KEY_SAVED_CITIES = stringPreferencesKey("saved_cities_ordered")
    private val KEY_CUSTOM_CITIES = stringPreferencesKey("saved_custom_cities_v1")
    private val KEY_RECENT_CITIES = stringPreferencesKey("recent_searched_cities_v1")
    private val KEY_FAVORITE_CITIES = stringPreferencesKey("favorite_cities_v1")
    private val KEY_SORT_FAVORITES_FIRST = booleanPreferencesKey("sort_favorites_first_v1")
    private val KEY_SHOW_SECONDS = booleanPreferencesKey("show_seconds_v1")
    private val KEY_COMPACT_MODE = booleanPreferencesKey("compact_mode_v1")
    private val KEY_REFERENCE_CITY_ID = stringPreferencesKey("reference_city_id_v1")
    private val KEY_DEFAULT_BUSINESS_HOURS = stringPreferencesKey("default_business_hours_v1")
    private val KEY_CITY_BUSINESS_HOURS = stringPreferencesKey("city_business_hours_v1")
    private val KEY_CITY_NICKNAMES = stringPreferencesKey("city_nicknames_v1")
    private val KEY_TIME_FORMAT = stringPreferencesKey("time_format_preference")
    private val KEY_CLOCK_STYLE = stringPreferencesKey("clock_style_preference")
    private val KEY_THEME = stringPreferencesKey("theme_preference")
    private const val CITY_DELIMITER = "|"
    private const val RECORD_DELIMITER = "\n"
    private const val FIELD_DELIMITER = "\t"
    const val MAX_RECENT_CITIES = 8
    const val MAX_NICKNAME_LENGTH = 28
  }
}
