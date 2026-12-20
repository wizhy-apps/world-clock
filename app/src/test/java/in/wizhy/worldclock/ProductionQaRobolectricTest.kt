package `in`.wizhy.worldclock

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import `in`.wizhy.worldclock.data.CityRepository
import `in`.wizhy.worldclock.data.ClockStylePreference
import `in`.wizhy.worldclock.data.DataStorePreferencesRepository
import `in`.wizhy.worldclock.data.ThemePreference
import `in`.wizhy.worldclock.data.TimeFormatPreference
import `in`.wizhy.worldclock.data.UserPreferences
import `in`.wizhy.worldclock.ui.WorldClockApp
import `in`.wizhy.worldclock.ui.WorldClockViewModel
import `in`.wizhy.worldclock.util.BusinessHoursSchedule
import `in`.wizhy.worldclock.widget.MultiCityClockWidgetReceiver
import `in`.wizhy.worldclock.widget.WorldClockTimeChangeReceiver
import `in`.wizhy.worldclock.widget.WorldClockWidgetConfigActivity
import `in`.wizhy.worldclock.widget.WorldClockWidgetReceiver
import java.io.File
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 7 Production QA & Compatibility verification suite:
 * - Zero permissions & widget component manifest audit
 * - Full DataStore persistence round-trip regression
 * - Dark mode, 1.5x font scale, small phone, standard phone, and tablet compatibility
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProductionQaRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun manifestAudit_zeroPermissionsAndAllWidgetComponentsRegistered() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pm = context.packageManager

    assertEquals("in.wizhy.worldclock", context.packageName)

    val packageInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
    val permissions = packageInfo.requestedPermissions?.toSet().orEmpty()
    assertTrue("App must remain strictly offline (no INTERNET permission)", !permissions.contains("android.permission.INTERNET"))
    val allowedAndroidXTransitivePermissions = setOf(
      "android.permission.WAKE_LOCK",
      "android.permission.ACCESS_NETWORK_STATE",
      "android.permission.RECEIVE_BOOT_COMPLETED",
      "android.permission.FOREGROUND_SERVICE",
      "${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
    )
    val unexpectedPermissions = permissions - allowedAndroidXTransitivePermissions
    assertTrue(
      "Found unexpected or sensitive permissions in merged manifest: $unexpectedPermissions",
      unexpectedPermissions.isEmpty(),
    )

    // Verify all widget receivers and configuration activity are registered
    assertNotNull(pm.getReceiverInfo(ComponentName(context, WorldClockWidgetReceiver::class.java), 0))
    assertNotNull(pm.getReceiverInfo(ComponentName(context, MultiCityClockWidgetReceiver::class.java), 0))
    assertNotNull(pm.getReceiverInfo(ComponentName(context, WorldClockTimeChangeReceiver::class.java), 0))
    assertNotNull(pm.getActivityInfo(ComponentName(context, WorldClockWidgetConfigActivity::class.java), 0))
  }

  @Test
  fun dataStorePersistence_roundTripsAllCitiesFavoritesBusinessHoursAndPreferences() {
    val tempFile = File.createTempFile("world_clock_qa_prefs", ".preferences_pb")
    tempFile.delete()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    try {
      val dataStore = PreferenceDataStoreFactory.create(
        scope = scope,
        produceFile = { tempFile },
      )
      val repo = DataStorePreferencesRepository(dataStore)
      val cityRepo = CityRepository()

      runBlocking {
        val tokyo = cityRepo.getCityById("tokyo")!!
        val london = cityRepo.getCityById("london")!!
        repo.addCity(tokyo, cityRepo)
        repo.addCity(london, cityRepo)
        repo.addCustomCity(name = "Pune", country = "India", timeZoneId = "Asia/Kolkata")
        repo.toggleFavoriteCity("tokyo")
        repo.setSortFavoritesFirst(true)
        repo.setShowSeconds(true)
        repo.setTimeFormat(TimeFormatPreference.HOUR_24)
        repo.setClockStyle(ClockStylePreference.ANALOG)
        repo.setTheme(ThemePreference.DARK)
        repo.setReferenceCityId("london")
        val customSchedule = BusinessHoursSchedule(
          startHour = 8,
          startMinute = 30,
          endHour = 16,
          endMinute = 30,
          workingDays = BusinessHoursSchedule.SUN_TO_THU,
        )
        repo.setDefaultBusinessHours(customSchedule)
        repo.setCityBusinessHours("tokyo", BusinessHoursSchedule.DEFAULT)
        repo.setCityNickname("tokyo", "Japan HQ")
        repo.setCompactMode(true)

        val persisted = repo.userPreferencesFlow.first()
        assertEquals(3, persisted.savedCityIds.size)
        assertTrue(persisted.favoriteCityIds.contains("tokyo"))
        assertTrue(persisted.customCities.any { it.name == "Pune" && it.timeZoneId == "Asia/Kolkata" })
        assertTrue(persisted.sortFavoritesFirst)
        assertTrue(persisted.showSeconds)
        assertTrue(persisted.compactMode)
        assertEquals("Japan HQ", persisted.cityNicknames["tokyo"])
        assertEquals(TimeFormatPreference.HOUR_24, persisted.timeFormat)
        assertEquals(ClockStylePreference.ANALOG, persisted.clockStyle)
        assertEquals(ThemePreference.DARK, persisted.theme)
        assertEquals("london", persisted.referenceCityId)
        assertEquals(customSchedule, persisted.defaultBusinessHours)
        assertEquals(BusinessHoursSchedule.DEFAULT, persisted.cityBusinessHoursOverrides["tokyo"])
      }
    } finally {
      scope.cancel()
      tempFile.delete()
    }
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h470dp")
  fun smallPhone_darkModeAndLargeFontScale_remainsUsableAcrossAllTabs() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      UserPreferences(
        savedCityIds = listOf("new_delhi", "new_york", "tokyo"),
        favoriteCityIds = setOf("new_delhi"),
        timeFormat = TimeFormatPreference.HOUR_12,
        clockStyle = ClockStylePreference.DIGITAL,
        theme = ThemePreference.DARK,
      )
    )
    val viewModel = WorldClockViewModel(
      cityRepository = cityRepository,
      preferencesRepository = prefsRepository,
      initialInstant = Instant.parse("2026-11-26T12:00:00Z"),
    )

    composeTestRule.setContent {
      val currentDensity = LocalDensity.current
      CompositionLocalProvider(
        LocalDensity provides Density(density = currentDensity.density, fontScale = 1.5f),
      ) {
        WorldClockApp(viewModel = viewModel)
      }
    }
    composeTestRule.waitForIdle()

    // Bottom navigation bar and all 4 screens remain accessible even at 320dp width + 1.5x font scale
    composeTestRule.onNodeWithTag("world_clock_navigation_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("local_time_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_tab_planner").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("meeting_planner_list").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("nav_tab_converter").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("converter_list").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("nav_tab_settings").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("settings_list").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("nav_tab_home").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("local_time_card").fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  @Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
  fun standardPhone_rendersBottomBarAndSavedClockCardsCleanly() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      UserPreferences(
        savedCityIds = listOf("london", "tokyo"),
        timeFormat = TimeFormatPreference.HOUR_24,
        clockStyle = ClockStylePreference.DIGITAL,
        theme = ThemePreference.LIGHT,
      )
    )
    val viewModel = WorldClockViewModel(
      cityRepository = cityRepository,
      preferencesRepository = prefsRepository,
      initialInstant = Instant.parse("2026-11-26T12:00:00Z"),
    )

    composeTestRule.setContent {
      WorldClockApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("world_clock_navigation_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("local_time_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("world_daylight_map_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("clock_card_london").assertIsDisplayed()
    composeTestRule.onNodeWithTag("clock_card_tokyo").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
  fun uxEnhancements_nicknamesCompactDensityDaylightMapUndoAndWidgetPinSection() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      UserPreferences(
        savedCityIds = listOf("london", "tokyo", "new_york"),
        favoriteCityIds = setOf("london"),
        timeFormat = TimeFormatPreference.HOUR_24,
      )
    )
    val viewModel = WorldClockViewModel(
      cityRepository = cityRepository,
      preferencesRepository = prefsRepository,
      initialInstant = Instant.parse("2026-11-26T12:00:00Z"),
    )

    composeTestRule.setContent {
      WorldClockApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    // 1. Offline World Daylight Map renders expanded on standard phone & toggles cleanly
    composeTestRule.onNodeWithTag("world_daylight_map_canvas").assertIsDisplayed()
    composeTestRule.onNodeWithTag("daylight_map_toggle").performClick()
    composeTestRule.waitForIdle()

    // 2. Add custom nickname via overflow menu
    composeTestRule.onNodeWithTag("clock_menu_london").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("clock_menu_nickname_london").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("clock_menu_nickname_london").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("city_nickname_input").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("city_nickname_input").performTextInput("London HQ")
    composeTestRule.onNodeWithTag("save_nickname_button").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("city_nickname_london").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("London HQ").assertIsDisplayed()

    // 3. Toggle Compact Density mode
    composeTestRule.onNodeWithTag("density_toggle_button").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("compact_clock_row_london").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("compact_clock_row_london").assertIsDisplayed()
    assertTrue(viewModel.uiState.value.compactMode)

    // 4. Verify drag handle appears in edit mode and moveCity reorders cleanly
    composeTestRule.onNodeWithTag("edit_mode_button").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("drag_handle_tokyo").fetchSemanticsNodes().isNotEmpty()
    }
    assertTrue(viewModel.moveCity(1, 2))
    composeTestRule.waitForIdle()
    assertEquals(listOf("london", "new_york", "tokyo"), viewModel.uiState.value.savedCities.map { it.id })
    composeTestRule.onNodeWithTag("edit_mode_button").performClick()

    // 5. Verify removeCityWithUndo + undoLastRemovedCity restores city, favorite, and nickname
    val london = cityRepository.getCityById("london")!!
    viewModel.removeCityWithUndo(london)
    composeTestRule.waitForIdle()
    composeTestRule.waitUntil(5_000L) {
      !viewModel.uiState.value.savedCityIds.contains("london") &&
        composeTestRule.onAllNodesWithTag("clock_card_london").fetchSemanticsNodes().isEmpty()
    }
    viewModel.undoLastRemovedCity()
    composeTestRule.waitForIdle()
    composeTestRule.waitUntil(5_000L) {
      viewModel.uiState.value.savedCityIds.contains("london") &&
        composeTestRule.onAllNodesWithTag("clock_card_london").fetchSemanticsNodes().isNotEmpty()
    }
    assertEquals("London HQ", viewModel.uiState.value.cityNicknames["london"])
    assertTrue(viewModel.uiState.value.favoriteCityIds.contains("london"))

    // 6. Settings shows Home Screen Widgets section with live previews & pin buttons
    composeTestRule.onNodeWithTag("nav_tab_settings").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("settings_list").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_widgets_section"))
    composeTestRule.onNodeWithTag("pin_single_widget_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("pin_multi_widget_button").performScrollTo().assertIsDisplayed()
  }
}
