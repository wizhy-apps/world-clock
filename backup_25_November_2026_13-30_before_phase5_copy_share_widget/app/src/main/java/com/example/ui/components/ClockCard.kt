package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.City
import com.example.data.ClockStylePreference
import com.example.ui.theme.ClockDigitLargeStyle
import com.example.ui.theme.ClockDigitPreviewStyle
import com.example.ui.theme.ClockMeridiemStyle
import com.example.ui.theme.ClockZoneMonoStyle
import com.example.ui.theme.LocalClockColors
import com.example.util.BusinessHoursEvaluation
import com.example.util.BusinessHoursStatus
import com.example.util.BusinessHoursUtils
import com.example.util.CityTimeResult
import com.example.util.RelativeDay

@Composable
fun ClockCard(
  city: City,
  timeResult: CityTimeResult,
  clockStyle: ClockStylePreference = ClockStylePreference.DIGITAL,
  use24Hour: Boolean = false,
  showSeconds: Boolean = false,
  compactAnalog: Boolean = false,
  isFavorite: Boolean = false,
  onToggleFavorite: () -> Unit = {},
  businessHours: BusinessHoursEvaluation? = null,
  onEditBusinessHours: (() -> Unit)? = null,
  isEditMode: Boolean,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onRequestRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val clockColors = LocalClockColors.current
  val ambientGlow = when (timeResult) {
    is CityTimeResult.Valid -> if (timeResult.isDaytime) clockColors.dayAmbientGlow else clockColors.nightAmbientGlow
    is CityTimeResult.Invalid -> Color.Transparent
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("clock_card_${city.id}"),
    shape = RoundedCornerShape(24.dp),
    color = colorScheme.surface,
    tonalElevation = 0.dp,
    shadowElevation = 1.dp,
    border = BorderStroke(
      width = 1.dp,
      color = if (isEditMode) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant,
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .drawBehind {
          if (ambientGlow != Color.Transparent) {
            drawRect(
              brush = Brush.radialGradient(
                colors = listOf(ambientGlow, Color.Transparent),
                center = Offset(size.width * 0.94f, size.height * 0.12f),
                radius = size.width * 0.55f,
              ),
            )
          }
        }
        .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
      // Top row: Flag emblem + City & Country | Day/Night badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(12.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.75f)),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = city.flagEmoji,
                fontSize = 20.sp,
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = city.name,
              style = MaterialTheme.typography.titleMedium,
              color = colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
              text = city.country,
              style = MaterialTheme.typography.bodySmall,
              color = colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("favorite_city_${city.id}"),
          ) {
            Icon(
              imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
              contentDescription = stringResource(
                if (isFavorite) R.string.cd_remove_favorite else R.string.cd_mark_favorite,
                city.name,
              ),
              tint = if (isFavorite) {
                clockColors.dayBadgeForeground
              } else {
                colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
              },
              modifier = Modifier.size(21.dp),
            )
          }
          if (timeResult is CityTimeResult.Valid) {
            DayNightBadge(
              isDaytime = timeResult.isDaytime,
              cityName = city.name,
              dayBg = clockColors.dayBadgeBackground,
              dayFg = clockColors.dayBadgeForeground,
              dayBorder = clockColors.dayBadgeBorder,
              nightBg = clockColors.nightBadgeBackground,
              nightFg = clockColors.nightBadgeForeground,
              nightBorder = clockColors.nightBadgeBorder,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Hero time + Local Date section
      when (timeResult) {
        is CityTimeResult.Valid -> {
          AnimatedContent(
            targetState = clockStyle,
            transitionSpec = {
              fadeIn(tween(220)) togetherWith fadeOut(tween(180))
            },
            label = "city_clock_style_${city.id}",
          ) { style ->
            when (style) {
              ClockStylePreference.DIGITAL -> {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Bottom,
                ) {
                  // Hero time digits
                  Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.testTag("clock_time_${city.id}"),
                  ) {
                    Text(
                      text = timeResult.timeDigits,
                      style = if (showSeconds) {
                        ClockDigitLargeStyle.copy(
                          fontSize = if (compactAnalog) 30.sp else 34.sp,
                          lineHeight = if (compactAnalog) 36.sp else 40.sp,
                        )
                      } else {
                        ClockDigitLargeStyle
                      },
                      color = colorScheme.onSurface,
                      maxLines = 1,
                      softWrap = false,
                    )
                    if (timeResult.amPmMarker != null) {
                      Spacer(modifier = Modifier.width(5.dp))
                      Text(
                        text = timeResult.amPmMarker,
                        style = ClockMeridiemStyle,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = if (showSeconds) 5.dp else 7.dp),
                        maxLines = 1,
                      )
                    }
                  }

                  // Local day & date
                  ClockDateColumn(
                    timeResult = timeResult,
                    modifier = Modifier.padding(start = 12.dp, bottom = 4.dp),
                  )
                }
              }

              ClockStylePreference.ANALOG -> {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  AnalogClockDial(
                    hour24 = timeResult.zonedDateTime.hour,
                    minute = timeResult.zonedDateTime.minute,
                    second = if (showSeconds) timeResult.zonedDateTime.second else null,
                    formattedTimeForAccessibility = timeResult.fullFormattedTime,
                    dialSize = if (compactAnalog) 72.dp else 86.dp,
                    modifier = Modifier.testTag("clock_analog_${city.id}"),
                  )

                  Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(start = 12.dp),
                  ) {
                    Text(
                      text = timeResult.fullFormattedTime,
                      style = ClockDigitPreviewStyle,
                      color = colorScheme.onSurface,
                      maxLines = 1,
                      modifier = Modifier.testTag("clock_time_${city.id}"),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ClockDateColumn(timeResult = timeResult)
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Bottom metadata footer strip
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = colorScheme.surfaceContainerLow,
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = timeResult.offsetSummary,
                  style = ClockZoneMonoStyle,
                  color = colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = timeResult.relativeTimeDiff,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = colorScheme.primary,
                  maxLines = 1,
                  modifier = Modifier.testTag("clock_diff_${city.id}"),
                )
              }

              if (businessHours != null) {
                HorizontalDivider(
                  modifier = Modifier.padding(horizontal = 12.dp),
                  color = colorScheme.outlineVariant.copy(alpha = 0.55f),
                )
                BusinessHoursStrip(
                  cityName = city.name,
                  cityId = city.id,
                  evaluation = businessHours,
                  use24Hour = use24Hour,
                  onClick = onEditBusinessHours,
                )
              }
            }
          }
        }

        is CityTimeResult.Invalid -> {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(colorScheme.errorContainer.copy(alpha = 0.6f))
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.ErrorOutline,
              contentDescription = null,
              tint = colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = stringResource(R.string.error_invalid_timezone),
              style = MaterialTheme.typography.bodyMedium,
              color = colorScheme.onErrorContainer,
            )
          }
        }
      }

      // Edit mode reorder & delete controls
      AnimatedVisibility(
        visible = isEditMode,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        Column {
          Spacer(modifier = Modifier.height(12.dp))
          HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.65f))
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                colors = IconButtonDefaults.iconButtonColors(
                  containerColor = colorScheme.surfaceContainer,
                  contentColor = colorScheme.onSurface,
                  disabledContainerColor = colorScheme.surfaceContainerLow,
                  disabledContentColor = colorScheme.outline,
                ),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("move_up_${city.id}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ArrowUpward,
                  contentDescription = stringResource(R.string.cd_move_city_up, city.name),
                  modifier = Modifier.size(20.dp),
                )
              }
              IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                colors = IconButtonDefaults.iconButtonColors(
                  containerColor = colorScheme.surfaceContainer,
                  contentColor = colorScheme.onSurface,
                  disabledContainerColor = colorScheme.surfaceContainerLow,
                  disabledContentColor = colorScheme.outline,
                ),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("move_down_${city.id}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ArrowDownward,
                  contentDescription = stringResource(R.string.cd_move_city_down, city.name),
                  modifier = Modifier.size(20.dp),
                )
              }
            }

            IconButton(
              onClick = onRequestRemove,
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = colorScheme.errorContainer.copy(alpha = 0.7f),
                contentColor = colorScheme.error,
              ),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("delete_city_${city.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.cd_remove_city, city.name),
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DayNightBadge(
  isDaytime: Boolean,
  cityName: String,
  dayBg: Color,
  dayFg: Color,
  dayBorder: Color,
  nightBg: Color,
  nightFg: Color,
  nightBorder: Color,
) {
  val bg = if (isDaytime) dayBg else nightBg
  val fg = if (isDaytime) dayFg else nightFg
  val border = if (isDaytime) dayBorder else nightBorder
  val label = stringResource(if (isDaytime) R.string.label_day else R.string.label_night)
  val description = stringResource(
    if (isDaytime) R.string.cd_daytime_indicator else R.string.cd_nighttime_indicator,
    cityName,
  )

  Surface(
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(0.75.dp, border),
    modifier = Modifier.semantics { contentDescription = description },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = if (isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = fg,
      )
    }
  }
}

@Composable
private fun BusinessHoursStrip(
  cityName: String,
  cityId: String,
  evaluation: BusinessHoursEvaluation,
  use24Hour: Boolean,
  onClick: (() -> Unit)?,
) {
  val colorScheme = MaterialTheme.colorScheme
  val statusLabel = when (evaluation.status) {
    BusinessHoursStatus.OPEN -> stringResource(R.string.business_status_open)
    BusinessHoursStatus.BEFORE_HOURS -> stringResource(R.string.business_status_before)
    BusinessHoursStatus.AFTER_HOURS -> stringResource(R.string.business_status_after)
    BusinessHoursStatus.WEEKEND -> stringResource(R.string.business_status_weekend)
  }
  val dotColor = when (evaluation.status) {
    BusinessHoursStatus.OPEN -> colorScheme.tertiary
    BusinessHoursStatus.WEEKEND -> colorScheme.secondary
    BusinessHoursStatus.BEFORE_HOURS,
    BusinessHoursStatus.AFTER_HOURS,
    -> colorScheme.outline
  }
  val labelColor = when (evaluation.status) {
    BusinessHoursStatus.OPEN -> colorScheme.tertiary
    BusinessHoursStatus.WEEKEND -> colorScheme.secondary
    BusinessHoursStatus.BEFORE_HOURS,
    BusinessHoursStatus.AFTER_HOURS,
    -> colorScheme.onSurfaceVariant
  }
  val scheduleSummary = BusinessHoursUtils.formatScheduleSummary(
    schedule = evaluation.schedule,
    use24Hour = use24Hour,
  )
  val editCd = stringResource(R.string.cd_edit_business_hours, cityName)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .then(
        if (onClick != null) {
          Modifier.clickable(onClickLabel = editCd, onClick = onClick)
        } else {
          Modifier
        },
      )
      .padding(horizontal = 12.dp, vertical = 7.dp)
      .testTag("business_hours_$cityId"),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(7.dp)
          .clip(CircleShape)
          .background(dotColor),
      )
      Text(
        text = statusLabel,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = labelColor,
        maxLines = 1,
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Text(
        text = scheduleSummary,
        style = MaterialTheme.typography.labelSmall,
        color = colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (onClick != null) {
        Icon(
          imageVector = Icons.Rounded.Tune,
          contentDescription = null,
          tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
          modifier = Modifier.size(13.dp),
        )
      }
    }
  }
}

@Composable
private fun ClockDateColumn(
  timeResult: CityTimeResult.Valid,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val dayTag = when (timeResult.relativeDay) {
    RelativeDay.TOMORROW -> stringResource(R.string.label_tomorrow)
    RelativeDay.YESTERDAY -> stringResource(R.string.label_yesterday)
    RelativeDay.TODAY -> stringResource(R.string.label_today)
  }
  val isDifferentDay = timeResult.relativeDay != RelativeDay.TODAY

  Column(
    horizontalAlignment = Alignment.End,
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isDifferentDay) colorScheme.primaryContainer else colorScheme.surfaceContainer,
      ) {
        Text(
          text = dayTag,
          style = MaterialTheme.typography.labelSmall,
          color = if (isDifferentDay) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
      Text(
        text = timeResult.dayOfWeek,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = colorScheme.onSurface,
        maxLines = 1,
      )
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = timeResult.formattedDate,
      style = MaterialTheme.typography.bodySmall,
      color = colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}
