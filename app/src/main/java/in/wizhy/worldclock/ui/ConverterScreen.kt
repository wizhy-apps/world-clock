package `in`.wizhy.worldclock.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.ui.components.ConvertedCityCard
import `in`.wizhy.worldclock.ui.components.ConverterCityPickerDialog
import `in`.wizhy.worldclock.ui.components.DstGapWarningCard
import `in`.wizhy.worldclock.ui.components.DstOverlapChoiceCard
import `in`.wizhy.worldclock.ui.components.ManualTimeInputDialog
import `in`.wizhy.worldclock.ui.theme.ClockDigitPreviewStyle
import `in`.wizhy.worldclock.ui.theme.ClockZoneMonoStyle
import `in`.wizhy.worldclock.ui.theme.SectionEyebrowStyle
import `in`.wizhy.worldclock.util.ConversionResult
import `in`.wizhy.worldclock.util.TimeConverterUtils
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConverterScreen(
  uiState: WorldClockUiState,
  use24Hour: Boolean,
  searchCities: (String) -> List<City>,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
  initialDate: LocalDate? = null,
  initialTime: LocalTime? = null,
  showBackNavigation: Boolean = true,
  scaffoldWindowInsets: WindowInsets = WindowInsets.safeDrawing,
) {
  val colorScheme = MaterialTheme.colorScheme
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val initialPair = remember {
    TimeConverterUtils.resolveInitialCities(
      savedCities = uiState.savedCities,
      popularCities = uiState.popularCities,
    )
  }

  var sourceCity by remember { mutableStateOf(initialPair.first) }
  var destinationCities by remember { mutableStateOf(initialPair.second) }

  val initialSourceZdt = remember {
    val zone = TimeZoneUtils.parseZoneIdOrNull(initialPair.first.timeZoneId) ?: ZoneId.systemDefault()
    uiState.currentInstant.atZone(zone)
  }
  var sourceDate by remember { mutableStateOf(initialDate ?: initialSourceZdt.toLocalDate()) }
  var sourceTime by remember {
    mutableStateOf(initialTime ?: LocalTime.of(initialSourceZdt.hour, initialSourceZdt.minute))
  }
  var selectedOverlapOffset by remember { mutableStateOf<ZoneOffset?>(null) }

  var showSourcePicker by remember { mutableStateOf(false) }
  var showDestinationPicker by remember { mutableStateOf(false) }
  var showDatePicker by remember { mutableStateOf(false) }
  var showManualTimeDialog by remember { mutableStateOf(false) }

  val conversionResult = remember(
    sourceCity,
    sourceDate,
    sourceTime,
    destinationCities,
    use24Hour,
    selectedOverlapOffset,
  ) {
    TimeConverterUtils.convert(
      sourceCity = sourceCity,
      sourceDate = sourceDate,
      sourceTime = sourceTime,
      destinationCities = destinationCities,
      use24Hour = use24Hour,
      selectedOverlapOffset = selectedOverlapOffset,
    )
  }

  val copiedMessage = stringResource(R.string.converter_copied_message)
  val shareChooserTitle = stringResource(R.string.converter_share_chooser_title)

  fun jumpToNowInSource() {
    val zone = TimeZoneUtils.parseZoneIdOrNull(sourceCity.timeZoneId) ?: ZoneId.systemDefault()
    val nowZdt = Instant.now().atZone(zone)
    sourceDate = nowZdt.toLocalDate()
    sourceTime = LocalTime.of(nowZdt.hour, nowZdt.minute)
    selectedOverlapOffset = null
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = colorScheme.background,
    contentWindowInsets = scaffoldWindowInsets,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (!showBackNavigation) {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.SwapHoriz,
                  contentDescription = null,
                  tint = colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Text(
              text = stringResource(R.string.converter_title),
              style = MaterialTheme.typography.titleLarge,
              color = colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        navigationIcon = {
          if (showBackNavigation) {
            IconButton(
              onClick = onNavigateBack,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("converter_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_navigate_back),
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
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxSize()
          .testTag("converter_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Source City, Date, Time & Quick Controls Card
        item(key = "source_card") {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("converter_source_card"),
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = stringResource(R.string.converter_section_source).uppercase(),
                style = SectionEyebrowStyle,
                color = colorScheme.onSurfaceVariant,
              )

              // Source City Selector
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { showSourcePicker = true }
                  .testTag("converter_source_city_button"),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.primaryContainer.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f)),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Text(
                      text = sourceCity.flagEmoji,
                      style = MaterialTheme.typography.headlineMedium,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = sourceCity.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      val subText = if (conversionResult is ConversionResult.Converted) {
                        "${sourceCity.country} • ${conversionResult.sourceOffsetSummary}"
                      } else {
                        sourceCity.country
                      }
                      Text(
                        text = subText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.cd_change_source_city),
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }

              // Date & Time Controls
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  modifier = Modifier
                    .weight(1.25f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDatePicker = true }
                    .testTag("converter_date_button"),
                  shape = RoundedCornerShape(14.dp),
                  color = colorScheme.surfaceContainerLow,
                  border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CalendarMonth,
                      contentDescription = stringResource(R.string.cd_pick_date),
                      tint = colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = TimeConverterUtils.formatDateDisplay(sourceDate),
                      style = MaterialTheme.typography.labelLarge,
                      color = colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                Surface(
                  modifier = Modifier
                    .weight(0.95f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showManualTimeDialog = true }
                    .testTag("converter_time_button"),
                  shape = RoundedCornerShape(14.dp),
                  color = colorScheme.surfaceContainerLow,
                  border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Schedule,
                      contentDescription = stringResource(R.string.cd_edit_source_time),
                      tint = colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = TimeZoneUtils.formatLocalTime(sourceTime, use24Hour),
                      style = ClockDigitPreviewStyle.copy(color = colorScheme.onSurface),
                      maxLines = 1,
                    )
                  }
                }
              }

              // Quick Controls: Now, +1 hour, +1 day, Reset
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                val quickChipColors = AssistChipDefaults.assistChipColors(
                  containerColor = colorScheme.surfaceContainerLow,
                  labelColor = colorScheme.onSurface,
                  leadingIconContentColor = colorScheme.primary,
                )
                AssistChip(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    jumpToNowInSource()
                  },
                  label = {
                    Text(
                      text = stringResource(R.string.converter_quick_now),
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  shape = RoundedCornerShape(10.dp),
                  colors = quickChipColors,
                  modifier = Modifier.testTag("converter_quick_now"),
                )
                AssistChip(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val advanced = LocalDateTime.of(sourceDate, sourceTime).plusHours(1)
                    sourceDate = advanced.toLocalDate()
                    sourceTime = advanced.toLocalTime()
                    selectedOverlapOffset = null
                  },
                  label = {
                    Text(
                      text = stringResource(R.string.converter_quick_plus_hour),
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  shape = RoundedCornerShape(10.dp),
                  colors = quickChipColors,
                  modifier = Modifier.testTag("converter_quick_plus_hour"),
                )
                AssistChip(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    sourceDate = sourceDate.plusDays(1)
                    selectedOverlapOffset = null
                  },
                  label = {
                    Text(
                      text = stringResource(R.string.converter_quick_plus_day),
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  shape = RoundedCornerShape(10.dp),
                  colors = quickChipColors,
                  modifier = Modifier.testTag("converter_quick_plus_day"),
                )
                AssistChip(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    sourceDate = initialSourceZdt.toLocalDate()
                    sourceTime = LocalTime.of(initialSourceZdt.hour, initialSourceZdt.minute)
                    selectedOverlapOffset = null
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Rounded.Refresh,
                      contentDescription = null,
                      modifier = Modifier.size(15.dp),
                    )
                  },
                  label = {
                    Text(
                      text = stringResource(R.string.converter_quick_reset),
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  shape = RoundedCornerShape(10.dp),
                  colors = quickChipColors,
                  modifier = Modifier.testTag("converter_quick_reset"),
                )
              }
            }
          }
        }

        // DST Gap / Overlap Handling Banners
        when (val res = conversionResult) {
          is ConversionResult.DstGap -> {
            item(key = "dst_gap_banner") {
              DstGapWarningCard(
                gap = res,
                onUseSuggestedTime = {
                  sourceDate = res.suggestedValidDateTime.toLocalDate()
                  sourceTime = res.suggestedValidDateTime.toLocalTime()
                  selectedOverlapOffset = null
                },
              )
            }
          }

          is ConversionResult.DstOverlapPendingChoice -> {
            item(key = "dst_overlap_pending") {
              DstOverlapChoiceCard(
                cityName = res.sourceCity.name,
                earlierOption = res.earlierOption,
                laterOption = res.laterOption,
                selectedOffset = null,
                onSelectOffset = { selectedOverlapOffset = it },
              )
            }
          }

          is ConversionResult.Converted -> {
            if (res.overlapContext != null) {
              item(key = "dst_overlap_resolved") {
                DstOverlapChoiceCard(
                  cityName = res.sourceCity.name,
                  earlierOption = res.overlapContext.earlierOption,
                  laterOption = res.overlapContext.laterOption,
                  selectedOffset = res.overlapContext.selectedOffset,
                  onSelectOffset = { selectedOverlapOffset = it },
                )
              }
            }
          }

          is ConversionResult.InvalidZone -> {
            item(key = "invalid_zone") {
              Text(
                text = stringResource(R.string.error_invalid_timezone),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.error,
              )
            }
          }
        }

        // Destinations Header + Add City Button
        item(key = "destinations_header") {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.converter_section_destinations).uppercase(),
              style = SectionEyebrowStyle,
              color = colorScheme.onSurfaceVariant,
            )
            if (destinationCities.size < TimeConverterUtils.MAX_DESTINATIONS) {
              AssistChip(
                onClick = { showDestinationPicker = true },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = {
                  Text(
                    text = stringResource(R.string.converter_add_destination),
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                shape = RoundedCornerShape(12.dp),
                colors = AssistChipDefaults.assistChipColors(
                  containerColor = colorScheme.primaryContainer,
                  labelColor = colorScheme.onPrimaryContainer,
                  leadingIconContentColor = colorScheme.primary,
                ),
                modifier = Modifier.testTag("converter_add_destination_button"),
              )
            }
          }
        }

        // Converted Results
        if (conversionResult is ConversionResult.Converted) {
          if (conversionResult.destinations.isEmpty()) {
            item(key = "empty_destinations") {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
              ) {
                Text(
                  text = stringResource(R.string.converter_no_destinations),
                  style = MaterialTheme.typography.bodyMedium,
                  color = colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(18.dp),
                )
              }
            }
          } else {
            items(
              items = conversionResult.destinations,
              key = { it.city.id },
            ) { dest ->
              ConvertedCityCard(
                destination = dest,
                onSwapToSource = {
                  val previousSource = sourceCity
                  sourceCity = dest.city
                  destinationCities = destinationCities
                    .map { if (it.id == dest.city.id) previousSource else it }
                    .distinctBy { it.id }
                  selectedOverlapOffset = null
                },
                onRemove = {
                  destinationCities = destinationCities.filterNot { it.id == dest.city.id }
                },
              )
            }

            // Copy & Share Actions
            item(key = "copy_share_actions") {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    val text = TimeConverterUtils.formatShareableConversion(conversionResult)
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Time Conversion", text))
                    scope.launch {
                      snackbarHostState.showSnackbar(copiedMessage)
                    }
                  },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("converter_copy_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = stringResource(R.string.converter_action_copy),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Button(
                  onClick = {
                    val text = TimeConverterUtils.formatShareableConversion(conversionResult)
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_SUBJECT, shareChooserTitle)
                      putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, shareChooserTitle))
                  },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("converter_share_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = stringResource(R.string.converter_action_share),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }

        item(key = "bottom_spacer") {
          Spacer(modifier = Modifier.size(20.dp))
        }
      }
    }
  }

  if (showSourcePicker) {
    ConverterCityPickerDialog(
      title = stringResource(R.string.converter_pick_source_title),
      disabledCityIds = setOf(sourceCity.id),
      savedCities = uiState.savedCities,
      popularCities = uiState.popularCities,
      currentInstant = uiState.currentInstant,
      use24Hour = use24Hour,
      searchCities = searchCities,
      onSelectCity = { picked ->
        val oldSource = sourceCity
        sourceCity = picked
        // If picked was in destinations, replace it with oldSource so user doesn't lose a city
        if (destinationCities.any { it.id == picked.id }) {
          destinationCities = destinationCities
            .map { if (it.id == picked.id) oldSource else it }
            .distinctBy { it.id }
        }
        selectedOverlapOffset = null
        showSourcePicker = false
      },
      onDismiss = { showSourcePicker = false },
    )
  }

  if (showDestinationPicker) {
    ConverterCityPickerDialog(
      title = stringResource(R.string.converter_pick_destination_title),
      disabledCityIds = destinationCities.map { it.id }.toSet() + sourceCity.id,
      savedCities = uiState.savedCities,
      popularCities = uiState.popularCities,
      currentInstant = uiState.currentInstant,
      use24Hour = use24Hour,
      searchCities = searchCities,
      onSelectCity = { picked ->
        if (picked.id != sourceCity.id &&
          destinationCities.none { it.id == picked.id } &&
          destinationCities.size < TimeConverterUtils.MAX_DESTINATIONS
        ) {
          destinationCities = destinationCities + picked
        }
        showDestinationPicker = false
      },
      onDismiss = { showDestinationPicker = false },
    )
  }

  if (showDatePicker) {
    val initialMillis = sourceDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              sourceDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              selectedOverlapOffset = null
            }
            showDatePicker = false
          },
        ) {
          Text(text = stringResource(R.string.action_ok))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showManualTimeDialog) {
    ManualTimeInputDialog(
      initialTime = sourceTime,
      use24Hour = use24Hour,
      onDismiss = { showManualTimeDialog = false },
      onConfirm = { newTime ->
        sourceTime = newTime
        selectedOverlapOffset = null
        showManualTimeDialog = false
      },
    )
  }
}
