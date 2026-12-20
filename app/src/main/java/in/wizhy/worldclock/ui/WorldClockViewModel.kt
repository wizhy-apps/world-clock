package `in`.wizhy.worldclock.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.data.CityRepository
import `in`.wizhy.worldclock.data.ClockStylePreference
import `in`.wizhy.worldclock.data.PreferencesRepository
import `in`.wizhy.worldclock.data.RemovedCitySnapshot
import `in`.wizhy.worldclock.data.ThemePreference
import `in`.wizhy.worldclock.data.TimeFormatPreference
import `in`.wizhy.worldclock.data.WorldRegion
import `in`.wizhy.worldclock.util.BusinessHoursSchedule
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorldClockUiState(
  val isLoaded: Boolean = false,
  val savedCities: List<City> = emptyList(),
  val displayedCities: List<City> = emptyList(),
  val savedCityIds: Set<String> = emptySet(),
  val favoriteCityIds: Set<String> = emptySet(),
  val sortFavoritesFirst: Boolean = true,
  val showFavoritesOnly: Boolean = false,
  val showSeconds: Boolean = false,
  val compactMode: Boolean = false,
  val referenceCity: City? = null,
  val defaultBusinessHours: BusinessHoursSchedule = BusinessHoursSchedule.DEFAULT,
  val cityBusinessHoursOverrides: Map<String, BusinessHoursSchedule> = emptyMap(),
  val cityNicknames: Map<String, String> = emptyMap(),
  val recentCities: List<City> = emptyList(),
  val popularCities: List<City> = emptyList(),
  val timeFormat: TimeFormatPreference = TimeFormatPreference.DEVICE_DEFAULT,
  val clockStyle: ClockStylePreference = ClockStylePreference.DIGITAL,
  val theme: ThemePreference = ThemePreference.SYSTEM,
  val currentInstant: Instant = Instant.now(),
  val isEditMode: Boolean = false,
  val cityPendingDelete: City? = null,
)

class WorldClockViewModel(
  private val cityRepository: CityRepository,
  private val preferencesRepository: PreferencesRepository,
  initialInstant: Instant = Instant.now(),
  private val onWidgetDataChanged: () -> Unit = {},
) : ViewModel() {

  private val currentInstantFlow = MutableStateFlow(initialInstant)
  private val isEditModeFlow = MutableStateFlow(false)
  private val showFavoritesOnlyFlow = MutableStateFlow(false)
  private val cityPendingDeleteFlow = MutableStateFlow<City?>(null)
  private val popularCities = cityRepository.getPopularCities()

  private var lastRemovedSnapshot: RemovedCitySnapshot? = null

  val uiState: StateFlow<WorldClockUiState> = combine(
    preferencesRepository.userPreferencesFlow,
    currentInstantFlow,
    isEditModeFlow,
    showFavoritesOnlyFlow,
    cityPendingDeleteFlow,
  ) { prefs, instant, isEditMode, showFavoritesOnly, pendingDelete ->
    val resolvedCities = cityRepository.resolveSavedCities(prefs.savedCityIds, prefs.customCities)
    val resolvedRecents = cityRepository.resolveRecentCities(prefs.recentCityIds, prefs.customCities)
    val cityIdSet = resolvedCities.map { it.id }.toSet()
    val validFavoriteIds = prefs.favoriteCityIds.filter { cityIdSet.contains(it) }.toSet()
    val orderedCities = if (prefs.sortFavoritesFirst) {
      val (favorites, others) = resolvedCities.partition { validFavoriteIds.contains(it.id) }
      favorites + others
    } else {
      resolvedCities
    }
    val effectiveShowFavoritesOnly = if (resolvedCities.isEmpty()) false else showFavoritesOnly
    val visibleCities = if (effectiveShowFavoritesOnly) {
      orderedCities.filter { validFavoriteIds.contains(it.id) }
    } else {
      orderedCities
    }
    val effectiveEditMode = if (visibleCities.isEmpty()) false else isEditMode
    val resolvedReferenceCity = prefs.referenceCityId?.let { refId ->
      resolvedCities.firstOrNull { it.id == refId }
    }
    val validOverrides = prefs.cityBusinessHoursOverrides.filterKeys { cityIdSet.contains(it) }
    val validNicknames = prefs.cityNicknames.filterKeys { cityIdSet.contains(it) }

    WorldClockUiState(
      isLoaded = true,
      savedCities = resolvedCities,
      displayedCities = visibleCities,
      savedCityIds = cityIdSet,
      favoriteCityIds = validFavoriteIds,
      sortFavoritesFirst = prefs.sortFavoritesFirst,
      showFavoritesOnly = effectiveShowFavoritesOnly,
      showSeconds = prefs.showSeconds,
      compactMode = prefs.compactMode,
      referenceCity = resolvedReferenceCity,
      defaultBusinessHours = prefs.defaultBusinessHours,
      cityBusinessHoursOverrides = validOverrides,
      cityNicknames = validNicknames,
      recentCities = resolvedRecents,
      popularCities = popularCities,
      timeFormat = prefs.timeFormat,
      clockStyle = prefs.clockStyle,
      theme = prefs.theme,
      currentInstant = instant,
      isEditMode = effectiveEditMode,
      cityPendingDelete = pendingDelete,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000L),
    initialValue = WorldClockUiState(
      popularCities = popularCities,
      currentInstant = initialInstant,
    ),
  )

  fun refreshTime(instant: Instant = Instant.now()) {
    currentInstantFlow.value = instant
  }

  fun addCity(city: City, onComplete: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      val added = preferencesRepository.addCity(city, cityRepository)
      currentInstantFlow.value = Instant.now()
      if (added) onWidgetDataChanged()
      onComplete(added)
    }
  }

  fun addCustomCity(
    name: String,
    country: String,
    timeZoneId: String,
    onComplete: () -> Unit = {},
  ) {
    if (name.isBlank() || timeZoneId.isBlank()) return
    viewModelScope.launch {
      preferencesRepository.addCustomCity(
        name = name,
        country = country,
        timeZoneId = timeZoneId,
      )
      currentInstantFlow.value = Instant.now()
      onWidgetDataChanged()
      onComplete()
    }
  }

  fun clearRecentCities() {
    viewModelScope.launch {
      preferencesRepository.clearRecentCities()
    }
  }

  fun toggleFavoriteCity(cityId: String) {
    viewModelScope.launch {
      preferencesRepository.toggleFavoriteCity(cityId)
      onWidgetDataChanged()
    }
  }

  fun setSortFavoritesFirst(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setSortFavoritesFirst(enabled)
      onWidgetDataChanged()
    }
  }

  fun setShowFavoritesOnly(enabled: Boolean) {
    showFavoritesOnlyFlow.value = enabled
  }

  fun setShowSeconds(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setShowSeconds(enabled)
      currentInstantFlow.value = Instant.now()
    }
  }

  fun setCompactMode(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setCompactMode(enabled)
    }
  }

  fun toggleCompactMode() {
    setCompactMode(!uiState.value.compactMode)
  }

  fun setCityNickname(cityId: String, nickname: String?) {
    viewModelScope.launch {
      preferencesRepository.setCityNickname(cityId, nickname)
    }
  }

  fun setReferenceCityId(cityId: String?) {
    viewModelScope.launch {
      preferencesRepository.setReferenceCityId(cityId)
    }
  }

  fun setDefaultBusinessHours(schedule: BusinessHoursSchedule) {
    viewModelScope.launch {
      preferencesRepository.setDefaultBusinessHours(schedule)
    }
  }

  fun setCityBusinessHours(cityId: String, schedule: BusinessHoursSchedule?) {
    viewModelScope.launch {
      preferencesRepository.setCityBusinessHours(cityId, schedule)
    }
  }

  fun requestRemoveCity(city: City) {
    cityPendingDeleteFlow.value = city
  }

  fun cancelRemoveCity() {
    cityPendingDeleteFlow.value = null
  }

  fun confirmRemoveCity() {
    val target = cityPendingDeleteFlow.value ?: return
    cityPendingDeleteFlow.value = null
    removeCityWithUndo(target)
  }

  fun removeCityWithUndo(city: City) {
    val state = uiState.value
    val originalIndex = state.savedCities.indexOfFirst { it.id == city.id }.coerceAtLeast(0)
    lastRemovedSnapshot = RemovedCitySnapshot(
      city = city,
      originalIndex = originalIndex,
      isCustomCity = city.id.startsWith("custom_"),
      wasFavorite = state.favoriteCityIds.contains(city.id),
      wasReferenceCity = state.referenceCity?.id == city.id,
      nickname = state.cityNicknames[city.id],
      businessHoursOverride = state.cityBusinessHoursOverrides[city.id],
    )
    viewModelScope.launch {
      preferencesRepository.removeCity(city.id)
      val remaining = uiState.value.savedCities.count { it.id != city.id }
      if (remaining == 0) {
        isEditModeFlow.value = false
        showFavoritesOnlyFlow.value = false
      }
      onWidgetDataChanged()
    }
  }

  fun undoLastRemovedCity() {
    val snapshot = lastRemovedSnapshot ?: return
    lastRemovedSnapshot = null
    viewModelScope.launch {
      preferencesRepository.restoreRemovedCity(snapshot)
      currentInstantFlow.value = Instant.now()
      onWidgetDataChanged()
    }
  }

  fun moveCityUp(index: Int) {
    moveCity(index, index - 1)
  }

  fun moveCityDown(index: Int) {
    moveCity(index, index + 1)
  }

  fun moveCity(fromIndex: Int, toIndex: Int): Boolean {
    val state = uiState.value
    val displayed = state.displayedCities
    if (fromIndex == toIndex || fromIndex !in displayed.indices || toIndex !in displayed.indices) {
      return false
    }
    val sourceCity = displayed[fromIndex]
    val targetCity = displayed[toIndex]
    if (state.sortFavoritesFirst &&
      state.favoriteCityIds.contains(sourceCity.id) != state.favoriteCityIds.contains(targetCity.id)
    ) {
      return false
    }
    val savedIds = state.savedCities.map { it.id }.toMutableList()
    val fromSavedIdx = savedIds.indexOf(sourceCity.id)
    val toSavedIdx = savedIds.indexOf(targetCity.id)
    if (fromSavedIdx < 0 || toSavedIdx < 0) return false
    val movedId = savedIds.removeAt(fromSavedIdx)
    savedIds.add(toSavedIdx, movedId)
    viewModelScope.launch {
      preferencesRepository.reorderCities(savedIds)
      onWidgetDataChanged()
    }
    return true
  }

  fun toggleEditMode() {
    if (uiState.value.displayedCities.isEmpty()) {
      isEditModeFlow.value = false
    } else {
      isEditModeFlow.value = !isEditModeFlow.value
    }
  }

  fun exitEditMode() {
    isEditModeFlow.value = false
  }

  fun setTimeFormat(format: TimeFormatPreference) {
    viewModelScope.launch {
      preferencesRepository.setTimeFormat(format)
      onWidgetDataChanged()
    }
  }

  fun setClockStyle(style: ClockStylePreference) {
    viewModelScope.launch {
      preferencesRepository.setClockStyle(style)
      onWidgetDataChanged()
    }
  }

  fun toggleClockStyle() {
    val next = if (uiState.value.clockStyle == ClockStylePreference.DIGITAL) {
      ClockStylePreference.ANALOG
    } else {
      ClockStylePreference.DIGITAL
    }
    setClockStyle(next)
  }

  fun setTheme(theme: ThemePreference) {
    viewModelScope.launch {
      preferencesRepository.setTheme(theme)
      onWidgetDataChanged()
    }
  }

  fun getAllCities(): List<City> = cityRepository.getAllCities()

  fun searchCities(
    query: String,
    region: WorldRegion? = null,
    instant: Instant = uiState.value.currentInstant,
  ): List<City> = cityRepository.searchCities(query, region, instant)
}

class WorldClockViewModelFactory(
  private val cityRepository: CityRepository,
  private val preferencesRepository: PreferencesRepository,
  private val onWidgetDataChanged: () -> Unit = {},
) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(WorldClockViewModel::class.java)) {
      return WorldClockViewModel(
        cityRepository = cityRepository,
        preferencesRepository = preferencesRepository,
        onWidgetDataChanged = onWidgetDataChanged,
      ) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
  }
}
