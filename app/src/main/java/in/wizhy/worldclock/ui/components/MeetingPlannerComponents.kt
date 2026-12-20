package `in`.wizhy.worldclock.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.ui.theme.ClockDigitPreviewStyle
import `in`.wizhy.worldclock.ui.theme.ClockZoneMonoStyle
import `in`.wizhy.worldclock.ui.theme.LocalClockColors
import `in`.wizhy.worldclock.util.CityTimeResult
import `in`.wizhy.worldclock.util.MeetingPlannerUtils
import `in`.wizhy.worldclock.util.MeetingSlot
import `in`.wizhy.worldclock.util.ParticipantSlotDetail
import `in`.wizhy.worldclock.util.ParticipantSlotStatus
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.time.Instant
import java.time.LocalDate

@Composable
fun MeetingSlotCard(
  slot: MeetingSlot,
  isSelected: Boolean,
  onSelect: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val borderColor = when {
    isSelected -> colorScheme.primary
    slot.isTopPick -> colorScheme.tertiary.copy(alpha = 0.55f)
    else -> colorScheme.outlineVariant
  }
  val containerColor = when {
    isSelected -> colorScheme.primaryContainer.copy(alpha = 0.28f)
    else -> colorScheme.surface
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onSelect)
      .testTag("meeting_slot_${slot.id}"),
    shape = RoundedCornerShape(20.dp),
    color = containerColor,
    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SlotQualityBadge(slot = slot)
          Text(
            text = MeetingPlannerUtils.formatDurationLabel(slot.durationMinutes),
            style = ClockZoneMonoStyle.copy(color = colorScheme.onSurfaceVariant),
          )
        }
        if (isSelected) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = stringResource(R.string.planner_city_selected),
            tint = colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.55f))

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        slot.participants.forEach { detail ->
          ParticipantSlotRow(detail = detail)
        }
      }
    }
  }
}

@Composable
private fun SlotQualityBadge(slot: MeetingSlot) {
  val colorScheme = MaterialTheme.colorScheme
  val (bg, fg, icon, labelRes) = when {
    slot.isTopPick && slot.isFullOverlap -> Quadruple(
      colorScheme.tertiaryContainer,
      colorScheme.onTertiaryContainer,
      Icons.Rounded.Star,
      R.string.planner_badge_best_match,
    )
    slot.isFullOverlap -> Quadruple(
      colorScheme.primaryContainer,
      colorScheme.onPrimaryContainer,
      Icons.Rounded.CheckCircle,
      R.string.planner_badge_overlap,
    )
    slot.inconvenientCount > 0 || slot.weekendCount > 0 -> Quadruple(
      colorScheme.errorContainer,
      colorScheme.onErrorContainer,
      Icons.Rounded.WarningAmber,
      R.string.planner_badge_partial,
    )
    else -> Quadruple(
      colorScheme.secondaryContainer,
      colorScheme.onSecondaryContainer,
      Icons.Rounded.Schedule,
      R.string.planner_badge_partial,
    )
  }

  Surface(
    shape = RoundedCornerShape(50),
    color = bg,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = stringResource(labelRes),
        style = MaterialTheme.typography.labelSmall,
        color = fg,
      )
    }
  }
}

@Composable
private fun ParticipantSlotRow(detail: ParticipantSlotDetail) {
  val colorScheme = MaterialTheme.colorScheme
  val clockColors = LocalClockColors.current

  val statusColor = when (detail.status) {
    ParticipantSlotStatus.WORKING_HOURS -> colorScheme.tertiary
    ParticipantSlotStatus.EXTENDED_HOURS -> colorScheme.secondary
    ParticipantSlotStatus.INCONVENIENT -> colorScheme.error
    ParticipantSlotStatus.WEEKEND -> colorScheme.onSurfaceVariant
  }
  val statusLabel = when (detail.status) {
    ParticipantSlotStatus.WORKING_HOURS -> stringResource(R.string.planner_status_working)
    ParticipantSlotStatus.EXTENDED_HOURS -> stringResource(R.string.planner_status_extended)
    ParticipantSlotStatus.INCONVENIENT -> stringResource(R.string.planner_status_inconvenient)
    ParticipantSlotStatus.WEEKEND -> stringResource(R.string.planner_status_weekend)
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = detail.city.flagEmoji,
          style = MaterialTheme.typography.bodyMedium,
        )
        Text(
          text = detail.city.name,
          style = MaterialTheme.typography.titleSmall,
          color = colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = if (detail.isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
          contentDescription = null,
          tint = if (detail.isDaytime) clockColors.dayBadgeForeground else clockColors.nightBadgeForeground,
          modifier = Modifier.size(13.dp),
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(statusColor),
        )
        Text(
          text = statusLabel,
          style = MaterialTheme.typography.labelSmall,
          color = statusColor,
        )
        Text(
          text = "• ${detail.timeZoneAbbreviation.ifBlank { detail.utcOffsetFormatted }}",
          style = ClockZoneMonoStyle.copy(color = colorScheme.onSurfaceVariant),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Column(
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = detail.timeRangeFormatted,
        style = ClockDigitPreviewStyle.copy(
          color = if (detail.status == ParticipantSlotStatus.INCONVENIENT) {
            colorScheme.error
          } else {
            colorScheme.onSurface
          },
        ),
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = detail.localDateFormatted,
          style = MaterialTheme.typography.labelSmall,
          color = colorScheme.onSurfaceVariant,
        )
        if (detail.relativeDayLabel != null) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = colorScheme.secondaryContainer,
          ) {
            Text(
              text = detail.relativeDayLabel,
              style = MaterialTheme.typography.labelSmall,
              color = colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            )
          }
        }
        if (detail.crossesMidnight) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = colorScheme.errorContainer,
          ) {
            Text(
              text = stringResource(R.string.planner_crosses_midnight),
              style = MaterialTheme.typography.labelSmall,
              color = colorScheme.onErrorContainer,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun MeetingSummaryCard(
  slot: MeetingSlot,
  anchorDate: LocalDate,
  onCopy: () -> Unit,
  onShare: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("meeting_summary_card"),
    shape = RoundedCornerShape(22.dp),
    color = colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = MeetingPlannerUtils.formatDateDisplay(anchorDate),
          style = MaterialTheme.typography.titleMedium,
          color = colorScheme.onSurface,
        )
        Text(
          text = "${slot.participants.size} cities • ${slot.durationMinutes} min",
          style = MaterialTheme.typography.bodySmall,
          color = colorScheme.onSurfaceVariant,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        slot.participants.forEach { p ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${p.city.flagEmoji} ${p.city.name}",
              style = MaterialTheme.typography.bodyMedium,
              color = colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            val suffix = if (p.relativeDayLabel != null) " (${p.relativeDayLabel})" else ""
            Text(
              text = "${p.timeRangeFormatted}$suffix",
              style = ClockZoneMonoStyle.copy(color = colorScheme.onSurfaceVariant),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onCopy,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("planner_copy_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.planner_action_copy),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Button(
          onClick = onShare,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("planner_share_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.planner_action_share),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun NoOverlapEmptyCard(
  hasAlternatives: Boolean,
  showAlternatives: Boolean,
  onToggleAlternatives: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("planner_no_overlap_card"),
    shape = RoundedCornerShape(22.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.EventBusy,
        contentDescription = null,
        tint = colorScheme.error,
        modifier = Modifier.size(34.dp),
      )
      Text(
        text = stringResource(R.string.planner_no_overlap_title),
        style = MaterialTheme.typography.titleMedium,
        color = colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.planner_no_overlap_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = colorScheme.onSurfaceVariant,
      )
      if (hasAlternatives) {
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(
          onClick = onToggleAlternatives,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("planner_toggle_alternatives_button"),
        ) {
          Text(
            text = stringResource(
              if (showAlternatives) R.string.planner_hide_alternatives else R.string.planner_show_alternatives,
            ),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
fun PlannerCityPickerDialog(
  selectedCityIds: Set<String>,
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
    modifier = Modifier.testTag("planner_city_picker_dialog"),
    shape = RoundedCornerShape(24.dp),
    containerColor = colorScheme.surface,
    title = {
      Text(
        text = stringResource(R.string.planner_pick_city_title),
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
            .testTag("planner_city_search_input"),
        )

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(results, key = { it.id }) { city ->
            val alreadySelected = selectedCityIds.contains(city.id)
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
                .clickable(enabled = !alreadySelected) { onSelectCity(city) }
                .testTag("planner_city_option_${city.id}"),
              shape = RoundedCornerShape(14.dp),
              color = if (alreadySelected) colorScheme.surfaceContainer else colorScheme.surfaceContainerLow,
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
                      color = if (alreadySelected) colorScheme.onSurfaceVariant else colorScheme.onSurface,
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
                if (alreadySelected) {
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

@Composable
fun CustomDurationDialog(
  initialMinutes: Int,
  onDismiss: () -> Unit,
  onConfirm: (Int) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  var minutes by remember(initialMinutes) {
    mutableIntStateOf(
      initialMinutes.coerceIn(
        MeetingPlannerUtils.MIN_CUSTOM_DURATION_MINUTES,
        MeetingPlannerUtils.MAX_CUSTOM_DURATION_MINUTES,
      ),
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("custom_duration_dialog"),
    shape = RoundedCornerShape(24.dp),
    containerColor = colorScheme.surface,
    title = {
      Text(
        text = stringResource(R.string.planner_custom_duration_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = {
            minutes = (minutes - 15).coerceAtLeast(MeetingPlannerUtils.MIN_CUSTOM_DURATION_MINUTES)
          },
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = colorScheme.surfaceContainerLow,
          ),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("custom_duration_minus"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Remove,
            contentDescription = stringResource(R.string.cd_decrease_time),
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = MeetingPlannerUtils.formatDurationLabel(minutes),
            style = MaterialTheme.typography.headlineMedium,
            color = colorScheme.onSurface,
            modifier = Modifier.testTag("custom_duration_value"),
          )
          Text(
            text = stringResource(R.string.planner_custom_duration_minutes, minutes),
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = {
            minutes = (minutes + 15).coerceAtMost(MeetingPlannerUtils.MAX_CUSTOM_DURATION_MINUTES)
          },
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = colorScheme.surfaceContainerLow,
          ),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("custom_duration_plus"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_increase_time),
          )
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = { onConfirm(minutes) },
        modifier = Modifier.testTag("custom_duration_save"),
      ) {
        Text(
          text = stringResource(R.string.action_save),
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

private data class Quadruple<A, B, C, D>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
)
