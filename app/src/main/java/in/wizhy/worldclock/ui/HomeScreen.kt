package `in`.wizhy.worldclock.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.data.ClockStylePreference
import `in`.wizhy.worldclock.ui.components.BusinessHoursDialog
import `in`.wizhy.worldclock.ui.components.CityNicknameDialog
import `in`.wizhy.worldclock.ui.components.ClockCard
import `in`.wizhy.worldclock.ui.components.EmptyClockState
import `in`.wizhy.worldclock.ui.components.LocalTimeCard
import `in`.wizhy.worldclock.ui.components.WorldDaylightMapCard
import `in`.wizhy.worldclock.ui.theme.SectionEyebrowStyle
import `in`.wizhy.worldclock.util.BusinessHoursSchedule
import `in`.wizhy.worldclock.util.BusinessHoursUtils
import `in`.wizhy.worldclock.util.CityTimeResult
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  uiState: WorldClockUiState,
  use24Hour: Boolean,
  onNavigateToAddCity: () -> Unit,
  onNavigateToSettings: () -> Unit,
  onNavigateToMeetingPlanner: () -> Unit = {},
  onNavigateToConverter: () -> Unit = {},
  onToggleClockStyle: () -> Unit,
  onToggleEditMode: () -> Unit,
  onToggleCompactMode: () -> Unit = {},
  onToggleFavoriteCity: (String) -> Unit,
  onSetShowFavoritesOnly: (Boolean) -> Unit,
  onSetCityNickname: (String, String?) -> Unit = { _, _ -> },
  onSetCityBusinessHours: (String, BusinessHoursSchedule?) -> Unit,
  onMoveCityUp: (Int) -> Unit,
  onMoveCityDown: (Int) -> Unit,
  onMoveCity: (Int, Int) -> Boolean = { _, _ -> false },
  onRequestRemoveCity: (City) -> Unit,
  onCancelRemoveCity: () -> Unit,
  onConfirmRemoveCity: () -> Unit,
  onSwipeRemoveCity: (City) -> Unit = onRequestRemoveCity,
  onUndoRemoveCity: () -> Unit = {},
  modifier: Modifier = Modifier,
  scaffoldWindowInsets: WindowInsets = WindowInsets.safeDrawing,
  showNavigationShortcuts: Boolean = true,
) {
  val colorScheme = MaterialTheme.colorScheme
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()
  val copiedLabel = stringResource(R.string.toast_time_copied)
  val shareChooserTitle = stringResource(R.string.share_city_time_title)
  val undoLabel = stringResource(R.string.action_undo)
  val localZone = ZoneId.systemDefault()
  val referenceZone = remember(uiState.referenceCity, localZone) {
    uiState.referenceCity?.let { TimeZoneUtils.parseZoneIdOrNull(it.timeZoneId) } ?: localZone
  }
  var cityEditingBusinessHours by remember { mutableStateOf<City?>(null) }
  var cityEditingNickname by remember { mutableStateOf<City?>(null) }
  var userMapExpandedOverride by rememberSaveable { mutableStateOf<Boolean?>(null) }

  fun copyCityTimeFresh(city: City) {
    val text = TimeZoneUtils.formatCityTimeForCopy(
      cityName = city.name,
      country = city.country,
      timeZoneId = city.timeZoneId,
      instant = Instant.now(),
      use24Hour = use24Hour,
    ) ?: return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(city.name, text))
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    coroutineScope.launch {
      snackbarHostState.showSnackbar(copiedLabel)
    }
  }

  fun shareCityTimeFresh(city: City) {
    val text = TimeZoneUtils.formatCityTimeForShare(
      cityName = city.name,
      country = city.country,
      timeZoneId = city.timeZoneId,
      instant = Instant.now(),
      use24Hour = use24Hour,
    ) ?: return
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, city.name)
      putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(shareIntent, shareChooserTitle))
  }

  fun handleSwipeRemove(city: City) {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    onSwipeRemoveCity(city)
    val message = context.getString(R.string.snackbar_city_removed, city.name)
    coroutineScope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      val result = snackbarHostState.showSnackbar(
        message = message,
        actionLabel = undoLabel,
        duration = SnackbarDuration.Short,
      )
      if (result == SnackbarResult.ActionPerformed) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onUndoRemoveCity()
      }
    }
  }

  val localClock = remember(uiState.currentInstant, use24Hour, uiState.showSeconds, localZone) {
    TimeZoneUtils.computeLocalClock(
      instant = uiState.currentInstant,
      use24Hour = use24Hour,
      localZoneId = localZone,
      showSeconds = uiState.showSeconds,
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = colorScheme.background,
    contentWindowInsets = scaffoldWindowInsets,
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.testTag("home_snackbar_host"),
      )
    },
    topBar = {
      TopAppBar(
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.titleLarge,
              color = colorScheme.onBackground,
              maxLines = 1,
              overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
          }
        },
        actions = {
          if (uiState.displayedCities.isNotEmpty()) {
            TextButton(
              onClick = onToggleEditMode,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("edit_mode_button"),
            ) {
              Text(
                text = stringResource(
                  if (uiState.isEditMode) R.string.action_done else R.string.action_edit,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.primary,
              )
            }
          }
          IconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onToggleClockStyle()
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("toggle_clock_style_button"),
          ) {
            val isAnalog = uiState.clockStyle == ClockStylePreference.ANALOG
            Icon(
              imageVector = if (isAnalog) Icons.Rounded.Numbers else Icons.Rounded.Schedule,
              contentDescription = stringResource(
                if (isAnalog) R.string.cd_switch_to_digital else R.string.cd_switch_to_analog,
              ),
              tint = if (isAnalog) colorScheme.primary else colorScheme.onSurfaceVariant,
            )
          }
          if (showNavigationShortcuts) {
            IconButton(
              onClick = onNavigateToSettings,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_open_settings),
                tint = colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = colorScheme.background,
          scrolledContainerColor = colorScheme.surfaceContainerLow,
        ),
      )
    },
    floatingActionButton = {
      if (uiState.savedCities.isNotEmpty() && !uiState.isEditMode) {
        ExtendedFloatingActionButton(
          onClick = onNavigateToAddCity,
          icon = {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
            )
          },
          text = {
            Text(
              text = stringResource(R.string.action_add_city),
              style = MaterialTheme.typography.labelLarge,
            )
          },
          shape = RoundedCornerShape(18.dp),
          containerColor = colorScheme.secondary,
          contentColor = colorScheme.onSecondary,
          elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 3.dp,
            pressedElevation = 6.dp,
          ),
          modifier = Modifier.testTag("add_city_fab"),
        )
      }
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      val useTwoColumns = maxWidth >= 600.dp && !uiState.compactMode
      val mapExpanded = userMapExpandedOverride ?: (maxHeight >= 580.dp)

      if (!uiState.isLoaded) {
        Box(modifier = Modifier.fillMaxSize())
      } else if (useTwoColumns && uiState.savedCities.isNotEmpty()) {
        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          modifier = Modifier
            .widthIn(max = 920.dp)
            .fillMaxSize()
            .testTag("clock_list"),
          contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 8.dp,
            bottom = 96.dp,
          ),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item(span = { GridItemSpan(maxLineSpan) }, key = "local_time_header") {
            LocalTimeCard(
              localClock = localClock,
              clockStyle = uiState.clockStyle,
              showSeconds = uiState.showSeconds,
            )
          }

          item(span = { GridItemSpan(maxLineSpan) }, key = "world_daylight_map") {
            WorldDaylightMapCard(
              instant = uiState.currentInstant,
              savedCities = uiState.savedCities,
              favoriteCityIds = uiState.favoriteCityIds,
              referenceCityId = uiState.referenceCity?.id,
              expanded = mapExpanded,
              onToggleExpanded = { userMapExpandedOverride = !mapExpanded },
            )
          }

          item(span = { GridItemSpan(maxLineSpan) }, key = "saved_cities_label") {
            SavedCitiesSectionHeader(
              count = uiState.displayedCities.size,
              referenceCityName = uiState.referenceCity?.name,
              showToolShortcuts = showNavigationShortcuts,
              onOpenMeetingPlanner = onNavigateToMeetingPlanner,
              onOpenConverter = onNavigateToConverter,
            )
          }

          item(span = { GridItemSpan(maxLineSpan) }, key = "favorites_filter_row") {
            FavoritesFilterRow(
              totalCount = uiState.savedCities.size,
              favoritesCount = uiState.favoriteCityIds.size,
              showFavoritesOnly = uiState.showFavoritesOnly,
              compactMode = uiState.compactMode,
              onSetShowFavoritesOnly = onSetShowFavoritesOnly,
              onToggleCompactMode = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleCompactMode()
              },
            )
          }

          if (uiState.displayedCities.isEmpty() && uiState.showFavoritesOnly) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "favorites_empty_state") {
              EmptyFavoritesState(onShowAll = { onSetShowFavoritesOnly(false) })
            }
          } else {
            itemsIndexed(
              items = uiState.displayedCities,
              key = { _, city -> city.id },
            ) { index, city ->
              val timeResult = remember(
                city.timeZoneId,
                uiState.currentInstant,
                use24Hour,
                uiState.showSeconds,
                referenceZone,
              ) {
                TimeZoneUtils.computeCityTime(
                  timeZoneId = city.timeZoneId,
                  instant = uiState.currentInstant,
                  use24Hour = use24Hour,
                  localZoneId = referenceZone,
                  showSeconds = uiState.showSeconds,
                )
              }
              val overrideSchedule = uiState.cityBusinessHoursOverrides[city.id]
              val activeSchedule = overrideSchedule ?: uiState.defaultBusinessHours
              val businessHours = remember(timeResult, activeSchedule, overrideSchedule != null) {
                if (timeResult is CityTimeResult.Valid) {
                  BusinessHoursUtils.evaluate(
                    cityZonedDateTime = timeResult.zonedDateTime,
                    schedule = activeSchedule,
                    isCustomOverride = overrideSchedule != null,
                  )
                } else {
                  null
                }
              }
              val isFavorite = uiState.favoriteCityIds.contains(city.id)
              val canMoveUp = index > 0 && (
                !uiState.sortFavoritesFirst ||
                  isFavorite == uiState.favoriteCityIds.contains(uiState.displayedCities[index - 1].id)
                )
              val canMoveDown = index < uiState.displayedCities.lastIndex && (
                !uiState.sortFavoritesFirst ||
                  isFavorite == uiState.favoriteCityIds.contains(uiState.displayedCities[index + 1].id)
                )
              SwipeableDraggableClockItem(
                city = city,
                index = index,
                isEditMode = uiState.isEditMode,
                onSwipeRemove = { handleSwipeRemove(city) },
                onDragMove = onMoveCity,
                modifier = Modifier.animateItem(),
              ) { dragHandleModifier ->
                ClockCard(
                  city = city,
                  timeResult = timeResult,
                  clockStyle = uiState.clockStyle,
                  use24Hour = use24Hour,
                  showSeconds = uiState.showSeconds,
                  compactAnalog = true,
                  compactMode = false,
                  isFavorite = isFavorite,
                  nickname = uiState.cityNicknames[city.id],
                  onToggleFavorite = { onToggleFavoriteCity(city.id) },
                  onEditNickname = { cityEditingNickname = city },
                  businessHours = businessHours,
                  onEditBusinessHours = { cityEditingBusinessHours = city },
                  onCopyTime = { copyCityTimeFresh(city) },
                  onShareTime = { shareCityTimeFresh(city) },
                  isEditMode = uiState.isEditMode,
                  canMoveUp = canMoveUp,
                  canMoveDown = canMoveDown,
                  onMoveUp = { onMoveCityUp(index) },
                  onMoveDown = { onMoveCityDown(index) },
                  onRequestRemove = { onRequestRemoveCity(city) },
                  dragHandleModifier = dragHandleModifier,
                )
              }
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .testTag("clock_list"),
          contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = if (uiState.savedCities.isEmpty()) 28.dp else 96.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(if (uiState.compactMode) 10.dp else 14.dp),
        ) {
          item(key = "local_time_header") {
            LocalTimeCard(
              localClock = localClock,
              clockStyle = uiState.clockStyle,
              showSeconds = uiState.showSeconds,
            )
          }

          if (uiState.savedCities.isNotEmpty()) {
            item(key = "world_daylight_map") {
              WorldDaylightMapCard(
                instant = uiState.currentInstant,
                savedCities = uiState.savedCities,
                favoriteCityIds = uiState.favoriteCityIds,
                referenceCityId = uiState.referenceCity?.id,
                expanded = mapExpanded,
                onToggleExpanded = { userMapExpandedOverride = !mapExpanded },
              )
            }
          }

          if (uiState.savedCities.isEmpty()) {
            item(key = "empty_state") {
              EmptyClockState(onAddFirstCity = onNavigateToAddCity)
            }
            if (showNavigationShortcuts) {
              item(key = "quick_tools_empty") {
                QuickToolsEmptyRow(
                  onOpenMeetingPlanner = onNavigateToMeetingPlanner,
                  onOpenConverter = onNavigateToConverter,
                )
              }
            }
          } else {
            item(key = "saved_cities_label") {
              SavedCitiesSectionHeader(
                count = uiState.displayedCities.size,
                referenceCityName = uiState.referenceCity?.name,
                showToolShortcuts = showNavigationShortcuts,
                onOpenMeetingPlanner = onNavigateToMeetingPlanner,
                onOpenConverter = onNavigateToConverter,
              )
            }

            item(key = "favorites_filter_row") {
              FavoritesFilterRow(
                totalCount = uiState.savedCities.size,
                favoritesCount = uiState.favoriteCityIds.size,
                showFavoritesOnly = uiState.showFavoritesOnly,
                compactMode = uiState.compactMode,
                onSetShowFavoritesOnly = onSetShowFavoritesOnly,
                onToggleCompactMode = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onToggleCompactMode()
                },
              )
            }

            if (uiState.displayedCities.isEmpty() && uiState.showFavoritesOnly) {
              item(key = "favorites_empty_state") {
                EmptyFavoritesState(onShowAll = { onSetShowFavoritesOnly(false) })
              }
            } else {
              itemsIndexed(
                items = uiState.displayedCities,
                key = { _, city -> city.id },
              ) { index, city ->
                val timeResult = remember(
                  city.timeZoneId,
                  uiState.currentInstant,
                  use24Hour,
                  uiState.showSeconds,
                  referenceZone,
                ) {
                  TimeZoneUtils.computeCityTime(
                    timeZoneId = city.timeZoneId,
                    instant = uiState.currentInstant,
                    use24Hour = use24Hour,
                    localZoneId = referenceZone,
                    showSeconds = uiState.showSeconds,
                  )
                }
                val overrideSchedule = uiState.cityBusinessHoursOverrides[city.id]
                val activeSchedule = overrideSchedule ?: uiState.defaultBusinessHours
                val businessHours = remember(timeResult, activeSchedule, overrideSchedule != null) {
                  if (timeResult is CityTimeResult.Valid) {
                    BusinessHoursUtils.evaluate(
                      cityZonedDateTime = timeResult.zonedDateTime,
                      schedule = activeSchedule,
                      isCustomOverride = overrideSchedule != null,
                    )
                  } else {
                    null
                  }
                }
                val isFavorite = uiState.favoriteCityIds.contains(city.id)
                val canMoveUp = index > 0 && (
                  !uiState.sortFavoritesFirst ||
                    isFavorite == uiState.favoriteCityIds.contains(uiState.displayedCities[index - 1].id)
                  )
                val canMoveDown = index < uiState.displayedCities.lastIndex && (
                  !uiState.sortFavoritesFirst ||
                    isFavorite == uiState.favoriteCityIds.contains(uiState.displayedCities[index + 1].id)
                  )
                SwipeableDraggableClockItem(
                  city = city,
                  index = index,
                  isEditMode = uiState.isEditMode,
                  onSwipeRemove = { handleSwipeRemove(city) },
                  onDragMove = onMoveCity,
                  modifier = Modifier.animateItem(),
                ) { dragHandleModifier ->
                  ClockCard(
                    city = city,
                    timeResult = timeResult,
                    clockStyle = uiState.clockStyle,
                    use24Hour = use24Hour,
                    showSeconds = uiState.showSeconds,
                    compactAnalog = false,
                    compactMode = uiState.compactMode,
                    isFavorite = isFavorite,
                    nickname = uiState.cityNicknames[city.id],
                    onToggleFavorite = { onToggleFavoriteCity(city.id) },
                    onEditNickname = { cityEditingNickname = city },
                    businessHours = businessHours,
                    onEditBusinessHours = { cityEditingBusinessHours = city },
                    onCopyTime = { copyCityTimeFresh(city) },
                    onShareTime = { shareCityTimeFresh(city) },
                    isEditMode = uiState.isEditMode,
                    canMoveUp = canMoveUp,
                    canMoveDown = canMoveDown,
                    onMoveUp = { onMoveCityUp(index) },
                    onMoveDown = { onMoveCityDown(index) },
                    onRequestRemove = { onRequestRemoveCity(city) },
                    dragHandleModifier = dragHandleModifier,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  val pendingCity = uiState.cityPendingDelete
  if (pendingCity != null) {
    AlertDialog(
      onDismissRequest = onCancelRemoveCity,
      shape = RoundedCornerShape(24.dp),
      containerColor = colorScheme.surface,
      icon = {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colorScheme.errorContainer.copy(alpha = 0.75f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = colorScheme.error,
            modifier = Modifier.size(22.dp),
          )
        }
      },
      title = {
        Text(
          text = stringResource(R.string.dialog_remove_city_title, pendingCity.name),
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Text(
          text = stringResource(R.string.dialog_remove_city_message, pendingCity.name),
          style = MaterialTheme.typography.bodyMedium,
          color = colorScheme.onSurfaceVariant,
        )
      },
      confirmButton = {
        TextButton(
          onClick = onConfirmRemoveCity,
          modifier = Modifier.testTag("confirm_remove_city_button"),
        ) {
          Text(
            text = stringResource(R.string.action_remove),
            color = colorScheme.error,
            style = MaterialTheme.typography.labelLarge,
          )
        }
      },
      dismissButton = {
        TextButton(
          onClick = onCancelRemoveCity,
          modifier = Modifier.testTag("cancel_remove_city_button"),
        ) {
          Text(
            text = stringResource(R.string.action_cancel),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      },
    )
  }

  val editingCity = cityEditingBusinessHours
  if (editingCity != null) {
    val existingOverride = uiState.cityBusinessHoursOverrides[editingCity.id]
    BusinessHoursDialog(
      title = stringResource(R.string.dialog_business_hours_city_title, editingCity.name),
      initialSchedule = existingOverride ?: uiState.defaultBusinessHours,
      use24Hour = use24Hour,
      showResetToDefault = existingOverride != null,
      onResetToDefault = {
        onSetCityBusinessHours(editingCity.id, null)
        cityEditingBusinessHours = null
      },
      onDismiss = { cityEditingBusinessHours = null },
      onConfirm = { updatedSchedule ->
        onSetCityBusinessHours(editingCity.id, updatedSchedule)
        cityEditingBusinessHours = null
      },
    )
  }

  val nicknameCity = cityEditingNickname
  if (nicknameCity != null) {
    CityNicknameDialog(
      cityName = nicknameCity.name,
      currentNickname = uiState.cityNicknames[nicknameCity.id],
      onDismiss = { cityEditingNickname = null },
      onSave = { updatedLabel ->
        onSetCityNickname(nicknameCity.id, updatedLabel)
        cityEditingNickname = null
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableDraggableClockItem(
  city: City,
  index: Int,
  isEditMode: Boolean,
  onSwipeRemove: () -> Unit,
  onDragMove: (Int, Int) -> Boolean,
  modifier: Modifier = Modifier,
  content: @Composable (dragHandleModifier: Modifier) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val haptics = LocalHapticFeedback.current
  val currentIndex by rememberUpdatedState(index)
  val currentOnDragMove by rememberUpdatedState(onDragMove)
  val currentOnSwipeRemove by rememberUpdatedState(onSwipeRemove)
  var dragOffsetY by remember { mutableFloatStateOf(0f) }
  var isDragging by remember { mutableStateOf(false) }
  var itemHeightPx by remember { mutableIntStateOf(220) }

  val dragHandleModifier = Modifier.pointerInput(city.id, isEditMode) {
    if (!isEditMode) return@pointerInput
    detectDragGestures(
      onDragStart = {
        isDragging = true
        dragOffsetY = 0f
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
      },
      onDragEnd = {
        isDragging = false
        dragOffsetY = 0f
      },
      onDragCancel = {
        isDragging = false
        dragOffsetY = 0f
      },
      onDrag = { change, dragAmount ->
        change.consume()
        dragOffsetY += dragAmount.y
        val threshold = (itemHeightPx * 0.55f).coerceAtLeast(64f)
        if (dragOffsetY > threshold) {
          if (currentOnDragMove(currentIndex, currentIndex + 1)) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            dragOffsetY -= itemHeightPx
          } else {
            dragOffsetY = threshold * 0.4f
          }
        } else if (dragOffsetY < -threshold) {
          if (currentOnDragMove(currentIndex, currentIndex - 1)) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            dragOffsetY += itemHeightPx
          } else {
            dragOffsetY = -threshold * 0.4f
          }
        }
      },
    )
  }

  val dismissState = rememberSwipeToDismissBoxState(
    confirmValueChange = { targetValue ->
      if (!isEditMode && targetValue == SwipeToDismissBoxValue.EndToStart) {
        currentOnSwipeRemove()
        true
      } else {
        false
      }
    },
  )

  Box(
    modifier = modifier
      .onSizeChanged { if (it.height > 0) itemHeightPx = it.height }
      .zIndex(if (isDragging) 1f else 0f)
      .graphicsLayer {
        translationY = if (isDragging) dragOffsetY else 0f
        scaleX = if (isDragging) 1.02f else 1f
        scaleY = if (isDragging) 1.02f else 1f
      },
  ) {
    if (isEditMode) {
      content(dragHandleModifier)
    } else {
      SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .clip(RoundedCornerShape(22.dp))
              .background(colorScheme.errorContainer)
              .padding(horizontal = 24.dp),
            contentAlignment = Alignment.CenterEnd,
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.cd_swipe_to_remove, city.name),
              tint = colorScheme.error,
              modifier = Modifier.size(24.dp),
            )
          }
        },
        modifier = Modifier.testTag("swipe_box_${city.id}"),
      ) {
        content(dragHandleModifier)
      }
    }
  }
}

@Composable
private fun QuickToolsEmptyRow(
  onOpenMeetingPlanner: () -> Unit,
  onOpenConverter: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    QuickToolCard(
      icon = Icons.Rounded.Groups,
      title = stringResource(R.string.meeting_planner_title),
      contentDescription = stringResource(R.string.cd_open_meeting_planner),
      onClick = onOpenMeetingPlanner,
      modifier = Modifier
        .weight(1f)
        .testTag("meeting_planner_button"),
    )
    QuickToolCard(
      icon = Icons.Rounded.SwapHoriz,
      title = stringResource(R.string.converter_title),
      contentDescription = stringResource(R.string.cd_open_converter),
      onClick = onOpenConverter,
      modifier = Modifier
        .weight(1f)
        .testTag("converter_button"),
    )
  }
}

@Composable
private fun QuickToolCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun SavedCitiesSectionHeader(
  count: Int,
  referenceCityName: String? = null,
  showToolShortcuts: Boolean = true,
  onOpenMeetingPlanner: () -> Unit = {},
  onOpenConverter: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(start = 4.dp, end = 4.dp, top = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = if (showToolShortcuts) 6.dp else 0.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = stringResource(R.string.saved_cities_header).uppercase(),
            style = SectionEyebrowStyle,
            color = colorScheme.onSurfaceVariant,
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = colorScheme.surfaceContainer,
            border = BorderStroke(0.75.dp, colorScheme.outlineVariant),
          ) {
            Text(
              text = count.toString(),
              style = MaterialTheme.typography.labelSmall,
              color = colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
        if (!showToolShortcuts && !referenceCityName.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(50),
            color = colorScheme.primaryContainer,
            modifier = Modifier.testTag("reference_city_badge"),
          ) {
            Text(
              text = stringResource(R.string.label_comparing_with, referenceCityName),
              style = MaterialTheme.typography.labelSmall,
              color = colorScheme.onPrimaryContainer,
              maxLines = 1,
              overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }
      if (showToolShortcuts && !referenceCityName.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(50),
          color = colorScheme.primaryContainer,
          modifier = Modifier.testTag("reference_city_badge"),
        ) {
          Text(
            text = stringResource(R.string.label_comparing_with, referenceCityName),
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }
    }

    if (showToolShortcuts) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onOpenMeetingPlanner)
            .testTag("meeting_planner_button"),
          shape = RoundedCornerShape(50),
          color = colorScheme.primaryContainer,
          border = BorderStroke(0.75.dp, colorScheme.primary.copy(alpha = 0.25f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Groups,
              contentDescription = stringResource(R.string.cd_open_meeting_planner),
              tint = colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = stringResource(R.string.planner_short_label),
              style = MaterialTheme.typography.labelSmall,
              color = colorScheme.onPrimaryContainer,
            )
          }
        }

        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onOpenConverter)
            .testTag("converter_button"),
          shape = RoundedCornerShape(50),
          color = colorScheme.secondaryContainer,
          border = BorderStroke(0.75.dp, colorScheme.secondary.copy(alpha = 0.25f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.SwapHoriz,
              contentDescription = stringResource(R.string.cd_open_converter),
              tint = colorScheme.secondary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = stringResource(R.string.converter_short_label),
              style = MaterialTheme.typography.labelSmall,
              color = colorScheme.onSecondaryContainer,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FavoritesFilterRow(
  totalCount: Int,
  favoritesCount: Int,
  showFavoritesOnly: Boolean,
  compactMode: Boolean,
  onSetShowFavoritesOnly: (Boolean) -> Unit,
  onToggleCompactMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val chipColors = FilterChipDefaults.filterChipColors(
    containerColor = colorScheme.surface,
    labelColor = colorScheme.onSurfaceVariant,
    selectedContainerColor = colorScheme.primaryContainer,
    selectedLabelColor = colorScheme.onPrimaryContainer,
    selectedLeadingIconColor = colorScheme.primary,
  )

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilterChip(
        selected = !showFavoritesOnly,
        onClick = { onSetShowFavoritesOnly(false) },
        label = {
          Text(
            text = stringResource(R.string.filter_all_cities, totalCount),
            style = MaterialTheme.typography.labelMedium,
          )
        },
        shape = RoundedCornerShape(12.dp),
        colors = chipColors,
        border = FilterChipDefaults.filterChipBorder(
          enabled = true,
          selected = !showFavoritesOnly,
          borderColor = colorScheme.outlineVariant,
          selectedBorderColor = colorScheme.primary.copy(alpha = 0.35f),
        ),
        modifier = Modifier.testTag("filter_chip_all"),
      )

      FilterChip(
        selected = showFavoritesOnly,
        onClick = { onSetShowFavoritesOnly(true) },
        leadingIcon = {
          Icon(
            imageVector = if (showFavoritesOnly) Icons.Rounded.Star else Icons.Rounded.StarOutline,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        label = {
          Text(
            text = stringResource(R.string.filter_favorite_cities, favoritesCount),
            style = MaterialTheme.typography.labelMedium,
          )
        },
        shape = RoundedCornerShape(12.dp),
        colors = chipColors,
        border = FilterChipDefaults.filterChipBorder(
          enabled = true,
          selected = showFavoritesOnly,
          borderColor = colorScheme.outlineVariant,
          selectedBorderColor = colorScheme.primary.copy(alpha = 0.35f),
        ),
        modifier = Modifier.testTag("filter_chip_favorites"),
      )
    }

    IconButton(
      onClick = onToggleCompactMode,
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("density_toggle_button"),
    ) {
      Icon(
        imageVector = if (compactMode) Icons.Rounded.ViewAgenda else Icons.AutoMirrored.Rounded.ViewList,
        contentDescription = stringResource(
          if (compactMode) R.string.cd_switch_to_comfortable else R.string.cd_switch_to_compact,
        ),
        tint = if (compactMode) colorScheme.primary else colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun EmptyFavoritesState(
  onShowAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("favorites_empty_state"),
    shape = RoundedCornerShape(24.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = Icons.Rounded.StarOutline,
        contentDescription = null,
        tint = colorScheme.primary,
        modifier = Modifier.size(38.dp),
      )
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = stringResource(R.string.favorites_empty_title),
        style = MaterialTheme.typography.titleMedium,
        color = colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.favorites_empty_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(16.dp))
      OutlinedButton(
        onClick = onShowAll,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("show_all_cities_button"),
      ) {
        Text(
          text = stringResource(R.string.action_show_all_cities),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}
