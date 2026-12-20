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
  val savedCityIds: Set<String> = emptySet(),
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
  private val cityPendingDeleteFlow = MutableStateFlow<City?>(null)
  private val popularCities = cityRepository.getPopularCities()

  val uiState: StateFlow<WorldClockUiState> = combine(
    preferencesRepository.userPreferencesFlow,
    currentInstantFlow,
    isEditModeFlow,
    cityPendingDeleteFlow,
  ) { prefs, instant, isEditMode, pendingDelete ->
    val resolvedCities = cityRepository.resolveSavedCities(prefs.savedCityIds, prefs.customCities)
    val resolvedRecents = cityRepository.resolveRecentCities(prefs.recentCityIds, prefs.customCities)
    val cityIdSet = resolvedCities.map { it.id }.toSet()
    val effectiveEditMode = if (resolvedCities.isEmpty()) false else isEditMode

    WorldClockUiState(
      isLoaded = true,
      savedCities = resolvedCities,
      savedCityIds = cityIdSet,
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
      }
    }
  }

  fun moveCityUp(index: Int) {
    val current = uiState.value.savedCities
    if (index <= 0 || index >= current.size) return
    val reordered = current.map { it.id }.toMutableList()
    val item = reordered.removeAt(index)
    reordered.add(index - 1, item)
    viewModelScope.launch {
      preferencesRepository.reorderCities(reordered)
    }
  }

  fun moveCityDown(index: Int) {
    val current = uiState.value.savedCities
    if (index < 0 || index >= current.lastIndex) return
    val reordered = current.map { it.id }.toMutableList()
    val item = reordered.removeAt(index)
    reordered.add(index + 1, item)
    viewModelScope.launch {
      preferencesRepository.reorderCities(reordered)
    }
  }

  fun toggleEditMode() {
    if (uiState.value.savedCities.isEmpty()) {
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
