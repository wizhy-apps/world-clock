package `in`.wizhy.worldclock.ui.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.ui.theme.ClockZoneMonoStyle
import `in`.wizhy.worldclock.ui.theme.LocalClockColors
import `in`.wizhy.worldclock.util.CityTimeResult
import `in`.wizhy.worldclock.util.TimeZoneUtils
import `in`.wizhy.worldclock.widget.MultiCityClockWidgetReceiver
import `in`.wizhy.worldclock.widget.WorldClockWidgetReceiver
import java.time.Instant

/**
 * Dedicated Settings section showcasing live miniature previews of the Single-City and
 * Multi-City widgets with one-tap Android AppWidgetManager.requestPinAppWidget pinning.
 */
@Composable
fun WidgetPinSection(
  savedCities: List<City>,
  use24Hour: Boolean,
  currentInstant: Instant,
  onPinResult: (supportedAndRequested: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colorScheme = MaterialTheme.colorScheme
  val clockColors = LocalClockColors.current
  val haptics = LocalHapticFeedback.current

  val previewCities = remember(savedCities) {
    if (savedCities.isNotEmpty()) {
      savedCities.take(3)
    } else {
      listOf(
        City("london", "London", "United Kingdom", "GB", "Europe/London"),
        City("new_york", "New York", "United States", "US", "America/New_York"),
        City("tokyo", "Tokyo", "Japan", "JP", "Asia/Tokyo"),
      )
    }
  }
  val primaryPreviewCity = previewCities.first()
  val primaryPreviewTime = remember(primaryPreviewCity, currentInstant, use24Hour) {
    TimeZoneUtils.computeCityTime(
      timeZoneId = primaryPreviewCity.timeZoneId,
      instant = currentInstant,
      use24Hour = use24Hour,
    )
  }

  SettingsSectionCard(
    sectionTitle = stringResource(R.string.settings_section_widgets),
    modifier = modifier.testTag("settings_widgets_section"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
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
            imageVector = Icons.Rounded.Widgets,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier.size(19.dp),
          )
        }
        Text(
          text = stringResource(R.string.settings_widgets_intro),
          style = MaterialTheme.typography.bodySmall,
          color = colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
      }

      // Single-City Widget Preview + Pin Button
      WidgetPreviewRow(
        title = stringResource(R.string.widget_pin_single_title),
        description = stringResource(R.string.widget_pin_single_desc),
        buttonTestTag = "pin_single_widget_button",
        onPinClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          val ok = requestPinWidget(context, WorldClockWidgetReceiver::class.java)
          onPinResult(ok)
        },
        previewContent = {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = clockColors.localHeroStart,
            border = BorderStroke(1.dp, clockColors.localHeroBorder),
            modifier = Modifier.width(114.dp),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = primaryPreviewCity.name,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = clockColors.localHeroSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val formatted = (primaryPreviewTime as? CityTimeResult.Valid)?.fullFormattedTime ?: "12:00"
              Text(
                text = formatted,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 16.sp,
                ),
                color = clockColors.localHeroContent,
                maxLines = 1,
              )
              val dateLabel = (primaryPreviewTime as? CityTimeResult.Valid)?.dayOfWeek?.take(3) ?: "Thu"
              Text(
                text = dateLabel,
                style = ClockZoneMonoStyle.copy(fontSize = 10.sp),
                color = clockColors.localHeroSubtle.copy(alpha = 0.8f),
                maxLines = 1,
              )
            }
          }
        },
      )

      HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

      // Multi-City Widget Preview + Pin Button
      WidgetPreviewRow(
        title = stringResource(R.string.widget_pin_multi_title),
        description = stringResource(R.string.widget_pin_multi_desc),
        buttonTestTag = "pin_multi_widget_button",
        onPinClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          val ok = requestPinWidget(context, MultiCityClockWidgetReceiver::class.java)
          onPinResult(ok)
        },
        previewContent = {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
            modifier = Modifier.width(114.dp),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              previewCities.take(3).forEach { city ->
                val result = remember(city, currentInstant, use24Hour) {
                  TimeZoneUtils.computeCityTime(
                    timeZoneId = city.timeZoneId,
                    instant = currentInstant,
                    use24Hour = use24Hour,
                  )
                }
                val timeStr = (result as? CityTimeResult.Valid)?.timeDigits ?: "12:00"
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = city.name.take(7),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Text(
                    text = timeStr,
                    style = ClockZoneMonoStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        },
      )
    }
  }
}

@Composable
private fun WidgetPreviewRow(
  title: String,
  description: String,
  buttonTestTag: String,
  onPinClick: () -> Unit,
  previewContent: @Composable () -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    previewContent()
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      FilledTonalButton(
        onClick = onPinClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
          containerColor = colorScheme.primaryContainer,
          contentColor = colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag(buttonTestTag),
      ) {
        Icon(
          imageVector = Icons.Rounded.AddToHomeScreen,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.action_add_to_home_screen),
          style = MaterialTheme.typography.labelMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

private fun requestPinWidget(context: Context, receiverClass: Class<*>): Boolean {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
  val appWidgetManager = AppWidgetManager.getInstance(context) ?: return false
  if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
  val provider = ComponentName(context, receiverClass)
  return try {
    appWidgetManager.requestPinAppWidget(provider, null, null)
  } catch (_: Exception) {
    false
  }
}
