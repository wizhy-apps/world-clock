package `in`.wizhy.worldclock.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.ui.theme.ClockDigitLargeStyle
import `in`.wizhy.worldclock.ui.theme.ClockMeridiemStyle
import `in`.wizhy.worldclock.ui.theme.ClockZoneMonoStyle
import `in`.wizhy.worldclock.ui.theme.LocalClockColors
import `in`.wizhy.worldclock.util.CityTimeResult
import `in`.wizhy.worldclock.util.ConversionResult
import `in`.wizhy.worldclock.util.ConvertedDestination
import `in`.wizhy.worldclock.util.DstOffsetOption
import `in`.wizhy.worldclock.util.RelativeDay
import `in`.wizhy.worldclock.util.TimeConverterUtils
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.Locale

@Composable
fun ConvertedCityCard(
  destination: ConvertedDestination,
  onSwapToSource: () -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val clockColors = LocalClockColors.current

  val relativeDayText = when (destination.dayDeltaFromSource) {
    -1L -> stringResource(R.string.label_yesterday)
    0L -> stringResource(R.string.label_today)
    1L -> stringResource(R.string.label_tomorrow)
    else -> TimeConverterUtils.formatRelativeDayTag(destination.dayDeltaFromSource)
  }
  val relBg = when (destination.relativeDay) {
    RelativeDay.TODAY -> colorScheme.surfaceContainerHigh
    else -> colorScheme.secondaryContainer
  }
  val relFg = when (destination.relativeDay) {
    RelativeDay.TODAY -> colorScheme.onSurfaceVariant
    else -> colorScheme.onSecondaryContainer
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("converter_result_${destination.city.id}"),
    shape = RoundedCornerShape(22.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = destination.city.flagEmoji,
            style = MaterialTheme.typography.headlineMedium,
          )
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = destination.city.name,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Icon(
                imageVector = if (destination.isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                contentDescription = null,
                tint = if (destination.isDaytime) {
                  clockColors.dayBadgeForeground
                } else {
                  clockColors.nightBadgeForeground
                },
                modifier = Modifier.size(14.dp),
              )
            }
            Text(
              text = destination.city.country,
              style = MaterialTheme.typography.bodySmall,
              color = colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onSwapToSource,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("converter_swap_${destination.city.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SwapVert,
              contentDescription = stringResource(R.string.cd_swap_with_source, destination.city.name),
              tint = colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = onRemove,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("converter_remove_${destination.city.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_remove_destination, destination.city.name),
              tint = colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Row(verticalAlignment = Alignment.Bottom) {
          Text(
            text = destination.timeDigits,
            style = ClockDigitLargeStyle.copy(color = colorScheme.onSurface),
          )
          if (!destination.amPmMarker.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = destination.amPmMarker,
              style = ClockMeridiemStyle.copy(color = colorScheme.onSurfaceVariant),
              modifier = Modifier.padding(bottom = 7.dp),
            )
          }
        }

        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = relBg,
          ) {
            Text(
              text = relativeDayText,
              style = MaterialTheme.typography.labelSmall,
              color = relFg,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
          Text(
            text = "${destination.dayOfWeek}, ${destination.formattedDate}",
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
          )
        }
      }

      HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.55f))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = destination.offsetSummary,
          style = ClockZoneMonoStyle.copy(color = colorScheme.onSurfaceVariant),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = destination.relativeTimeDiff,
          style = MaterialTheme.typography.labelSmall,
          color = colorScheme.primary,
        )
      }
    }
  }
}

@Composable
fun DstGapWarningCard(
  gap: ConversionResult.DstGap,
  onUseSuggestedTime: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("converter_dst_gap_card"),
    shape = RoundedCornerShape(22.dp),
    color = colorScheme.errorContainer.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.ErrorOutline,
          contentDescription = null,
          tint = colorScheme.error,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = stringResource(R.string.converter_dst_gap_title),
          style = MaterialTheme.typography.titleSmall,
          color = colorScheme.onErrorContainer,
        )
      }
      Text(
        text = stringResource(
          R.string.converter_dst_gap_message,
          gap.sourceCity.name,
          gap.transitionBeforeTimeFormatted,
          gap.offsetBeforeFormatted,
          gap.transitionAfterTimeFormatted,
          gap.offsetAfterFormatted,
        ),
        style = MaterialTheme.typography.bodySmall,
        color = colorScheme.onErrorContainer,
      )
      Button(
        onClick = onUseSuggestedTime,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("converter_dst_gap_use_suggested"),
      ) {
        Text(
          text = stringResource(R.string.converter_dst_gap_action, gap.suggestedValidTimeFormatted),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DstOverlapChoiceCard(
  cityName: String,
  earlierOption: DstOffsetOption,
  laterOption: DstOffsetOption,
  selectedOffset: ZoneOffset?,
  onSelectOffset: (ZoneOffset) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val chipColors = FilterChipDefaults.filterChipColors(
    containerColor = colorScheme.surface,
    labelColor = colorScheme.onSurface,
    selectedContainerColor = colorScheme.primary,
    selectedLabelColor = colorScheme.onPrimary,
  )

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("converter_dst_overlap_card"),
    shape = RoundedCornerShape(22.dp),
    color = colorScheme.secondaryContainer.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.WarningAmber,
          contentDescription = null,
          tint = colorScheme.secondary,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = stringResource(R.string.converter_dst_overlap_title),
          style = MaterialTheme.typography.titleSmall,
          color = colorScheme.onSecondaryContainer,
        )
      }

      Text(
        text = stringResource(R.string.converter_dst_overlap_message, cityName),
        style = MaterialTheme.typography.bodySmall,
        color = colorScheme.onSecondaryContainer,
      )

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        val earlierLabel = if (earlierOption.isDaylightSavings) {
          "${stringResource(R.string.converter_dst_first_occurrence)} • ${earlierOption.labelSummary}"
        } else {
          "${stringResource(R.string.converter_dst_earlier_occurrence)} • ${earlierOption.labelSummary}"
        }
        FilterChip(
          selected = selectedOffset == earlierOption.offset,
          onClick = { onSelectOffset(earlierOption.offset) },
          label = {
            Text(
              text = earlierLabel,
              style = MaterialTheme.typography.labelMedium,
            )
          },
          shape = RoundedCornerShape(12.dp),
          colors = chipColors,
          modifier = Modifier.testTag("converter_dst_overlap_earlier"),
        )

        val laterLabel = if (!laterOption.isDaylightSavings) {
          "${stringResource(R.string.converter_dst_second_occurrence)} • ${laterOption.labelSummary}"
        } else {
          "${stringResource(R.string.converter_dst_later_occurrence)} • ${laterOption.labelSummary}"
        }
        FilterChip(
          selected = selectedOffset == laterOption.offset,
          onClick = { onSelectOffset(laterOption.offset) },
          label = {
            Text(
              text = laterLabel,
              style = MaterialTheme.typography.labelMedium,
            )
          },
          shape = RoundedCornerShape(12.dp),
          colors = chipColors,
          modifier = Modifier.testTag("converter_dst_overlap_later"),
        )
      }
    }
  }
}

@Composable
fun ManualTimeInputDialog(
  initialTime: LocalTime,
  use24Hour: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (LocalTime) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val initialHourDisplay = if (use24Hour) {
    initialTime.hour
  } else {
    when {
      initialTime.hour == 0 -> 12
      initialTime.hour > 12 -> initialTime.hour - 12
      else -> initialTime.hour
    }
  }
  var hourText by remember(initialTime, use24Hour) {
    mutableStateOf(String.format(Locale.US, "%02d", initialHourDisplay))
  }
  var minuteText by remember(initialTime) {
    mutableStateOf(String.format(Locale.US, "%02d", initialTime.minute))
  }
  var isPm by remember(initialTime) {
    mutableStateOf(initialTime.hour >= 12)
  }

  val parsedTime = TimeConverterUtils.parseManualTimeOrNull(
    hourText = hourText,
    minuteText = minuteText,
    use24Hour = use24Hour,
    isPm = isPm,
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("converter_manual_time_dialog"),
    shape = RoundedCornerShape(24.dp),
    containerColor = colorScheme.surface,
    icon = {
      Icon(
        imageVector = Icons.Rounded.Schedule,
        contentDescription = null,
        tint = colorScheme.primary,
      )
    },
    title = {
      Text(
        text = stringResource(R.string.converter_enter_time_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = hourText,
            onValueChange = { input ->
              hourText = input.filter { it.isDigit() }.take(2)
            },
            label = { Text(text = stringResource(R.string.converter_hour_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("converter_manual_hour_input"),
          )
          Text(
            text = ":",
            style = MaterialTheme.typography.headlineMedium,
            color = colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = minuteText,
            onValueChange = { input ->
              minuteText = input.filter { it.isDigit() }.take(2)
            },
            label = { Text(text = stringResource(R.string.converter_minute_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("converter_manual_minute_input"),
          )
        }

        if (!use24Hour) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = !isPm,
              onClick = { isPm = false },
              label = { Text(text = stringResource(R.string.converter_am)) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("converter_manual_am"),
            )
            FilterChip(
              selected = isPm,
              onClick = { isPm = true },
              label = { Text(text = stringResource(R.string.converter_pm)) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("converter_manual_pm"),
            )
          }
        }

        if (parsedTime == null) {
          Text(
            text = stringResource(R.string.converter_time_input_error),
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = { parsedTime?.let(onConfirm) },
        enabled = parsedTime != null,
        modifier = Modifier.testTag("converter_manual_time_confirm"),
      ) {
        Text(
          text = stringResource(R.string.action_ok),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(R.string.action_cancel),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
  )
}

@Composable
fun ConverterCityPickerDialog(
  title: String,
  disabledCityIds: Set<String>,
  savedCities: List<City>,
  popularCities: List<City>,
  currentInstant: Instant,
  use24Hour: Boolean,
  searchCities: (String) -> List<City>,
  onSelectCity: (City) -> Unit,
  onDismiss: () -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  var query by remember { mutableStateOf("") }

  val results = remember(query, savedCities, popularCities) {
    if (query.isBlank()) {
      val ordered = LinkedHashMap<String, City>()
      savedCities.forEach { ordered[it.id] = it }
      popularCities.forEach { ordered.putIfAbsent(it.id, it) }
      ordered.values.toList()
    } else {
      searchCities(query).take(40)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("converter_city_picker_dialog"),
    shape = RoundedCornerShape(24.dp),
    containerColor = colorScheme.surface,
    title = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 360.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          singleLine = true,
          placeholder = {
            Text(
              text = stringResource(R.string.search_city_placeholder),
              style = MaterialTheme.typography.bodyMedium,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
          },
          trailingIcon = {
            if (query.isNotEmpty()) {
              IconButton(onClick = { query = "" }) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.cd_clear_search),
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("converter_city_search_input"),
        )

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(results, key = { it.id }) { city ->
            val disabled = disabledCityIds.contains(city.id)
            val preview = remember(city.timeZoneId, currentInstant, use24Hour) {
              TimeZoneUtils.computeCityTime(
                timeZoneId = city.timeZoneId,
                instant = currentInstant,
                use24Hour = use24Hour,
              )
            }
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = !disabled) { onSelectCity(city) }
                .testTag("converter_city_option_${city.id}"),
              shape = RoundedCornerShape(14.dp),
              color = if (disabled) colorScheme.surfaceContainer else colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.65f)),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(text = city.flagEmoji, style = MaterialTheme.typography.bodyLarge)
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = city.name,
                      style = MaterialTheme.typography.titleSmall,
                      color = if (disabled) colorScheme.onSurfaceVariant else colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = city.country,
                      style = MaterialTheme.typography.bodySmall,
                      color = colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                if (disabled) {
                  Text(
                    text = stringResource(R.string.planner_city_selected),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.primary,
                  )
                } else if (preview is CityTimeResult.Valid) {
                  Text(
                    text = preview.fullFormattedTime,
                    style = ClockZoneMonoStyle.copy(color = colorScheme.onSurfaceVariant),
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(R.string.action_done),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
  )
}
