package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.City
import com.example.data.CityRepository
import com.example.data.ClockStylePreference
import com.example.data.PreferencesRepository
import com.example.data.ThemePreference
import com.example.data.TimeFormatPreference
import com.example.data.WorldRegion
import com.example.util.BusinessHoursSchedule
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
  val referenceCity: City? = null,
  val defaultBusinessHours: BusinessHoursSchedule = BusinessHoursSchedule.DEFAULT,
  val cityBusinessHoursOverrides: Map<String, BusinessHoursSchedule> = emptyMap(),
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
) : ViewModel() {

  private val currentInstantFlow = MutableStateFlow(initialInstant)
  private val isEditModeFlow = MutableStateFlow(false)
  private val showFavoritesOnlyFlow = MutableStateFlow(false)
  private val cityPendingDeleteFlow = MutableStateFlow<City?>(null)
  private val popularCities = cityRepository.getPopularCities()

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

    WorldClockUiState(
      isLoaded = true,
      savedCities = resolvedCities,
      displayedCities = visibleCities,
      savedCityIds = cityIdSet,
      favoriteCityIds = validFavoriteIds,
      sortFavoritesFirst = prefs.sortFavoritesFirst,
      showFavoritesOnly = effectiveShowFavoritesOnly,
      showSeconds = prefs.showSeconds,
      referenceCity = resolvedReferenceCity,
      defaultBusinessHours = prefs.defaultBusinessHours,
      cityBusinessHoursOverrides = validOverrides,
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
    }
  }

  fun setSortFavoritesFirst(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setSortFavoritesFirst(enabled)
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
    viewModelScope.launch {
      preferencesRepository.removeCity(target.id)
      val remaining = uiState.value.savedCities.count { it.id != target.id }
      if (remaining == 0) {
        isEditModeFlow.value = false
        showFavoritesOnlyFlow.value = false
      }
    }
  }

  fun moveCityUp(index: Int) {
    val state = uiState.value
    val displayed = state.displayedCities
    if (index <= 0 || index >= displayed.size) return
    val currentCity = displayed[index]
    val prevCity = displayed[index - 1]
    if (state.sortFavoritesFirst &&
      state.favoriteCityIds.contains(currentCity.id) != state.favoriteCityIds.contains(prevCity.id)
    ) {
      return
    }
    swapSavedCities(currentCity.id, prevCity.id)
  }

  fun moveCityDown(index: Int) {
    val state = uiState.value
    val displayed = state.displayedCities
    if (index < 0 || index >= displayed.lastIndex) return
    val currentCity = displayed[index]
    val nextCity = displayed[index + 1]
    if (state.sortFavoritesFirst &&
      state.favoriteCityIds.contains(currentCity.id) != state.favoriteCityIds.contains(nextCity.id)
    ) {
      return
    }
    swapSavedCities(currentCity.id, nextCity.id)
  }

  private fun swapSavedCities(firstId: String, secondId: String) {
    val savedIds = uiState.value.savedCities.map { it.id }.toMutableList()
    val firstIdx = savedIds.indexOf(firstId)
    val secondIdx = savedIds.indexOf(secondId)
    if (firstIdx < 0 || secondIdx < 0) return
    savedIds[firstIdx] = secondId
    savedIds[secondIdx] = firstId
    viewModelScope.launch {
      preferencesRepository.reorderCities(savedIds)
    }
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
    }
  }

  fun setClockStyle(style: ClockStylePreference) {
    viewModelScope.launch {
      preferencesRepository.setClockStyle(style)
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
) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(WorldClockViewModel::class.java)) {
      return WorldClockViewModel(cityRepository, preferencesRepository) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
  }
}
