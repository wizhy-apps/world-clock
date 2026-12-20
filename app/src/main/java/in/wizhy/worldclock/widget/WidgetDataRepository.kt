package `in`.wizhy.worldclock.widget

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.data.CityRepository
import `in`.wizhy.worldclock.data.ClockStylePreference
import `in`.wizhy.worldclock.data.DataStorePreferencesRepository
import `in`.wizhy.worldclock.data.ThemePreference
import `in`.wizhy.worldclock.data.TimeFormatPreference
import `in`.wizhy.worldclock.data.UserPreferences
import `in`.wizhy.worldclock.util.CityTimeResult
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first

enum class WidgetClockStyle(val storageValue: String) {
  FOLLOW_APP("follow_app"),
  DIGITAL("digital"),
  ANALOG("analog");

  companion object {
    fun fromStorageValue(raw: String?): WidgetClockStyle =
      entries.firstOrNull { it.storageValue == raw } ?: FOLLOW_APP
  }
}

enum class WidgetTimeFormat(val storageValue: String) {
  FOLLOW_APP("follow_app"),
  HOUR_12("12h"),
  HOUR_24("24h");

  companion object {
    fun fromStorageValue(raw: String?): WidgetTimeFormat =
      entries.firstOrNull { it.storageValue == raw } ?: FOLLOW_APP
  }
}

enum class WidgetThemeMode(val storageValue: String) {
  FOLLOW_APP("follow_app"),
  LIGHT("light"),
  DARK("dark");

  companion object {
    fun fromStorageValue(raw: String?): WidgetThemeMode =
      entries.firstOrNull { it.storageValue == raw } ?: FOLLOW_APP
  }
}

data class WidgetInstanceConfig(
  val selectedCityIds: List<String> = emptyList(),
  val clockStyle: WidgetClockStyle = WidgetClockStyle.FOLLOW_APP,
  val timeFormat: WidgetTimeFormat = WidgetTimeFormat.FOLLOW_APP,
  val themeMode: WidgetThemeMode = WidgetThemeMode.FOLLOW_APP,
) {
  fun encode(): String {
    val ids = selectedCityIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(",")
    return "$ids|${clockStyle.storageValue}|${timeFormat.storageValue}|${themeMode.storageValue}"
  }

  companion object {
    fun decodeOrNull(raw: String?): WidgetInstanceConfig? {
      if (raw.isNullOrBlank()) return null
      val parts = raw.split("|")
      if (parts.size < 4) return null
      val ids = parts[0].split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
      return WidgetInstanceConfig(
        selectedCityIds = ids,
        clockStyle = WidgetClockStyle.fromStorageValue(parts[1]),
        timeFormat = WidgetTimeFormat.fromStorageValue(parts[2]),
        themeMode = WidgetThemeMode.fromStorageValue(parts[3]),
      )
    }
  }
}

data class WidgetCityDisplay(
  val city: City,
  val timeDigits: String,
  val amPmMarker: String?,
  val fullFormattedTime: String,
  val shortDate: String,
  val dayOfWeek: String,
  val offsetSummary: String,
  val isDaytime: Boolean,
  val hour24: Int,
  val minute: Int,
)

data class WidgetRenderSnapshot(
  val cities: List<WidgetCityDisplay>,
  val use24Hour: Boolean,
  val clockStyle: ClockStylePreference,
  val isDarkTheme: Boolean,
) {
  val isEmpty: Boolean
    get() = cities.isEmpty()
}

private val Context.widgetConfigDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "world_clock_widget_configs",
)

/**
 * Shared widget data layer that reuses the main app's CityRepository and DataStorePreferencesRepository
 * as the single source of truth for cities and global settings, while persisting lightweight
 * per-instance widget selections and display overrides.
 */
class WidgetDataRepository(
  private val widgetConfigStore: DataStore<Preferences>,
  private val appPreferencesRepository: DataStorePreferencesRepository,
  private val cityRepository: CityRepository = CityRepository(),
) {

  constructor(context: Context) : this(
    widgetConfigStore = context.applicationContext.widgetConfigDataStore,
    appPreferencesRepository = DataStorePreferencesRepository(context.applicationContext),
    cityRepository = CityRepository(),
  )

  suspend fun getWidgetConfig(appWidgetId: Int): WidgetInstanceConfig? {
    val prefs = widgetConfigStore.data
      .catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
      }
      .first()
    return WidgetInstanceConfig.decodeOrNull(prefs[configKey(appWidgetId)])
  }

  suspend fun saveWidgetConfig(appWidgetId: Int, config: WidgetInstanceConfig) {
    widgetConfigStore.edit { prefs ->
      prefs[configKey(appWidgetId)] = config.encode()
    }
  }

  suspend fun deleteWidgetConfigs(appWidgetIds: IntArray) {
    if (appWidgetIds.isEmpty()) return
    widgetConfigStore.edit { prefs ->
      appWidgetIds.forEach { id ->
        prefs.remove(configKey(id))
      }
    }
  }

  suspend fun loadUserPreferences(): UserPreferences =
    appPreferencesRepository.userPreferencesFlow.first()

  suspend fun ensureCitiesSavedInApp(cities: List<City>) {
    cities.forEach { city ->
      appPreferencesRepository.addCity(city, cityRepository)
    }
  }

  suspend fun loadRenderSnapshot(
    appWidgetId: Int,
    maxCities: Int,
    deviceIs24Hour: Boolean,
    deviceIsDark: Boolean,
    instant: Instant = Instant.now(),
    localZoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
  ): WidgetRenderSnapshot {
    val userPrefs = loadUserPreferences()
    val config = getWidgetConfig(appWidgetId)
    return resolveRenderSnapshot(
      userPreferences = userPrefs,
      widgetConfig = config,
      cityRepository = cityRepository,
      maxCities = maxCities,
      deviceIs24Hour = deviceIs24Hour,
      deviceIsDark = deviceIsDark,
      instant = instant,
      localZoneId = localZoneId,
      locale = locale,
    )
  }

  private fun configKey(appWidgetId: Int) = stringPreferencesKey("widget_config_$appWidgetId")

  companion object {
    /**
     * Pure deterministic snapshot resolver used by both live widgets and JVM unit tests.
     */
    fun resolveRenderSnapshot(
      userPreferences: UserPreferences,
      widgetConfig: WidgetInstanceConfig?,
      cityRepository: CityRepository,
      maxCities: Int,
      deviceIs24Hour: Boolean,
      deviceIsDark: Boolean,
      instant: Instant = Instant.now(),
      localZoneId: ZoneId = ZoneId.systemDefault(),
      locale: Locale = Locale.getDefault(),
    ): WidgetRenderSnapshot {
      val savedCities = cityRepository.resolveSavedCities(
        savedIds = userPreferences.savedCityIds,
        customCities = userPreferences.customCities,
      )
      val savedById = savedCities.associateBy { it.id }

      // Prioritize favourites if user has sortFavoritesFirst enabled when falling back
      val orderedSaved = if (userPreferences.sortFavoritesFirst) {
        val (favs, rest) = savedCities.partition { userPreferences.favoriteCityIds.contains(it.id) }
        favs + rest
      } else {
        savedCities
      }

      val configuredExisting = widgetConfig?.selectedCityIds
        .orEmpty()
        .mapNotNull { savedById[it] }
        .take(maxCities)

      val resolvedCities = if (configuredExisting.isNotEmpty()) {
        configuredExisting
      } else {
        orderedSaved.take(maxCities)
      }

      val effectiveUse24Hour = when (widgetConfig?.timeFormat ?: WidgetTimeFormat.FOLLOW_APP) {
        WidgetTimeFormat.FOLLOW_APP -> TimeZoneUtils.resolveIs24Hour(
          userPreferences.timeFormat,
          deviceIs24Hour,
        )
        WidgetTimeFormat.HOUR_12 -> false
        WidgetTimeFormat.HOUR_24 -> true
      }

      val effectiveClockStyle = when (widgetConfig?.clockStyle ?: WidgetClockStyle.FOLLOW_APP) {
        WidgetClockStyle.FOLLOW_APP -> userPreferences.clockStyle
        WidgetClockStyle.DIGITAL -> ClockStylePreference.DIGITAL
        WidgetClockStyle.ANALOG -> ClockStylePreference.ANALOG
      }

      val effectiveDarkTheme = when (widgetConfig?.themeMode ?: WidgetThemeMode.FOLLOW_APP) {
        WidgetThemeMode.FOLLOW_APP -> when (userPreferences.theme) {
          ThemePreference.SYSTEM -> deviceIsDark
          ThemePreference.LIGHT -> false
          ThemePreference.DARK -> true
        }
        WidgetThemeMode.LIGHT -> false
        WidgetThemeMode.DARK -> true
      }

      val shortDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", locale)
      val displays = resolvedCities.mapNotNull { city ->
        val time = TimeZoneUtils.computeCityTime(
          timeZoneId = city.timeZoneId,
          instant = instant,
          use24Hour = effectiveUse24Hour,
          localZoneId = localZoneId,
          locale = locale,
          showSeconds = false,
        ) as? CityTimeResult.Valid ?: return@mapNotNull null

        WidgetCityDisplay(
          city = city,
          timeDigits = time.timeDigits,
          amPmMarker = time.amPmMarker,
          fullFormattedTime = time.fullFormattedTime,
          shortDate = time.zonedDateTime.format(shortDateFormatter),
          dayOfWeek = time.dayOfWeek,
          offsetSummary = time.offsetSummary,
          isDaytime = time.isDaytime,
          hour24 = time.zonedDateTime.hour,
          minute = time.zonedDateTime.minute,
        )
      }

      return WidgetRenderSnapshot(
        cities = displays,
        use24Hour = effectiveUse24Hour,
        clockStyle = effectiveClockStyle,
        isDarkTheme = effectiveDarkTheme,
      )
    }
  }
}
