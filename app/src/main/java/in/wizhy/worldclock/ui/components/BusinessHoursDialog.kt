package `in`.wizhy.worldclock.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.ui.theme.ClockZoneMonoStyle
import `in`.wizhy.worldclock.util.BusinessHoursSchedule
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.time.DayOfWeek
import java.time.LocalTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BusinessHoursDialog(
  title: String,
  initialSchedule: BusinessHoursSchedule,
  use24Hour: Boolean,
  showResetToDefault: Boolean = false,
  onResetToDefault: (() -> Unit)? = null,
  onDismiss: () -> Unit,
  onConfirm: (BusinessHoursSchedule) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  var startTotalMinutes by remember(initialSchedule) {
    mutableIntStateOf(initialSchedule.startHour * 60 + initialSchedule.startMinute)
  }
  var endTotalMinutes by remember(initialSchedule) {
    mutableIntStateOf(initialSchedule.endHour * 60 + initialSchedule.endMinute)
  }
  var workingDays by remember(initialSchedule) {
    mutableStateOf(initialSchedule.workingDays)
  }

  val startTime = LocalTime.of(startTotalMinutes / 60, startTotalMinutes % 60)
  val endTime = LocalTime.of(endTotalMinutes / 60, endTotalMinutes % 60)
  val isOvernight = endTime.isBefore(startTime)

  val chipColors = FilterChipDefaults.filterChipColors(
    containerColor = colorScheme.surfaceContainerLow,
    labelColor = colorScheme.onSurfaceVariant,
    selectedContainerColor = colorScheme.primaryContainer,
    selectedLabelColor = colorScheme.onPrimaryContainer,
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("business_hours_dialog"),
    shape = RoundedCornerShape(24.dp),
    containerColor = colorScheme.surface,
    icon = {
      Icon(
        imageVector = Icons.Rounded.WorkOutline,
        contentDescription = null,
        tint = colorScheme.primary,
      )
    },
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
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TimeStepperRow(
          label = stringResource(R.string.business_hours_start_label),
          timeText = TimeZoneUtils.formatLocalTime(startTime, use24Hour),
          onDecrease = { startTotalMinutes = shiftMinutes(startTotalMinutes, -30) },
          onIncrease = { startTotalMinutes = shiftMinutes(startTotalMinutes, 30) },
          decreaseTestTag = "bh_start_minus",
          increaseTestTag = "bh_start_plus",
          valueTestTag = "bh_start_value",
        )

        TimeStepperRow(
          label = stringResource(R.string.business_hours_end_label),
          timeText = TimeZoneUtils.formatLocalTime(endTime, use24Hour),
          onDecrease = { endTotalMinutes = shiftMinutes(endTotalMinutes, -30) },
          onIncrease = { endTotalMinutes = shiftMinutes(endTotalMinutes, 30) },
          decreaseTestTag = "bh_end_minus",
          increaseTestTag = "bh_end_plus",
          valueTestTag = "bh_end_value",
        )

        if (isOvernight) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = colorScheme.primaryContainer.copy(alpha = 0.65f),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.NightsStay,
                contentDescription = null,
                tint = colorScheme.onPrimaryContainer,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = stringResource(R.string.business_hours_overnight_hint),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onPrimaryContainer,
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.business_hours_working_days_label),
              style = MaterialTheme.typography.labelLarge,
              color = colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              TextButton(
                onClick = { workingDays = BusinessHoursSchedule.MON_TO_FRI },
                modifier = Modifier.testTag("bh_preset_mon_fri"),
              ) {
                Text(
                  text = stringResource(R.string.business_hours_preset_mon_fri),
                  style = MaterialTheme.typography.labelSmall,
                )
              }
              TextButton(
                onClick = { workingDays = BusinessHoursSchedule.SUN_TO_THU },
                modifier = Modifier.testTag("bh_preset_sun_thu"),
              ) {
                Text(
                  text = stringResource(R.string.business_hours_preset_sun_thu),
                  style = MaterialTheme.typography.labelSmall,
                )
              }
            }
          }

          val orderedDays = listOf(
            DayOfWeek.MONDAY to "Mon",
            DayOfWeek.TUESDAY to "Tue",
            DayOfWeek.WEDNESDAY to "Wed",
            DayOfWeek.THURSDAY to "Thu",
            DayOfWeek.FRIDAY to "Fri",
            DayOfWeek.SATURDAY to "Sat",
            DayOfWeek.SUNDAY to "Sun",
          )

          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            orderedDays.forEach { (day, label) ->
              val selected = workingDays.contains(day)
              FilterChip(
                selected = selected,
                onClick = {
                  workingDays = if (selected) workingDays - day else workingDays + day
                },
                label = {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                shape = RoundedCornerShape(10.dp),
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = colorScheme.outlineVariant,
                  selectedBorderColor = colorScheme.primary.copy(alpha = 0.4f),
                ),
                modifier = Modifier.testTag("bh_day_${day.name.lowercase()}"),
              )
            }
          }
        }

        if (showResetToDefault && onResetToDefault != null) {
          Spacer(modifier = Modifier.height(2.dp))
          TextButton(
            onClick = onResetToDefault,
            modifier = Modifier.testTag("bh_reset_default_button"),
          ) {
            Text(
              text = stringResource(R.string.action_use_default),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          onConfirm(
            BusinessHoursSchedule(
              startHour = startTotalMinutes / 60,
              startMinute = startTotalMinutes % 60,
              endHour = endTotalMinutes / 60,
              endMinute = endTotalMinutes % 60,
              workingDays = workingDays,
            ),
          )
        },
        modifier = Modifier.testTag("bh_save_button"),
      ) {
        Text(
          text = stringResource(R.string.action_save),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("bh_cancel_button"),
      ) {
        Text(
          text = stringResource(R.string.action_cancel),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
  )
}

@Composable
private fun TimeStepperRow(
  label: String,
  timeText: String,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
  decreaseTestTag: String,
  increaseTestTag: String,
  valueTestTag: String,
) {
  val colorScheme = MaterialTheme.colorScheme
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.75f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = colorScheme.onSurfaceVariant,
        )
        Text(
          text = timeText,
          style = ClockZoneMonoStyle.copy(color = colorScheme.onSurface),
          modifier = Modifier.testTag(valueTestTag),
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onDecrease,
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = colorScheme.surface,
            contentColor = colorScheme.onSurface,
          ),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(decreaseTestTag),
        ) {
          Icon(
            imageVector = Icons.Rounded.Remove,
            contentDescription = stringResource(R.string.cd_decrease_time),
            modifier = Modifier.size(18.dp),
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(
          onClick = onIncrease,
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = colorScheme.surface,
            contentColor = colorScheme.onSurface,
          ),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(increaseTestTag),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_increase_time),
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

private fun shiftMinutes(currentMinutes: Int, delta: Int): Int {
  val total = (currentMinutes + delta) % (24 * 60)
  return if (total < 0) total + 24 * 60 else total
}
