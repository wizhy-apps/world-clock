package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.ClockStylePreference
import com.example.data.ThemePreference
import com.example.data.TimeFormatPreference
import com.example.ui.components.SettingsRadioRow
import com.example.ui.components.SettingsSectionCard
import com.example.ui.components.SettingsSwitchRow
import com.example.ui.theme.ClockZoneMonoStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  selectedTheme: ThemePreference,
  selectedClockStyle: ClockStylePreference,
  selectedTimeFormat: TimeFormatPreference,
  showSeconds: Boolean,
  sortFavoritesFirst: Boolean,
  onSelectTheme: (ThemePreference) -> Unit,
  onSelectClockStyle: (ClockStylePreference) -> Unit,
  onSelectTimeFormat: (TimeFormatPreference) -> Unit,
  onToggleShowSeconds: (Boolean) -> Unit,
  onToggleSortFavoritesFirst: (Boolean) -> Unit,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.titleLarge,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("settings_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_navigate_back),
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxSize()
          .testTag("settings_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
      ) {
        // Appearance
        item(key = "section_appearance") {
          SettingsSectionCard(
            sectionTitle = stringResource(R.string.settings_section_appearance),
          ) {
            Text(
              text = stringResource(R.string.settings_theme_title),
              style = MaterialTheme.typography.titleSmall,
              color = colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            SettingsRadioRow(
              title = stringResource(R.string.theme_system),
              icon = Icons.Rounded.BrightnessAuto,
              selected = selectedTheme == ThemePreference.SYSTEM,
              onClick = { onSelectTheme(ThemePreference.SYSTEM) },
              testTag = "theme_option_system",
            )
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            SettingsRadioRow(
              title = stringResource(R.string.theme_light),
              icon = Icons.Rounded.LightMode,
              selected = selectedTheme == ThemePreference.LIGHT,
              onClick = { onSelectTheme(ThemePreference.LIGHT) },
              testTag = "theme_option_light",
            )
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            SettingsRadioRow(
              title = stringResource(R.string.theme_dark),
              icon = Icons.Rounded.DarkMode,
              selected = selectedTheme == ThemePreference.DARK,
              onClick = { onSelectTheme(ThemePreference.DARK) },
              testTag = "theme_option_dark",
            )
          }
        }

        // Clock Style & Time Format
        item(key = "section_time") {
          SettingsSectionCard(
            sectionTitle = stringResource(R.string.settings_section_time),
          ) {
            Text(
              text = stringResource(R.string.settings_clock_style_title),
              style = MaterialTheme.typography.titleSmall,
              color = colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            SettingsRadioRow(
              title = stringResource(R.string.clock_style_digital),
              subtitle = stringResource(R.string.clock_style_digital_desc),
              icon = Icons.Rounded.Numbers,
              selected = selectedClockStyle == ClockStylePreference.DIGITAL,
              onClick = { onSelectClockStyle(ClockStylePreference.DIGITAL) },
              testTag = "clock_style_option_digital",
            )
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            SettingsRadioRow(
              title = stringResource(R.string.clock_style_analog),
              subtitle = stringResource(R.string.clock_style_analog_desc),
              icon = Icons.Rounded.Schedule,
              selected = selectedClockStyle == ClockStylePreference.ANALOG,
              onClick = { onSelectClockStyle(ClockStylePreference.ANALOG) },
              testTag = "clock_style_option_analog",
            )
            HorizontalDivider(
              modifier = Modifier.padding(vertical = 4.dp),
              color = colorScheme.outlineVariant.copy(alpha = 0.8f),
            )
            Text(
              text = stringResource(R.string.settings_time_format_title),
              style = MaterialTheme.typography.titleSmall,
              color = colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            SettingsRadioRow(
              title = stringResource(R.string.time_format_device),
              subtitle = stringResource(R.string.time_format_device_desc),
              icon = Icons.Rounded.SettingsSuggest,
              selected = selectedTimeFormat == TimeFormatPreference.DEVICE_DEFAULT,
              onClick = { onSelectTimeFormat(TimeFormatPreference.DEVICE_DEFAULT) },
              testTag = "time_format_option_device",
            )
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            SettingsRadioRow(
              title = stringResource(R.string.time_format_12h),
              subtitle = stringResource(R.string.time_format_12h_example),
              icon = Icons.Rounded.Schedule,
              selected = selectedTimeFormat == TimeFormatPreference.HOUR_12,
              onClick = { onSelectTimeFormat(TimeFormatPreference.HOUR_12) },
              testTag = "time_format_option_12h",
            )
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            SettingsRadioRow(
              title = stringResource(R.string.time_format_24h),
              subtitle = stringResource(R.string.time_format_24h_example),
              icon = Icons.Rounded.AccessTime,
              selected = selectedTimeFormat == TimeFormatPreference.HOUR_24,
              onClick = { onSelectTimeFormat(TimeFormatPreference.HOUR_24) },
              testTag = "time_format_option_24h",
            )
            HorizontalDivider(
              modifier = Modifier.padding(vertical = 4.dp),
              color = colorScheme.outlineVariant.copy(alpha = 0.8f),
            )
            SettingsSwitchRow(
              title = stringResource(R.string.settings_show_seconds),
              subtitle = stringResource(R.string.settings_show_seconds_desc),
              icon = Icons.Rounded.Timer,
              checked = showSeconds,
              onCheckedChange = onToggleShowSeconds,
              testTag = "show_seconds_switch",
            )
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            SettingsSwitchRow(
              title = stringResource(R.string.settings_sort_favorites_first),
              subtitle = stringResource(R.string.settings_sort_favorites_first_desc),
              icon = Icons.Rounded.Star,
              checked = sortFavoritesFirst,
              onCheckedChange = onToggleSortFavoritesFirst,
              testTag = "sort_favorites_first_switch",
            )
          }
        }

        // About
        item(key = "section_about") {
          SettingsSectionCard(
            sectionTitle = stringResource(R.string.settings_section_about),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(42.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Public,
                      contentDescription = null,
                      tint = colorScheme.primary,
                      modifier = Modifier.size(24.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text(
                      text = stringResource(R.string.app_name),
                      style = MaterialTheme.typography.titleMedium,
                      color = colorScheme.onSurface,
                    )
                    Text(
                      text = stringResource(R.string.settings_version_label, BuildConfig.VERSION_NAME),
                      style = MaterialTheme.typography.bodySmall,
                      color = colorScheme.onSurfaceVariant,
                    )
                  }
                }

                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = colorScheme.surfaceContainerLow,
                  border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                  Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = ClockZoneMonoStyle,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }

              Spacer(modifier = Modifier.height(14.dp))
              HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))
              Spacer(modifier = Modifier.height(14.dp))

              Text(
                text = stringResource(R.string.settings_about_title),
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = stringResource(R.string.settings_about_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}
