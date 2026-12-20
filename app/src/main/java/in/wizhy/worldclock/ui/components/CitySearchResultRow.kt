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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.ui.theme.ClockDigitPreviewStyle
import `in`.wizhy.worldclock.ui.theme.ClockZoneMonoStyle
import `in`.wizhy.worldclock.ui.theme.LocalClockColors
import `in`.wizhy.worldclock.util.CityTimeResult

@Composable
fun CitySearchResultRow(
  city: City,
  timeResult: CityTimeResult,
  isAlreadyAdded: Boolean,
  onSelect: () -> Unit,
  modifier: Modifier = Modifier,
  rowTestTag: String = "search_result_${city.id}",
) {
  val colorScheme = MaterialTheme.colorScheme
  val clockColors = LocalClockColors.current

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(enabled = !isAlreadyAdded, onClick = onSelect)
      .testTag(rowTestTag),
    shape = RoundedCornerShape(18.dp),
    color = if (isAlreadyAdded) colorScheme.surfaceContainerLow else colorScheme.surface,
    border = BorderStroke(
      width = 1.dp,
      color = if (isAlreadyAdded) colorScheme.outlineVariant.copy(alpha = 0.6f) else colorScheme.outlineVariant,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          modifier = Modifier.size(40.dp),
          shape = RoundedCornerShape(12.dp),
          color = colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.7f)),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = city.flagEmoji,
              fontSize = 19.sp,
            )
          }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = city.name,
            style = MaterialTheme.typography.titleMedium,
            color = if (isAlreadyAdded) colorScheme.onSurfaceVariant else colorScheme.onSurface,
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

      Spacer(modifier = Modifier.width(10.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (timeResult is CityTimeResult.Valid) {
          Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.testTag("${rowTestTag}_time"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = if (timeResult.isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                contentDescription = null,
                tint = if (timeResult.isDaytime) clockColors.dayBadgeForeground else clockColors.nightBadgeForeground,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = timeResult.fullFormattedTime,
                style = ClockDigitPreviewStyle,
                color = if (isAlreadyAdded) colorScheme.onSurfaceVariant else colorScheme.onSurface,
                maxLines = 1,
              )
            }
            Text(
              text = timeResult.offsetSummary,
              style = ClockZoneMonoStyle,
              color = colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
        }

        if (isAlreadyAdded) {
          Surface(
            shape = RoundedCornerShape(50),
            color = colorScheme.secondaryContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colorScheme.onSecondaryContainer,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = stringResource(R.string.label_already_added),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSecondaryContainer,
              )
            }
          }
        } else {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = stringResource(R.string.action_add_city),
              tint = colorScheme.onPrimaryContainer,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}
