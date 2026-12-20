package `in`.wizhy.worldclock.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import `in`.wizhy.worldclock.MainActivity
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.data.CityRepository
import `in`.wizhy.worldclock.data.ThemePreference
import `in`.wizhy.worldclock.ui.theme.WorldClockTheme
import `in`.wizhy.worldclock.util.CityTimeResult
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.time.Instant
import kotlinx.coroutines.launch

/**
 * Configuration activity launched when adding or reconfiguring either the Single City
 * or Multi-City World Clock home screen widget.
 */
class WorldClockWidgetConfigActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Android AppWidget contract: default to CANCELED if user backs out
    setResult(RESULT_CANCELED)

    val appWidgetId = intent?.extras?.getInt(
      AppWidgetManager.EXTRA_APPWIDGET_ID,
      AppWidgetManager.INVALID_APPWIDGET_ID,
    ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
      finish()
      return
    }

    val providerClassName = AppWidgetManager.getInstance(this)
      .getAppWidgetInfo(appWidgetId)
      ?.provider
      ?.className
    val isMultiCity = providerClassName == MultiCityClockWidgetReceiver::class.java.name
    val maxSelection = if (isMultiCity) MultiCityClockWidget.MAX_CITIES else 1

    val widgetDataRepository = WidgetDataRepository(applicationContext)
    val cityRepository = CityRepository()
    val deviceIs24Hour = DateFormat.is24HourFormat(this)

    setContent {
      var isLoading by remember { mutableStateOf(true) }
      var appTheme by remember { mutableStateOf(ThemePreference.SYSTEM) }
      var savedCities by remember { mutableStateOf<List<City>>(emptyList()) }
      var selectedIds by remember { mutableStateOf<List<String>>(emptyList()) }
      var clockStyle by remember { mutableStateOf(WidgetClockStyle.FOLLOW_APP) }
      var timeFormat by remember { mutableStateOf(WidgetTimeFormat.FOLLOW_APP) }
      var themeMode by remember { mutableStateOf(WidgetThemeMode.FOLLOW_APP) }
      var isSaving by remember { mutableStateOf(false) }

      val popularCities = remember { cityRepository.getPopularCities() }
      val nowInstant = remember { Instant.now() }
      val coroutineScope = rememberCoroutineScope()

      LaunchedEffect(appWidgetId) {
        val prefs = widgetDataRepository.loadUserPreferences()
        val existingConfig = widgetDataRepository.getWidgetConfig(appWidgetId)
        val resolvedSaved = cityRepository.resolveSavedCities(
          savedIds = prefs.savedCityIds,
          customCities = prefs.customCities,
        )
        appTheme = prefs.theme
        savedCities = resolvedSaved

        val availablePool = resolvedSaved.ifEmpty { popularCities }
        val poolIds = availablePool.map { it.id }.toSet()
        val validExisting = existingConfig?.selectedCityIds
          .orEmpty()
          .filter { poolIds.contains(it) }
          .take(maxSelection)

        selectedIds = validExisting.ifEmpty {
          availablePool.take(if (isMultiCity) 2 else 1).map { it.id }
        }
        if (existingConfig != null) {
          clockStyle = existingConfig.clockStyle
          timeFormat = existingConfig.timeFormat
          themeMode = existingConfig.themeMode
        }
        isLoading = false
      }

      val resolvedTheme = when (themeMode) {
        WidgetThemeMode.FOLLOW_APP -> appTheme
        WidgetThemeMode.LIGHT -> ThemePreference.LIGHT
        WidgetThemeMode.DARK -> ThemePreference.DARK
      }
      val useDarkTheme = when (resolvedTheme) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
      }

      WorldClockTheme(darkTheme = useDarkTheme) {
        WidgetConfigScreen(
          isLoading = isLoading,
          isSaving = isSaving,
          isMultiCity = isMultiCity,
          maxSelection = maxSelection,
          savedCities = savedCities,
          popularCities = popularCities,
          selectedIds = selectedIds,
          clockStyle = clockStyle,
          timeFormat = timeFormat,
          themeMode = themeMode,
          deviceIs24Hour = deviceIs24Hour,
          nowInstant = nowInstant,
          onToggleCity = { cityId ->
            selectedIds = if (isMultiCity) {
              if (selectedIds.contains(cityId)) {
                selectedIds.filterNot { it == cityId }
              } else if (selectedIds.size < maxSelection) {
                selectedIds + cityId
              } else {
                selectedIds.drop(1) + cityId
              }
            } else {
              listOf(cityId)
            }
          },
          onClockStyleSelected = { clockStyle = it },
          onTimeFormatSelected = { timeFormat = it },
          onThemeModeSelected = { themeMode = it },
          onOpenApp = {
            startActivity(
              Intent(this@WorldClockWidgetConfigActivity, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              },
            )
            finish()
          },
          onCancel = { finish() },
          onSave = {
            if (isSaving || selectedIds.isEmpty()) return@WidgetConfigScreen
            isSaving = true
            coroutineScope.launch {
              try {
                val allSelectable = (savedCities + popularCities).associateBy { it.id }
                val chosenCities = selectedIds.mapNotNull { allSelectable[it] }
                val unsavedChosen = chosenCities.filter { chosen ->
                  savedCities.none { it.id == chosen.id }
                }
                if (unsavedChosen.isNotEmpty()) {
                  widgetDataRepository.ensureCitiesSavedInApp(unsavedChosen)
                }

                val config = WidgetInstanceConfig(
                  selectedCityIds = selectedIds,
                  clockStyle = if (isMultiCity) WidgetClockStyle.DIGITAL else clockStyle,
                  timeFormat = timeFormat,
                  themeMode = themeMode,
                )
                widgetDataRepository.saveWidgetConfig(appWidgetId, config)

                try {
                  val glanceId = GlanceAppWidgetManager(applicationContext)
                    .getGlanceIdBy(appWidgetId)
                  if (isMultiCity) {
                    MultiCityClockWidget().update(applicationContext, glanceId)
                  } else {
                    WorldClockWidget().update(applicationContext, glanceId)
                  }
                } catch (_: Exception) {
                  WidgetUpdateManager.refreshAllWidgets(applicationContext)
                }

                setResult(
                  RESULT_OK,
                  Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                )
              } finally {
                finish()
              }
            }
          },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetConfigScreen(
  isLoading: Boolean,
  isSaving: Boolean,
  isMultiCity: Boolean,
  maxSelection: Int,
  savedCities: List<City>,
  popularCities: List<City>,
  selectedIds: List<String>,
  clockStyle: WidgetClockStyle,
  timeFormat: WidgetTimeFormat,
  themeMode: WidgetThemeMode,
  deviceIs24Hour: Boolean,
  nowInstant: Instant,
  onToggleCity: (String) -> Unit,
  onClockStyleSelected: (WidgetClockStyle) -> Unit,
  onTimeFormatSelected: (WidgetTimeFormat) -> Unit,
  onThemeModeSelected: (WidgetThemeMode) -> Unit,
  onOpenApp: () -> Unit,
  onCancel: () -> Unit,
  onSave: () -> Unit,
) {
  val selectableCities = remember(savedCities, popularCities) {
    savedCities.ifEmpty { popularCities }
  }
  val preview24Hour = when (timeFormat) {
    WidgetTimeFormat.FOLLOW_APP -> deviceIs24Hour
    WidgetTimeFormat.HOUR_12 -> false
    WidgetTimeFormat.HOUR_24 -> true
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = stringResource(R.string.widget_config_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onCancel,
            modifier = Modifier.testTag("widget_config_cancel"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.action_cancel),
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
    bottomBar = {
      Surface(
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surface,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
              .weight(1f)
              .testTag("widget_config_cancel_button"),
          ) {
            Text(stringResource(R.string.action_cancel))
          }
          Button(
            onClick = onSave,
            enabled = !isLoading && !isSaving && selectedIds.isNotEmpty(),
            modifier = Modifier
              .weight(1.4f)
              .testTag("widget_config_save_button"),
          ) {
            Text(stringResource(R.string.widget_config_save))
          }
        }
      }
    },
  ) { innerPadding ->
    if (isLoading) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
      return@Scaffold
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp)
          .testTag("widget_config_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          Text(
            text = stringResource(
              if (isMultiCity) R.string.widget_config_multi_subtitle
              else R.string.widget_config_single_subtitle,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (savedCities.isEmpty()) {
          item {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              ),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = stringResource(R.string.widget_config_empty_saved),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                  onClick = onOpenApp,
                  modifier = Modifier.testTag("widget_config_open_app_button"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(stringResource(R.string.widget_config_open_app))
                }
              }
            }
          }
        }

        // Display Options
        if (!isMultiCity) {
          item {
            ConfigChipSection(
              title = stringResource(R.string.widget_config_section_style),
              options = listOf(
                WidgetClockStyle.FOLLOW_APP to stringResource(R.string.widget_option_follow_app),
                WidgetClockStyle.DIGITAL to stringResource(R.string.clock_style_digital),
                WidgetClockStyle.ANALOG to stringResource(R.string.clock_style_analog),
              ),
              selected = clockStyle,
              onSelect = onClockStyleSelected,
            )
          }
        }

        item {
          ConfigChipSection(
            title = stringResource(R.string.widget_config_section_format),
            options = listOf(
              WidgetTimeFormat.FOLLOW_APP to stringResource(R.string.widget_option_follow_app),
              WidgetTimeFormat.HOUR_12 to stringResource(R.string.time_format_12h),
              WidgetTimeFormat.HOUR_24 to stringResource(R.string.time_format_24h),
            ),
            selected = timeFormat,
            onSelect = onTimeFormatSelected,
          )
        }

        item {
          ConfigChipSection(
            title = stringResource(R.string.widget_config_section_theme),
            options = listOf(
              WidgetThemeMode.FOLLOW_APP to stringResource(R.string.widget_option_follow_app),
              WidgetThemeMode.LIGHT to stringResource(R.string.theme_light),
              WidgetThemeMode.DARK to stringResource(R.string.theme_dark),
            ),
            selected = themeMode,
            onSelect = onThemeModeSelected,
          )
        }

        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.widget_config_section_cities),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "${selectedIds.size} / $maxSelection",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        items(selectableCities, key = { it.id }) { city ->
          val isSelected = selectedIds.contains(city.id)
          val computed = remember(city.timeZoneId, nowInstant, preview24Hour) {
            TimeZoneUtils.computeCityTime(
              timeZoneId = city.timeZoneId,
              instant = nowInstant,
              use24Hour = preview24Hour,
            ) as? CityTimeResult.Valid
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isSelected) {
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
              MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.outlineVariant
              },
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("widget_config_city_${city.id}")
              .semantics(mergeDescendants = true) {}
              .clickable { onToggleCity(city.id) },
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = city.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = if (city.country.isNotBlank()) {
                    "${city.country} · ${computed?.offsetSummary ?: city.timeZoneId}"
                  } else {
                    computed?.offsetSummary ?: city.timeZoneId
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              if (computed != null) {
                Text(
                  text = computed.fullFormattedTime,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(10.dp))
              }

              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              } else {
                Spacer(modifier = Modifier.size(20.dp))
              }
            }
          }
        }

        item {
          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  }
}

@Composable
private fun <T> ConfigChipSection(
  title: String,
  options: List<Pair<T, String>>,
  selected: T,
  onSelect: (T) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      options.forEach { (value, label) ->
        FilterChip(
          selected = value == selected,
          onClick = { onSelect(value) },
          label = {
            Text(
              text = label,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}
