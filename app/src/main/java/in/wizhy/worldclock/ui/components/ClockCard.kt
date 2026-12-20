package `in`.wizhy.worldclock.ui.components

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
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.data.ClockStylePreference
import `in`.wizhy.worldclock.ui.theme.ClockDigitLargeStyle
import `in`.wizhy.worldclock.ui.theme.ClockDigitPreviewStyle
import `in`.wizhy.worldclock.ui.theme.ClockMeridiemStyle
import `in`.wizhy.worldclock.ui.theme.ClockZoneMonoStyle
import `in`.wizhy.worldclock.ui.theme.LocalClockColors
import `in`.wizhy.worldclock.util.BusinessHoursEvaluation
import `in`.wizhy.worldclock.util.BusinessHoursStatus
import `in`.wizhy.worldclock.util.BusinessHoursUtils
import `in`.wizhy.worldclock.util.CityTimeResult
import `in`.wizhy.worldclock.util.RelativeDay

@Composable
fun ClockCard(
  city: City,
  timeResult: CityTimeResult,
  clockStyle: ClockStylePreference = ClockStylePreference.DIGITAL,
  use24Hour: Boolean = false,
  showSeconds: Boolean = false,
  compactAnalog: Boolean = false,
  compactMode: Boolean = false,
  isFavorite: Boolean = false,
  nickname: String? = null,
  onToggleFavorite: () -> Unit = {},
  onEditNickname: (() -> Unit)? = null,
  businessHours: BusinessHoursEvaluation? = null,
  onEditBusinessHours: (() -> Unit)? = null,
  onCopyTime: (() -> Unit)? = null,
  onShareTime: (() -> Unit)? = null,
  isEditMode: Boolean,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onRequestRemove: () -> Unit,
  dragHandleModifier: Modifier = Modifier,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val clockColors = LocalClockColors.current
  val haptics = LocalHapticFeedback.current
  var menuExpanded by remember { mutableStateOf(false) }
  val solarVisuals = when (timeResult) {
    is CityTimeResult.Valid -> resolveSolarPhaseVisuals(timeResult.localHour, clockColors)
    is CityTimeResult.Invalid -> null
  }
  val ambientGlow = solarVisuals?.ambientGlow ?: Color.Transparent

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("clock_card_${city.id}"),
    shape = RoundedCornerShape(if (compactMode) 18.dp else 24.dp),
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
                center = Offset(size.width * 0.94f, size.height * 0.14f),
                radius = size.width * 0.58f,
              ),
            )
          }
        }
        .padding(
          horizontal = if (compactMode) 14.dp else 20.dp,
          vertical = if (compactMode) 12.dp else 18.dp,
        ),
    ) {
      if (compactMode) {
        CompactClockContent(
          city = city,
          timeResult = timeResult,
          clockStyle = clockStyle,
          showSeconds = showSeconds,
          isFavorite = isFavorite,
          nickname = nickname,
          solarVisuals = solarVisuals,
          businessHours = businessHours,
          menuExpanded = menuExpanded,
          onOpenMenu = { menuExpanded = true },
          onDismissMenu = { menuExpanded = false },
          onToggleFavorite = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onToggleFavorite()
          },
          onEditNickname = onEditNickname,
          onEditBusinessHours = onEditBusinessHours,
          onCopyTime = onCopyTime,
          onShareTime = onShareTime,
          onRequestRemove = onRequestRemove,
        )
      } else {
        // Top row: Flag emblem + City & Country (+ Nickname) | 4-Phase Solar badge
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
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = city.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                if (!nickname.isNullOrBlank()) {
                  CityNicknameBadge(
                    cityId = city.id,
                    nickname = nickname,
                    onClick = onEditNickname,
                  )
                }
              }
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
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleFavorite()
              },
              modifier = Modifier
                .size(36.dp)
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
                modifier = Modifier.size(20.dp),
              )
            }
            if (timeResult is CityTimeResult.Valid) {
              SolarPhaseBadge(
                hour24 = timeResult.localHour,
                cityName = city.name,
              )
            }
            Box {
              IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier
                  .size(36.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("clock_menu_${city.id}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.MoreVert,
                  contentDescription = stringResource(R.string.cd_city_more_options, city.name),
                  tint = colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }
              ClockCardOverflowMenu(
                city = city,
                timeResult = timeResult,
                expanded = menuExpanded,
                onDismiss = { menuExpanded = false },
                isFavorite = isFavorite,
                hasNickname = !nickname.isNullOrBlank(),
                onCopyTime = onCopyTime,
                onShareTime = onShareTime,
                onToggleFavorite = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onToggleFavorite()
                },
                onEditNickname = onEditNickname,
                onEditBusinessHours = onEditBusinessHours,
                onRequestRemove = onRequestRemove,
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
                    AnimatedClockDigits(
                      digits = timeResult.timeDigits,
                      style = if (showSeconds) {
                        ClockDigitLargeStyle.copy(
                          fontSize = if (compactAnalog) 30.sp else 34.sp,
                          lineHeight = if (compactAnalog) 36.sp else 40.sp,
                        )
                      } else {
                        ClockDigitLargeStyle
                      },
                      color = colorScheme.onSurface,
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

          Spacer(modifier = Modifier.height(10.dp))

          // Subtle 24-hour atmospheric daylight progress bar
          DaylightProgressBar(
            hour24 = timeResult.zonedDateTime.hour,
            minute = timeResult.zonedDateTime.minute,
            cityName = city.name,
            modifier = Modifier.testTag("daylight_bar_${city.id}"),
          )

          Spacer(modifier = Modifier.height(10.dp))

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
      }

      // Edit mode drag handle + reorder & delete controls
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
              DragReorderHandle(
                cityId = city.id,
                cityName = city.name,
                modifier = dragHandleModifier,
              )
              IconButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onMoveUp()
                },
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
private fun CompactClockContent(
  city: City,
  timeResult: CityTimeResult,
  clockStyle: ClockStylePreference,
  showSeconds: Boolean,
  isFavorite: Boolean,
  nickname: String?,
  solarVisuals: SolarPhaseVisuals?,
  businessHours: BusinessHoursEvaluation?,
  menuExpanded: Boolean,
  onOpenMenu: () -> Unit,
  onDismissMenu: () -> Unit,
  onToggleFavorite: () -> Unit,
  onEditNickname: (() -> Unit)?,
  onEditBusinessHours: (() -> Unit)?,
  onCopyTime: (() -> Unit)?,
  onShareTime: (() -> Unit)?,
  onRequestRemove: () -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val clockColors = LocalClockColors.current

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("compact_clock_row_${city.id}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = city.flagEmoji,
        fontSize = 18.sp,
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Text(
            text = city.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (!nickname.isNullOrBlank()) {
            CityNicknameBadge(
              cityId = city.id,
              nickname = nickname,
              onClick = onEditNickname,
            )
          }
        }
        if (timeResult is CityTimeResult.Valid) {
          val dayTag = when (timeResult.relativeDay) {
            RelativeDay.TOMORROW -> stringResource(R.string.label_tomorrow)
            RelativeDay.YESTERDAY -> stringResource(R.string.label_yesterday)
            RelativeDay.TODAY -> stringResource(R.string.label_today)
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (solarVisuals != null) {
              Icon(
                imageVector = solarVisuals.icon,
                contentDescription = null,
                tint = solarVisuals.badgeForeground,
                modifier = Modifier.size(12.dp),
              )
            }
            Text(
              text = "$dayTag • ${timeResult.relativeTimeDiff}",
              style = MaterialTheme.typography.labelSmall,
              color = colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("clock_diff_${city.id}"),
            )
            if (businessHours != null) {
              val dotColor = when (businessHours.status) {
                BusinessHoursStatus.OPEN -> colorScheme.tertiary
                BusinessHoursStatus.WEEKEND -> colorScheme.secondary
                BusinessHoursStatus.BEFORE_HOURS,
                BusinessHoursStatus.AFTER_HOURS,
                -> colorScheme.outline
              }
              Box(
                modifier = Modifier
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(dotColor),
              )
            }
          }
        }
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      if (timeResult is CityTimeResult.Valid) {
        if (clockStyle == ClockStylePreference.ANALOG) {
          AnalogClockDial(
            hour24 = timeResult.zonedDateTime.hour,
            minute = timeResult.zonedDateTime.minute,
            second = if (showSeconds) timeResult.zonedDateTime.second else null,
            formattedTimeForAccessibility = timeResult.fullFormattedTime,
            dialSize = 40.dp,
            modifier = Modifier
              .padding(end = 4.dp)
              .testTag("clock_analog_${city.id}"),
          )
        } else {
          Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
              .padding(end = 2.dp)
              .testTag("clock_time_${city.id}"),
          ) {
            AnimatedClockDigits(
              digits = timeResult.timeDigits,
              style = ClockDigitPreviewStyle.copy(
                fontSize = if (showSeconds) 17.sp else 20.sp,
              ),
              color = colorScheme.onSurface,
            )
            if (timeResult.amPmMarker != null) {
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = timeResult.amPmMarker,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp),
              )
            }
          }
        }
      }
      IconButton(
        onClick = onToggleFavorite,
        modifier = Modifier
          .size(34.dp)
          .minimumInteractiveComponentSize()
          .testTag("favorite_city_${city.id}"),
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
          contentDescription = stringResource(
            if (isFavorite) R.string.cd_remove_favorite else R.string.cd_mark_favorite,
            city.name,
          ),
          tint = if (isFavorite) clockColors.dayBadgeForeground else colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
          modifier = Modifier.size(18.dp),
        )
      }
      Box {
        IconButton(
          onClick = onOpenMenu,
          modifier = Modifier
            .size(34.dp)
            .minimumInteractiveComponentSize()
            .testTag("clock_menu_${city.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.cd_city_more_options, city.name),
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        ClockCardOverflowMenu(
          city = city,
          timeResult = timeResult,
          expanded = menuExpanded,
          onDismiss = onDismissMenu,
          isFavorite = isFavorite,
          hasNickname = !nickname.isNullOrBlank(),
          onCopyTime = onCopyTime,
          onShareTime = onShareTime,
          onToggleFavorite = onToggleFavorite,
          onEditNickname = onEditNickname,
          onEditBusinessHours = onEditBusinessHours,
          onRequestRemove = onRequestRemove,
        )
      }
    }
  }
}

@Composable
private fun ClockCardOverflowMenu(
  city: City,
  timeResult: CityTimeResult,
  expanded: Boolean,
  onDismiss: () -> Unit,
  isFavorite: Boolean,
  hasNickname: Boolean,
  onCopyTime: (() -> Unit)?,
  onShareTime: (() -> Unit)?,
  onToggleFavorite: () -> Unit,
  onEditNickname: (() -> Unit)?,
  onEditBusinessHours: (() -> Unit)?,
  onRequestRemove: () -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  DropdownMenu(
    expanded = expanded,
    onDismissRequest = onDismiss,
    containerColor = colorScheme.surface,
    modifier = Modifier.testTag("clock_menu_popup_${city.id}"),
  ) {
    if (onCopyTime != null && timeResult is CityTimeResult.Valid) {
      DropdownMenuItem(
        text = { Text(text = stringResource(R.string.action_copy_time)) },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        },
        onClick = {
          onDismiss()
          onCopyTime()
        },
        modifier = Modifier.testTag("clock_menu_copy_${city.id}"),
      )
    }
    if (onShareTime != null && timeResult is CityTimeResult.Valid) {
      DropdownMenuItem(
        text = { Text(text = stringResource(R.string.action_share_time)) },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        },
        onClick = {
          onDismiss()
          onShareTime()
        },
        modifier = Modifier.testTag("clock_menu_share_${city.id}"),
      )
    }
    if (onEditNickname != null) {
      DropdownMenuItem(
        text = {
          Text(
            text = stringResource(
              if (hasNickname) R.string.action_edit_label else R.string.action_add_label,
            ),
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Label,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        },
        onClick = {
          onDismiss()
          onEditNickname()
        },
        modifier = Modifier.testTag("clock_menu_nickname_${city.id}"),
      )
    }
    DropdownMenuItem(
      text = {
        Text(
          text = stringResource(
            if (isFavorite) R.string.action_remove_favorite else R.string.action_mark_favorite,
          ),
        )
      },
      leadingIcon = {
        Icon(
          imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      },
      onClick = {
        onDismiss()
        onToggleFavorite()
      },
      modifier = Modifier.testTag("clock_menu_favorite_${city.id}"),
    )
    if (onEditBusinessHours != null) {
      DropdownMenuItem(
        text = { Text(text = stringResource(R.string.action_business_hours)) },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        },
        onClick = {
          onDismiss()
          onEditBusinessHours()
        },
        modifier = Modifier.testTag("clock_menu_business_hours_${city.id}"),
      )
    }
    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))
    DropdownMenuItem(
      text = {
        Text(
          text = stringResource(R.string.action_remove_city),
          color = colorScheme.error,
        )
      },
      leadingIcon = {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = null,
          tint = colorScheme.error,
          modifier = Modifier.size(18.dp),
        )
      },
      onClick = {
        onDismiss()
        onRequestRemove()
      },
      modifier = Modifier.testTag("clock_menu_remove_${city.id}"),
    )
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
