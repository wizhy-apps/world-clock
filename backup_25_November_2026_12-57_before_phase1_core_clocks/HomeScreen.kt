package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.City
import com.example.data.ClockStylePreference
import com.example.ui.components.ClockCard
import com.example.ui.components.EmptyClockState
import com.example.ui.components.LocalTimeCard
import com.example.ui.theme.SectionEyebrowStyle
import com.example.util.TimeZoneUtils
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  uiState: WorldClockUiState,
  use24Hour: Boolean,
  onNavigateToAddCity: () -> Unit,
  onNavigateToSettings: () -> Unit,
  onToggleClockStyle: () -> Unit,
  onToggleEditMode: () -> Unit,
  onMoveCityUp: (Int) -> Unit,
  onMoveCityDown: (Int) -> Unit,
  onRequestRemoveCity: (City) -> Unit,
  onCancelRemoveCity: () -> Unit,
  onConfirmRemoveCity: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val localZone = ZoneId.systemDefault()
  val localClock = remember(uiState.currentInstant, use24Hour, localZone) {
    TimeZoneUtils.computeLocalClock(
      instant = uiState.currentInstant,
      use24Hour = use24Hour,
      localZoneId = localZone,
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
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
            )
          }
        },
        actions = {
          if (uiState.savedCities.isNotEmpty()) {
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
            onClick = onToggleClockStyle,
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
          containerColor = colorScheme.primary,
          contentColor = colorScheme.onPrimary,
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
      val useTwoColumns = maxWidth >= 600.dp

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
            )
          }

          item(span = { GridItemSpan(maxLineSpan) }, key = "saved_cities_label") {
            SavedCitiesSectionHeader(count = uiState.savedCities.size)
          }

          itemsIndexed(
            items = uiState.savedCities,
            key = { _, city -> city.id },
          ) { index, city ->
            val timeResult = remember(city.timeZoneId, uiState.currentInstant, use24Hour, localZone) {
              TimeZoneUtils.computeCityTime(
                timeZoneId = city.timeZoneId,
                instant = uiState.currentInstant,
                use24Hour = use24Hour,
                localZoneId = localZone,
              )
            }
            ClockCard(
              city = city,
              timeResult = timeResult,
              clockStyle = uiState.clockStyle,
              isEditMode = uiState.isEditMode,
              canMoveUp = index > 0,
              canMoveDown = index < uiState.savedCities.lastIndex,
              onMoveUp = { onMoveCityUp(index) },
              onMoveDown = { onMoveCityDown(index) },
              onRequestRemove = { onRequestRemoveCity(city) },
              modifier = Modifier.animateItem(),
            )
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
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item(key = "local_time_header") {
            LocalTimeCard(
              localClock = localClock,
              clockStyle = uiState.clockStyle,
            )
          }

          if (uiState.savedCities.isEmpty()) {
            item(key = "empty_state") {
              EmptyClockState(onAddFirstCity = onNavigateToAddCity)
            }
          } else {
            item(key = "saved_cities_label") {
              SavedCitiesSectionHeader(count = uiState.savedCities.size)
            }

            itemsIndexed(
              items = uiState.savedCities,
              key = { _, city -> city.id },
            ) { index, city ->
              val timeResult = remember(city.timeZoneId, uiState.currentInstant, use24Hour, localZone) {
                TimeZoneUtils.computeCityTime(
                  timeZoneId = city.timeZoneId,
                  instant = uiState.currentInstant,
                  use24Hour = use24Hour,
                  localZoneId = localZone,
                )
              }
              ClockCard(
                city = city,
                timeResult = timeResult,
                clockStyle = uiState.clockStyle,
                isEditMode = uiState.isEditMode,
                canMoveUp = index > 0,
                canMoveDown = index < uiState.savedCities.lastIndex,
                onMoveUp = { onMoveCityUp(index) },
                onMoveDown = { onMoveCityDown(index) },
                onRequestRemove = { onRequestRemoveCity(city) },
                modifier = Modifier.animateItem(),
              )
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
}

@Composable
private fun SavedCitiesSectionHeader(
  count: Int,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(start = 4.dp, end = 4.dp, top = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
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
        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
      )
    }
  }
}
