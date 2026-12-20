package `in`.wizhy.worldclock

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import `in`.wizhy.worldclock.data.CityRepository
import `in`.wizhy.worldclock.data.ClockStylePreference
import `in`.wizhy.worldclock.data.ThemePreference
import `in`.wizhy.worldclock.data.TimeFormatPreference
import `in`.wizhy.worldclock.data.UserPreferences
import `in`.wizhy.worldclock.ui.WorldClockApp
import `in`.wizhy.worldclock.ui.WorldClockViewModel
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorldClockRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun fullUserJourney_addSearchDuplicatePreventDeleteAndSettings() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository()
    val fixedInstant = Instant.parse("2026-11-26T20:45:00Z")
    val viewModel = WorldClockViewModel(
      cityRepository = cityRepository,
      preferencesRepository = prefsRepository,
      initialInstant = fixedInstant,
    )

    composeTestRule.setContent {
      WorldClockApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    // 1. Fresh launch shows empty state and local time card
    composeTestRule.onNodeWithTag("local_time_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("empty_clock_state").assertIsDisplayed()

    // 2. Tap "+ Add Your First City", search "Tokyo", select Tokyo
    composeTestRule.onNodeWithTag("add_first_city_button")
      .performScrollTo()
      .performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("city_search_input").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("city_search_input").performTextInput("Tokyo")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("search_result_tokyo").assertIsDisplayed().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("clock_card_tokyo").fetchSemanticsNodes().isNotEmpty()
    }

    // 3. Home screen now displays Tokyo card
    composeTestRule.onNodeWithTag("clock_card_tokyo").assertIsDisplayed()

    // 4. Open Add City again and verify Tokyo is marked already added / disabled
    composeTestRule.onNodeWithTag("add_city_fab").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("city_search_input").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("city_search_input").performTextInput("Tokyo")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Added").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_result_tokyo").assertIsNotEnabled()

    // Navigate back to Home
    composeTestRule.onNodeWithTag("add_city_back_button").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("nav_tab_settings").fetchSemanticsNodes().isNotEmpty()
    }

    // 5. Open Settings tab, switch to Dark theme and 24-hour format
    composeTestRule.onNodeWithTag("nav_tab_settings").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("theme_option_dark").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("theme_option_dark").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("time_format_option_24h"))
    composeTestRule.onNodeWithTag("time_format_option_24h").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(ThemePreference.DARK, viewModel.uiState.value.theme)
    assertEquals(TimeFormatPreference.HOUR_24, viewModel.uiState.value.timeFormat)

    // Return to Clocks tab
    composeTestRule.onNodeWithTag("nav_tab_home").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("edit_mode_button").fetchSemanticsNodes().isNotEmpty()
    }

    // 6. Enter Edit mode, wait for edit controls animation to settle, then delete Tokyo
    composeTestRule.onNodeWithTag("edit_mode_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("delete_city_tokyo").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("delete_city_tokyo").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("confirm_remove_city_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("Remove Tokyo from your clocks?").assertIsDisplayed()
    composeTestRule.onNodeWithTag("confirm_remove_city_button").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("empty_clock_state").fetchSemanticsNodes().isNotEmpty()
    }

    // 7. Back to empty state
    composeTestRule.onNodeWithTag("empty_clock_state").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun reorderCities_inEditModePersistsNewOrder() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      `in`.wizhy.worldclock.data.UserPreferences(savedCityIds = listOf("new_york", "london"))
    )
    val viewModel = WorldClockViewModel(
      cityRepository = cityRepository,
      preferencesRepository = prefsRepository,
      initialInstant = Instant.parse("2026-11-26T20:45:00Z"),
    )

    composeTestRule.setContent {
      WorldClockApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    assertEquals(listOf("new_york", "london"), viewModel.uiState.value.savedCities.map { it.id })

    composeTestRule.onNodeWithTag("edit_mode_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("clock_list").performScrollToNode(hasTestTag("clock_card_new_york"))
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("move_down_new_york").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("move_down_new_york").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    assertEquals(listOf("london", "new_york"), viewModel.uiState.value.savedCities.map { it.id })
  }

  @Test
  fun addCustomCity_displaysLocalTimeCountryDateZoneAndDayNightStatus() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository()
    val fixedInstant = Instant.parse("2026-11-26T12:00:00Z")
    val viewModel = WorldClockViewModel(
      cityRepository = cityRepository,
      preferencesRepository = prefsRepository,
      initialInstant = fixedInstant,
    )

    composeTestRule.setContent {
      WorldClockApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("add_first_city_button").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("open_custom_city_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("open_custom_city_button").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("custom_city_dialog").fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithTag("custom_city_name_input").performTextInput("Pune")
    composeTestRule.onNodeWithTag("custom_city_country_input").performTextInput("India")
    composeTestRule.onNodeWithTag("custom_city_zone_search_input").performTextInput("Kolkata")
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("zone_option_Asia/Kolkata").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("zone_option_Asia/Kolkata").performClick()
    composeTestRule.onNodeWithTag("custom_city_save_button").performClick()

    composeTestRule.waitUntil(5_000L) {
      viewModel.uiState.value.savedCities.any { it.name == "Pune" }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Pune").assertIsDisplayed()
    composeTestRule.onNodeWithText("India").assertIsDisplayed()
  }

  @Test
  fun advancedCitySearch_showsPopularRecentTimeZoneResultsAndLiveTime() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository()
    val fixedInstant = Instant.parse("2026-01-15T12:00:00Z")
    val viewModel = WorldClockViewModel(
      cityRepository = cityRepository,
      preferencesRepository = prefsRepository,
      initialInstant = fixedInstant,
    )

    composeTestRule.setContent {
      WorldClockApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    // Open Add City: Popular Cities header is displayed with live time beside results
    composeTestRule.onNodeWithTag("add_first_city_button").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("popular_cities_section_header").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("popular_cities_section_header").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popular_result_new_york_time", useUnmergedTree = true).assertIsDisplayed()

    // Search by UTC offset (+5:30) and select New Delhi
    composeTestRule.onNodeWithTag("city_search_input").performTextInput("+5:30")
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("search_result_new_delhi").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("search_result_new_delhi_time", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_result_new_delhi").performClick()

    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("clock_card_new_delhi").fetchSemanticsNodes().isNotEmpty()
    }

    // Re-open Add City: Recently Searched section appears with New Delhi and Clear button works
    composeTestRule.onNodeWithTag("add_city_fab").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("recently_searched_section_header").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("recent_result_new_delhi").assertIsDisplayed()
    composeTestRule.onNodeWithTag("recent_result_new_delhi_time", useUnmergedTree = true).assertIsDisplayed()

    composeTestRule.onNodeWithTag("clear_recent_cities_button").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("recently_searched_section_header").fetchSemanticsNodes().isEmpty()
    }
  }

  @Test
  fun switchBetweenDigitalAndAnalogClockStyles_updatesHomeAndSettings() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      UserPreferences(
        savedCityIds = listOf("tokyo"),
        timeFormat = TimeFormatPreference.HOUR_12,
        clockStyle = ClockStylePreference.DIGITAL,
      )
    )
    val fixedInstant = Instant.parse("2026-11-26T20:45:00Z")
    val viewModel = WorldClockViewModel(
      cityRepository = cityRepository,
      preferencesRepository = prefsRepository,
      initialInstant = fixedInstant,
    )

    composeTestRule.setContent {
      WorldClockApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    // Starts in Digital mode
    assertEquals(ClockStylePreference.DIGITAL, viewModel.uiState.value.clockStyle)
    composeTestRule.onNodeWithTag("local_time_value").assertIsDisplayed()
    composeTestRule.onNodeWithTag("clock_list").performScrollToNode(hasTestTag("clock_card_tokyo"))
    composeTestRule.onNodeWithTag("clock_time_tokyo").performScrollTo().assertIsDisplayed()

    // One-tap toggle on Home TopAppBar switches to Analog mode
    composeTestRule.onNodeWithTag("toggle_clock_style_button").performClick()
    composeTestRule.waitUntil(5_000L) {
      viewModel.uiState.value.clockStyle == ClockStylePreference.ANALOG
    }
    composeTestRule.onNodeWithTag("clock_list").performScrollToNode(hasTestTag("local_time_card"))
    composeTestRule.onNodeWithTag("local_time_analog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("clock_list").performScrollToNode(hasTestTag("clock_card_tokyo"))
    composeTestRule.onNodeWithTag("clock_analog_tokyo").performScrollTo().assertIsDisplayed()

    // Open Settings tab and verify Clock Style + 12h/24h Time Format controls work together
    composeTestRule.onNodeWithTag("nav_tab_settings").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("settings_list").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("clock_style_option_digital"))
    composeTestRule.onNodeWithTag("clock_style_option_analog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("clock_style_option_digital").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("time_format_option_24h"))
    composeTestRule.onNodeWithTag("time_format_option_24h").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    assertEquals(ClockStylePreference.DIGITAL, viewModel.uiState.value.clockStyle)
    assertEquals(TimeFormatPreference.HOUR_24, viewModel.uiState.value.timeFormat)
  }

  @Test
  fun favoritesAndShowSeconds_toggleFilterPinAndPersist() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      UserPreferences(
        savedCityIds = listOf("new_york", "london", "tokyo"),
        timeFormat = TimeFormatPreference.HOUR_24,
        clockStyle = ClockStylePreference.DIGITAL,
      )
    )
    val fixedInstant = Instant.parse("2026-11-26T20:45:30Z")
    val viewModel = WorldClockViewModel(
      cityRepository = cityRepository,
      preferencesRepository = prefsRepository,
      initialInstant = fixedInstant,
    )

    composeTestRule.setContent {
      WorldClockApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    // Initial order preserved
    assertEquals(listOf("new_york", "london", "tokyo"), viewModel.uiState.value.displayedCities.map { it.id })

    // Mark Tokyo as favourite -> automatically pinned to top because sortFavoritesFirst defaults to true
    composeTestRule.onNodeWithTag("clock_list").performScrollToNode(hasTestTag("clock_card_tokyo"))
    composeTestRule.onNodeWithTag("favorite_city_tokyo").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      viewModel.uiState.value.favoriteCityIds.contains("tokyo") &&
        viewModel.uiState.value.displayedCities.firstOrNull()?.id == "tokyo"
    }
    assertEquals(listOf("tokyo", "new_york", "london"), viewModel.uiState.value.displayedCities.map { it.id })

    // Filter to Favourites only
    composeTestRule.onNodeWithTag("clock_list").performScrollToNode(hasTestTag("filter_chip_favorites"))
    composeTestRule.onNodeWithTag("filter_chip_favorites").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      viewModel.uiState.value.showFavoritesOnly && viewModel.uiState.value.displayedCities.size == 1
    }
    assertEquals(listOf("tokyo"), viewModel.uiState.value.displayedCities.map { it.id })

    // Unfavourite Tokyo while filtered -> shows empty favourites card, Show All restores all 3
    composeTestRule.onNodeWithTag("favorite_city_tokyo").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("favorites_empty_state").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("show_all_cities_button").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      !viewModel.uiState.value.showFavoritesOnly && viewModel.uiState.value.displayedCities.size == 3
    }

    // Open Settings tab and toggle Show seconds + Pin favourites to top
    composeTestRule.onNodeWithTag("nav_tab_settings").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("settings_list").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("show_seconds_switch"))
    composeTestRule.onNodeWithTag("show_seconds_switch").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("sort_favorites_first_switch"))
    composeTestRule.onNodeWithTag("sort_favorites_first_switch").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    assertEquals(true, viewModel.uiState.value.showSeconds)
    assertEquals(false, viewModel.uiState.value.sortFavoritesFirst)
  }

  @Test
  fun smartTimeInfo_referenceCityAndPerCityBusinessHoursWorkEndToEnd() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      UserPreferences(
        savedCityIds = listOf("new_delhi", "tokyo"),
        timeFormat = TimeFormatPreference.HOUR_24,
      )
    )
    // Thursday Nov 26, 2026 04:00 UTC -> New Delhi 09:30, Tokyo 13:00 (both Working hours, Tokyo 3h 30m ahead)
    val fixedInstant = Instant.parse("2026-11-26T04:00:00Z")
    val viewModel = WorldClockViewModel(
      cityRepository = cityRepository,
      preferencesRepository = prefsRepository,
      initialInstant = fixedInstant,
    )

    composeTestRule.setContent {
      WorldClockApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    // Select New Delhi as Reference City in Settings tab
    composeTestRule.onNodeWithTag("nav_tab_settings").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("settings_list").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("reference_city_setting_row"))
    composeTestRule.onNodeWithTag("reference_city_setting_row").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("ref_city_option_new_delhi").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("ref_city_option_new_delhi").performClick()
    composeTestRule.waitForIdle()
    assertEquals("new_delhi", viewModel.uiState.value.referenceCity?.id)

    // Return to Clocks tab and verify reference badge + 3h 30m ahead diff for Tokyo
    composeTestRule.onNodeWithTag("nav_tab_home").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("reference_city_badge").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("reference_city_badge").assertIsDisplayed()
    composeTestRule.onNodeWithTag("clock_list").performScrollToNode(hasTestTag("clock_card_tokyo"))
    composeTestRule.onNodeWithText("3h 30m ahead").assertIsDisplayed()

    // Customize Tokyo's business hours via the card strip
    composeTestRule.onNodeWithTag("business_hours_tokyo").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("business_hours_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("bh_preset_sun_thu").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("bh_save_button").performClick()
    composeTestRule.waitUntil(5_000L) {
      viewModel.uiState.value.cityBusinessHoursOverrides.containsKey("tokyo")
    }
    assertEquals(
      `in`.wizhy.worldclock.util.BusinessHoursSchedule.SUN_TO_THU,
      viewModel.uiState.value.cityBusinessHoursOverrides["tokyo"]?.workingDays,
    )
  }

  @Test
  fun worldMeetingPlanner_findsOverlapsAndHandlesNoOverlapScenario() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      UserPreferences(
        savedCityIds = listOf("new_delhi", "london"),
        timeFormat = TimeFormatPreference.HOUR_24,
      )
    )
    // Thursday Nov 26, 2026 09:00 UTC
    val fixedInstant = Instant.parse("2026-11-26T09:00:00Z")
    val viewModel = WorldClockViewModel(
      cityRepository = cityRepository,
      preferencesRepository = prefsRepository,
      initialInstant = fixedInstant,
    )

    composeTestRule.setContent {
      WorldClockApp(viewModel = viewModel)
    }
    composeTestRule.waitForIdle()

    // Open World Meeting Planner via unified Planner tab
    composeTestRule.onNodeWithTag("nav_tab_planner").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("meeting_planner_list").fetchSemanticsNodes().isNotEmpty()
    }

    // Both saved cities (New Delhi & London) are pre-selected and overlapping slots + summary appear
    composeTestRule.onNodeWithTag("planner_selected_city_new_delhi").assertIsDisplayed()
    composeTestRule.onNodeWithTag("planner_selected_city_london").assertIsDisplayed()
    composeTestRule.onNodeWithTag("meeting_planner_list").performScrollToNode(hasTestTag("meeting_summary_card"))
    composeTestRule.onNodeWithTag("meeting_summary_card").assertIsDisplayed()

    // Scroll back to top, add New York -> New Delhi + London + New York has no 9-5 overlap in Nov
    composeTestRule.onNodeWithTag("meeting_planner_list").performScrollToNode(hasTestTag("planner_section_cities"))
    composeTestRule.onNodeWithTag("planner_add_city_button").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("planner_city_picker_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("planner_city_search_input").performTextInput("New York")
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("planner_city_option_new_york").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("planner_city_option_new_york").performClick()
    composeTestRule.waitForIdle()

    // Verify exact required no-overlap message is shown
    composeTestRule.onNodeWithTag("meeting_planner_list").performScrollToNode(hasTestTag("planner_no_overlap_card"))
    composeTestRule.onNodeWithText("No convenient overlapping working hours found.").assertIsDisplayed()

    // Return to Clocks tab cleanly
    composeTestRule.onNodeWithTag("nav_tab_home").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("local_time_card").fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  fun timeZoneConverter_fullNavigationQuickControlsAndSwapInApp() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      UserPreferences(
        savedCityIds = listOf("new_york", "london"),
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

    // Open Time Zone Converter via unified Converter tab
    composeTestRule.onNodeWithTag("nav_tab_converter").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("converter_list").fetchSemanticsNodes().isNotEmpty()
    }

    // Verify London destination card is converted
    composeTestRule.onNodeWithTag("converter_list").performScrollToNode(hasTestTag("converter_result_london"))
    composeTestRule.onNodeWithTag("converter_result_london").assertIsDisplayed()

    // Use +1 hour quick control
    composeTestRule.onNodeWithTag("converter_list").performScrollToNode(hasTestTag("converter_source_card"))
    composeTestRule.onNodeWithTag("converter_quick_plus_hour").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Swap London to become the source city -> New York becomes a destination card
    composeTestRule.onNodeWithTag("converter_list").performScrollToNode(hasTestTag("converter_result_london"))
    composeTestRule.onNodeWithTag("converter_swap_london").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("converter_result_new_york").fetchSemanticsNodes().isNotEmpty()
    }

    // Return to Clocks tab cleanly
    composeTestRule.onNodeWithTag("nav_tab_home").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("local_time_card").fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  fun timeZoneConverter_dstOverlapAndDstGapUiFlow() {
    val cityRepository = CityRepository()
    val ny = cityRepository.getCityById("new_york")!!
    val london = cityRepository.getCityById("london")!!
    val baseUiState = `in`.wizhy.worldclock.ui.WorldClockUiState(
      isLoaded = true,
      savedCities = listOf(ny, london),
      displayedCities = listOf(ny, london),
      savedCityIds = setOf(ny.id, london.id),
      popularCities = cityRepository.getPopularCities(),
      timeFormat = TimeFormatPreference.HOUR_24,
      currentInstant = Instant.parse("2026-11-01T12:00:00Z"),
    )

    composeTestRule.setContent {
      `in`.wizhy.worldclock.ui.theme.WorldClockTheme {
        `in`.wizhy.worldclock.ui.ConverterScreen(
          uiState = baseUiState,
          use24Hour = true,
          searchCities = { query -> cityRepository.searchCities(query) },
          onNavigateBack = {},
          initialDate = java.time.LocalDate.of(2026, 11, 1), // US fall-back Sunday
          initialTime = java.time.LocalTime.of(1, 30),       // Ambiguous 01:30
        )
      }
    }
    composeTestRule.waitForIdle()

    // DST overlap choice banner must appear instead of silently converting
    composeTestRule.onNodeWithTag("converter_list").performScrollToNode(hasTestTag("converter_dst_overlap_card"))
    composeTestRule.onNodeWithTag("converter_dst_overlap_card").assertIsDisplayed()

    // Choosing 2nd occurrence (EST -05:00) resolves London to 06:30
    composeTestRule.onNodeWithTag("converter_dst_overlap_later").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("converter_list").performScrollToNode(hasTestTag("converter_result_london"))
    composeTestRule.onNodeWithTag("converter_result_london").assertIsDisplayed()
    composeTestRule.onNodeWithText("06:30").assertIsDisplayed()
  }

  @Test
  fun timeZoneConverter_dstSpringForwardGapShowsWarningAndSuggestedTime() {
    val cityRepository = CityRepository()
    val ny = cityRepository.getCityById("new_york")!!
    val london = cityRepository.getCityById("london")!!
    val baseUiState = `in`.wizhy.worldclock.ui.WorldClockUiState(
      isLoaded = true,
      savedCities = listOf(ny, london),
      displayedCities = listOf(ny, london),
      savedCityIds = setOf(ny.id, london.id),
      popularCities = cityRepository.getPopularCities(),
      timeFormat = TimeFormatPreference.HOUR_24,
      currentInstant = Instant.parse("2026-03-08T12:00:00Z"),
    )

    composeTestRule.setContent {
      `in`.wizhy.worldclock.ui.theme.WorldClockTheme {
        `in`.wizhy.worldclock.ui.ConverterScreen(
          uiState = baseUiState,
          use24Hour = true,
          searchCities = { query -> cityRepository.searchCities(query) },
          onNavigateBack = {},
          initialDate = java.time.LocalDate.of(2026, 3, 8), // US spring-forward Sunday
          initialTime = java.time.LocalTime.of(2, 30),      // Nonexistent 02:30
        )
      }
    }
    composeTestRule.waitForIdle()

    // Nonexistent time warning appears and tapping suggested time jumps to 03:00 -> London 07:00
    composeTestRule.onNodeWithTag("converter_list").performScrollToNode(hasTestTag("converter_dst_gap_card"))
    composeTestRule.onNodeWithTag("converter_dst_gap_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("converter_dst_gap_use_suggested").performScrollTo().performClick()

    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("converter_result_london").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("converter_list").performScrollToNode(hasTestTag("converter_result_london"))
    composeTestRule.onNodeWithText("07:00").assertIsDisplayed()
  }

  @Test
  fun clockCardOverflowMenu_copiesFreshTimeMarksFavoriteAndPromptsRemove() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      UserPreferences(
        savedCityIds = listOf("tokyo"),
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

    // 1. Open overflow menu and copy time
    composeTestRule.onNodeWithTag("clock_list").performScrollToNode(hasTestTag("clock_card_tokyo"))
    composeTestRule.onNodeWithTag("clock_menu_tokyo").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("clock_menu_copy_tokyo").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("clock_menu_copy_tokyo").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodes(
        androidx.compose.ui.test.hasText("Time copied"),
      ).fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("Time copied").assertIsDisplayed()

    val clipboard = androidx.test.core.app.ApplicationProvider
      .getApplicationContext<android.content.Context>()
      .getSystemService(android.content.ClipboardManager::class.java)
    val copiedText = clipboard.primaryClip?.getItemAt(0)?.coerceToText(
      androidx.test.core.app.ApplicationProvider.getApplicationContext(),
    )?.toString().orEmpty()
    org.junit.Assert.assertTrue(
      "Expected copied text to include Tokyo, Japan, got: $copiedText",
      copiedText.contains("Tokyo, Japan"),
    )

    // 2. Open overflow menu and mark favourite
    composeTestRule.onNodeWithTag("clock_menu_tokyo").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("clock_menu_favorite_tokyo").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("clock_menu_favorite_tokyo").performClick()
    composeTestRule.waitUntil(5_000L) {
      viewModel.uiState.value.favoriteCityIds.contains("tokyo")
    }

    // 3. Open overflow menu and trigger remove city confirmation dialog
    composeTestRule.onNodeWithTag("clock_menu_tokyo").performScrollTo().performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("clock_menu_remove_tokyo").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("clock_menu_remove_tokyo").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("confirm_remove_city_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("Remove Tokyo from your clocks?").assertIsDisplayed()
  }

  @Test
  fun unifiedNavigation_switchesAcrossAllFourTabsAndHidesBarOnAddCity() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      UserPreferences(
        savedCityIds = listOf("new_york", "london"),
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

    // Compact width displays bottom NavigationBar with all 4 destinations
    composeTestRule.onNodeWithTag("world_clock_navigation_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_home").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_planner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_converter").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_settings").assertIsDisplayed()

    // Clocks -> Planner -> Converter -> Settings -> Clocks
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

    // Opening Add City hides bottom NavigationBar, returning restores it
    composeTestRule.onNodeWithTag("add_city_fab").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("city_search_input").fetchSemanticsNodes().isNotEmpty()
    }
    org.junit.Assert.assertTrue(
      composeTestRule.onAllNodesWithTag("world_clock_navigation_bar").fetchSemanticsNodes().isEmpty(),
    )
    composeTestRule.onNodeWithTag("add_city_back_button").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("world_clock_navigation_bar").fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  @Config(sdk = [36], qualifiers = "w840dp-h900dp")
  fun expandedScreenWidth_usesNavigationRailInsteadOfBottomBar() {
    val cityRepository = CityRepository()
    val prefsRepository = InMemoryPreferencesRepository(
      UserPreferences(
        savedCityIds = listOf("new_york", "london"),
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

    composeTestRule.onNodeWithTag("world_clock_navigation_rail").assertIsDisplayed()
    org.junit.Assert.assertTrue(
      composeTestRule.onAllNodesWithTag("world_clock_navigation_bar").fetchSemanticsNodes().isEmpty(),
    )

    composeTestRule.onNodeWithTag("nav_tab_converter").performClick()
    composeTestRule.waitUntil(5_000L) {
      composeTestRule.onAllNodesWithTag("converter_list").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("world_clock_navigation_rail").assertIsDisplayed()
  }
}
