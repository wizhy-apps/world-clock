package `in`.wizhy.worldclock.ui

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.ThemePreference
import `in`.wizhy.worldclock.ui.theme.WorldClockTheme
import `in`.wizhy.worldclock.util.TimeZoneUtils
import kotlinx.coroutines.delay

object WorldClockRoutes {
  const val HOME = "home"
  const val ADD_CITY = "add_city"
  const val MEETING_PLANNER = "meeting_planner"
  const val CONVERTER = "converter"
  const val SETTINGS = "settings"
}

private enum class WorldClockTopDestination(
  val route: String,
  @StringRes val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  CLOCKS(
    route = WorldClockRoutes.HOME,
    labelRes = R.string.nav_clocks,
    selectedIcon = Icons.Rounded.Public,
    unselectedIcon = Icons.Outlined.Public,
    testTag = "nav_tab_home",
  ),
  PLANNER(
    route = WorldClockRoutes.MEETING_PLANNER,
    labelRes = R.string.nav_planner,
    selectedIcon = Icons.Rounded.EventAvailable,
    unselectedIcon = Icons.Outlined.EventAvailable,
    testTag = "nav_tab_planner",
  ),
  CONVERTER(
    route = WorldClockRoutes.CONVERTER,
    labelRes = R.string.nav_converter,
    selectedIcon = Icons.Rounded.SwapHoriz,
    unselectedIcon = Icons.Rounded.SwapHoriz,
    testTag = "nav_tab_converter",
  ),
  SETTINGS(
    route = WorldClockRoutes.SETTINGS,
    labelRes = R.string.nav_settings,
    selectedIcon = Icons.Rounded.Settings,
    unselectedIcon = Icons.Outlined.Settings,
    testTag = "nav_tab_settings",
  ),
}

private val topLevelRouteSet = WorldClockTopDestination.entries.map { it.route }.toSet()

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
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: WorldClockRoutes.HOME
    val showTopLevelNav = currentRoute in topLevelRouteSet

    fun navigateToTopLevel(route: String) {
      val activeRoute = navController.currentBackStackEntry?.destination?.route
      if (route == activeRoute) return
      viewModel.exitEditMode()
      if (route == WorldClockRoutes.HOME) {
        val popped = navController.popBackStack(
          route = WorldClockRoutes.HOME,
          inclusive = false,
          saveState = true,
        )
        if (!popped) {
          navController.navigate(WorldClockRoutes.HOME) {
            launchSingleTop = true
          }
        }
      } else {
        navController.navigate(route) {
          popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
          }
          launchSingleTop = true
          restoreState = true
        }
      }
    }

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    ) {
      val useNavigationRail = maxWidth >= 600.dp

      if (useNavigationRail) {
        val railContentInsets = WindowInsets.safeDrawing.only(
          WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.End,
        )
        Row(modifier = Modifier.fillMaxSize()) {
          if (showTopLevelNav) {
            WorldClockNavigationRail(
              currentRoute = currentRoute,
              onSelectDestination = ::navigateToTopLevel,
            )
            VerticalDivider(
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
            )
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
          ) {
            WorldClockNavHost(
              navController = navController,
              uiState = uiState,
              use24Hour = use24Hour,
              viewModel = viewModel,
              topLevelWindowInsets = if (showTopLevelNav) railContentInsets else WindowInsets.safeDrawing,
              onNavigateToTopLevel = ::navigateToTopLevel,
            )
          }
        }
      } else {
        val bottomBarContentInsets = WindowInsets.safeDrawing.only(
          WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        )
        Scaffold(
          modifier = Modifier.fillMaxSize(),
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          bottomBar = {
            if (showTopLevelNav) {
              WorldClockNavigationBar(
                currentRoute = currentRoute,
                onSelectDestination = ::navigateToTopLevel,
              )
            }
          },
        ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
          ) {
            WorldClockNavHost(
              navController = navController,
              uiState = uiState,
              use24Hour = use24Hour,
              viewModel = viewModel,
              topLevelWindowInsets = if (showTopLevelNav) bottomBarContentInsets else WindowInsets.safeDrawing,
              onNavigateToTopLevel = ::navigateToTopLevel,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WorldClockNavHost(
  navController: NavHostController,
  uiState: WorldClockUiState,
  use24Hour: Boolean,
  viewModel: WorldClockViewModel,
  topLevelWindowInsets: WindowInsets,
  onNavigateToTopLevel: (String) -> Unit,
) {
  NavHost(
    navController = navController,
    startDestination = WorldClockRoutes.HOME,
    enterTransition = {
      val target = targetState.destination.route
      if (target in topLevelRouteSet) {
        fadeIn(animationSpec = tween(180))
      } else {
        fadeIn(animationSpec = tween(220)) + slideIntoContainer(
          towards = AnimatedContentTransitionScope.SlideDirection.Start,
          animationSpec = tween(240),
          initialOffset = { it / 8 },
        )
      }
    },
    exitTransition = {
      fadeOut(animationSpec = tween(150))
    },
    popEnterTransition = {
      fadeIn(animationSpec = tween(180))
    },
    popExitTransition = {
      val initial = initialState.destination.route
      if (initial in topLevelRouteSet) {
        fadeOut(animationSpec = tween(150))
      } else {
        fadeOut(animationSpec = tween(200)) + slideOutOfContainer(
          towards = AnimatedContentTransitionScope.SlideDirection.End,
          animationSpec = tween(220),
          targetOffset = { it / 8 },
        )
      }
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
        onNavigateToSettings = { onNavigateToTopLevel(WorldClockRoutes.SETTINGS) },
        onNavigateToMeetingPlanner = { onNavigateToTopLevel(WorldClockRoutes.MEETING_PLANNER) },
        onNavigateToConverter = { onNavigateToTopLevel(WorldClockRoutes.CONVERTER) },
        onToggleClockStyle = viewModel::toggleClockStyle,
        onToggleEditMode = viewModel::toggleEditMode,
        onToggleCompactMode = viewModel::toggleCompactMode,
        onToggleFavoriteCity = viewModel::toggleFavoriteCity,
        onSetShowFavoritesOnly = viewModel::setShowFavoritesOnly,
        onSetCityNickname = viewModel::setCityNickname,
        onSetCityBusinessHours = viewModel::setCityBusinessHours,
        onMoveCityUp = viewModel::moveCityUp,
        onMoveCityDown = viewModel::moveCityDown,
        onMoveCity = viewModel::moveCity,
        onRequestRemoveCity = viewModel::requestRemoveCity,
        onCancelRemoveCity = viewModel::cancelRemoveCity,
        onConfirmRemoveCity = viewModel::confirmRemoveCity,
        onSwipeRemoveCity = viewModel::removeCityWithUndo,
        onUndoRemoveCity = viewModel::undoLastRemovedCity,
        scaffoldWindowInsets = topLevelWindowInsets,
        showNavigationShortcuts = false,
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
        onNavigateBack = { onNavigateToTopLevel(WorldClockRoutes.HOME) },
        showBackNavigation = false,
        scaffoldWindowInsets = topLevelWindowInsets,
      )
    }

    composable(WorldClockRoutes.CONVERTER) {
      ConverterScreen(
        uiState = uiState,
        use24Hour = use24Hour,
        searchCities = { query -> viewModel.searchCities(query) },
        onNavigateBack = { onNavigateToTopLevel(WorldClockRoutes.HOME) },
        showBackNavigation = false,
        scaffoldWindowInsets = topLevelWindowInsets,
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
        compactMode = uiState.compactMode,
        savedCities = uiState.savedCities,
        referenceCity = uiState.referenceCity,
        defaultBusinessHours = uiState.defaultBusinessHours,
        currentInstant = uiState.currentInstant,
        onSelectTheme = viewModel::setTheme,
        onSelectClockStyle = viewModel::setClockStyle,
        onSelectTimeFormat = viewModel::setTimeFormat,
        onToggleShowSeconds = viewModel::setShowSeconds,
        onToggleSortFavoritesFirst = viewModel::setSortFavoritesFirst,
        onToggleCompactMode = viewModel::setCompactMode,
        onSelectReferenceCity = viewModel::setReferenceCityId,
        onUpdateDefaultBusinessHours = viewModel::setDefaultBusinessHours,
        onNavigateBack = { onNavigateToTopLevel(WorldClockRoutes.HOME) },
        showBackNavigation = false,
        scaffoldWindowInsets = topLevelWindowInsets,
      )
    }
  }
}

@Composable
private fun WorldClockNavigationBar(
  currentRoute: String,
  onSelectDestination: (String) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  Column {
    HorizontalDivider(
      color = colorScheme.outlineVariant.copy(alpha = 0.65f),
    )
    NavigationBar(
      containerColor = colorScheme.surface,
      tonalElevation = 0.dp,
      windowInsets = NavigationBarDefaults.windowInsets,
      modifier = Modifier.testTag("world_clock_navigation_bar"),
    ) {
      WorldClockTopDestination.entries.forEach { dest ->
        val selected = currentRoute == dest.route
        val label = stringResource(dest.labelRes)
        NavigationBarItem(
          selected = selected,
          onClick = { onSelectDestination(dest.route) },
          icon = {
            Icon(
              imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
              contentDescription = label,
            )
          },
          label = {
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          colors = NavigationBarItemDefaults.colors(
            selectedIconColor = colorScheme.primary,
            selectedTextColor = colorScheme.primary,
            indicatorColor = colorScheme.primaryContainer,
            unselectedIconColor = colorScheme.onSurfaceVariant,
            unselectedTextColor = colorScheme.onSurfaceVariant,
          ),
          modifier = Modifier.testTag(dest.testTag),
        )
      }
    }
  }
}

@Composable
private fun WorldClockNavigationRail(
  currentRoute: String,
  onSelectDestination: (String) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  NavigationRail(
    containerColor = colorScheme.surface,
    windowInsets = NavigationRailDefaults.windowInsets,
    modifier = Modifier.testTag("world_clock_navigation_rail"),
  ) {
    Spacer(modifier = Modifier.height(12.dp))
    WorldClockTopDestination.entries.forEach { dest ->
      val selected = currentRoute == dest.route
      val label = stringResource(dest.labelRes)
      NavigationRailItem(
        selected = selected,
        onClick = { onSelectDestination(dest.route) },
        icon = {
          Icon(
            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = label,
          )
        },
        label = {
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        colors = NavigationRailItemDefaults.colors(
          selectedIconColor = colorScheme.primary,
          selectedTextColor = colorScheme.primary,
          indicatorColor = colorScheme.primaryContainer,
          unselectedIconColor = colorScheme.onSurfaceVariant,
          unselectedTextColor = colorScheme.onSurfaceVariant,
        ),
        modifier = Modifier.testTag(dest.testTag),
      )
    }
  }
}
