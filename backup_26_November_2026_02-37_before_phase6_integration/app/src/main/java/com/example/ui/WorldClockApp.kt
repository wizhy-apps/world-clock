package com.example.ui

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.ThemePreference
import com.example.ui.theme.WorldClockTheme
import com.example.util.TimeZoneUtils
import kotlinx.coroutines.delay

object WorldClockRoutes {
  const val HOME = "home"
  const val ADD_CITY = "add_city"
  const val MEETING_PLANNER = "meeting_planner"
  const val CONVERTER = "converter"
  const val SETTINGS = "settings"
}

@Composable
fun WorldClockApp(
  viewModel: WorldClockViewModel,
  onDarkThemeResolved: (Boolean) -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val isDarkTheme = when (uiState.theme) {
    ThemePreference.SYSTEM -> isSystemInDarkTheme()
    ThemePreference.LIGHT -> false
    ThemePreference.DARK -> true
  }

  LaunchedEffect(isDarkTheme) {
    onDarkThemeResolved(isDarkTheme)
  }

  // Lifecycle-aware, battery-efficient clock tick aligned strictly to minute (or second when
  // seconds display is enabled) boundaries. Automatically pauses in the background.
  LaunchedEffect(lifecycleOwner, uiState.showSeconds) {
    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
      while (true) {
        viewModel.refreshTime()
        delay(TimeZoneUtils.millisUntilNextTick(uiState.showSeconds))
      }
    }
  }

  val deviceIs24Hour = DateFormat.is24HourFormat(context)
  val use24Hour = TimeZoneUtils.resolveIs24Hour(uiState.timeFormat, deviceIs24Hour)

  WorldClockTheme(darkTheme = isDarkTheme) {
    val navController = rememberNavController()

    NavHost(
      navController = navController,
      startDestination = WorldClockRoutes.HOME,
      enterTransition = {
        fadeIn(animationSpec = tween(220)) + slideIntoContainer(
          towards = AnimatedContentTransitionScope.SlideDirection.Start,
          animationSpec = tween(240),
          initialOffset = { it / 8 },
        )
      },
      exitTransition = {
        fadeOut(animationSpec = tween(180))
      },
      popEnterTransition = {
        fadeIn(animationSpec = tween(200))
      },
      popExitTransition = {
        fadeOut(animationSpec = tween(200)) + slideOutOfContainer(
          towards = AnimatedContentTransitionScope.SlideDirection.End,
          animationSpec = tween(220),
          targetOffset = { it / 8 },
        )
      },
    ) {
      composable(WorldClockRoutes.HOME) {
        HomeScreen(
          uiState = uiState,
          use24Hour = use24Hour,
          onNavigateToAddCity = {
            viewModel.exitEditMode()
            navController.navigate(WorldClockRoutes.ADD_CITY) {
              launchSingleTop = true
            }
          },
          onNavigateToSettings = {
            viewModel.exitEditMode()
            navController.navigate(WorldClockRoutes.SETTINGS) {
              launchSingleTop = true
            }
          },
          onNavigateToMeetingPlanner = {
            viewModel.exitEditMode()
            navController.navigate(WorldClockRoutes.MEETING_PLANNER) {
              launchSingleTop = true
            }
          },
          onNavigateToConverter = {
            viewModel.exitEditMode()
            navController.navigate(WorldClockRoutes.CONVERTER) {
              launchSingleTop = true
            }
          },
          onToggleClockStyle = viewModel::toggleClockStyle,
          onToggleEditMode = viewModel::toggleEditMode,
          onToggleFavoriteCity = viewModel::toggleFavoriteCity,
          onSetShowFavoritesOnly = viewModel::setShowFavoritesOnly,
          onSetCityBusinessHours = viewModel::setCityBusinessHours,
          onMoveCityUp = viewModel::moveCityUp,
          onMoveCityDown = viewModel::moveCityDown,
          onRequestRemoveCity = viewModel::requestRemoveCity,
          onCancelRemoveCity = viewModel::cancelRemoveCity,
          onConfirmRemoveCity = viewModel::confirmRemoveCity,
        )
      }

      composable(WorldClockRoutes.ADD_CITY) {
        AddCityScreen(
          savedCityIds = uiState.savedCityIds,
          recentCities = uiState.recentCities,
          popularCities = uiState.popularCities,
          currentInstant = uiState.currentInstant,
          use24Hour = use24Hour,
          searchCities = viewModel::searchCities,
          onSelectCity = { city ->
            viewModel.addCity(city) {
              navController.popBackStack()
            }
          },
          onAddCustomCity = { name, country, timeZoneId ->
            viewModel.addCustomCity(name, country, timeZoneId) {
              navController.popBackStack()
            }
          },
          onClearRecentCities = viewModel::clearRecentCities,
          onNavigateBack = {
            navController.popBackStack()
          },
        )
      }

      composable(WorldClockRoutes.MEETING_PLANNER) {
        MeetingPlannerScreen(
          uiState = uiState,
          use24Hour = use24Hour,
          searchCities = { query -> viewModel.searchCities(query) },
          onNavigateBack = {
            navController.popBackStack()
          },
        )
      }

      composable(WorldClockRoutes.CONVERTER) {
        ConverterScreen(
          uiState = uiState,
          use24Hour = use24Hour,
          searchCities = { query -> viewModel.searchCities(query) },
          onNavigateBack = {
            navController.popBackStack()
          },
        )
      }

      composable(WorldClockRoutes.SETTINGS) {
        SettingsScreen(
          selectedTheme = uiState.theme,
          selectedClockStyle = uiState.clockStyle,
          selectedTimeFormat = uiState.timeFormat,
          use24Hour = use24Hour,
          showSeconds = uiState.showSeconds,
          sortFavoritesFirst = uiState.sortFavoritesFirst,
          savedCities = uiState.savedCities,
          referenceCity = uiState.referenceCity,
          defaultBusinessHours = uiState.defaultBusinessHours,
          onSelectTheme = viewModel::setTheme,
          onSelectClockStyle = viewModel::setClockStyle,
          onSelectTimeFormat = viewModel::setTimeFormat,
          onToggleShowSeconds = viewModel::setShowSeconds,
          onToggleSortFavoritesFirst = viewModel::setSortFavoritesFirst,
          onSelectReferenceCity = viewModel::setReferenceCityId,
          onUpdateDefaultBusinessHours = viewModel::setDefaultBusinessHours,
          onNavigateBack = {
            navController.popBackStack()
          },
        )
      }
    }
  }
}
