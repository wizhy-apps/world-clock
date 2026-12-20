package `in`.wizhy.worldclock.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.ui.theme.ClockExtendedColors
import `in`.wizhy.worldclock.ui.theme.LocalClockColors
import `in`.wizhy.worldclock.util.SolarPhase
import `in`.wizhy.worldclock.util.SolarUtils

data class SolarPhaseVisuals(
  val phase: SolarPhase,
  val labelRes: Int,
  val contentDescRes: Int,
  val icon: ImageVector,
  val badgeBackground: Color,
  val badgeForeground: Color,
  val badgeBorder: Color,
  val ambientGlow: Color,
)

fun resolveSolarPhaseVisuals(
  hour24: Int,
  clockColors: ClockExtendedColors,
): SolarPhaseVisuals {
  return when (SolarUtils.solarPhaseForHour(hour24)) {
    SolarPhase.DAWN -> SolarPhaseVisuals(
      phase = SolarPhase.DAWN,
      labelRes = R.string.label_dawn,
      contentDescRes = R.string.cd_dawn_indicator,
      icon = Icons.Rounded.WbTwilight,
      badgeBackground = clockColors.dawnBadgeBackground,
      badgeForeground = clockColors.dawnBadgeForeground,
      badgeBorder = clockColors.dawnBadgeBorder,
      ambientGlow = clockColors.dawnAmbientGlow,
    )

    SolarPhase.DAY -> SolarPhaseVisuals(
      phase = SolarPhase.DAY,
      labelRes = R.string.label_day,
      contentDescRes = R.string.cd_daytime_indicator,
      icon = Icons.Rounded.WbSunny,
      badgeBackground = clockColors.dayBadgeBackground,
      badgeForeground = clockColors.dayBadgeForeground,
      badgeBorder = clockColors.dayBadgeBorder,
      ambientGlow = clockColors.dayAmbientGlow,
    )

    SolarPhase.DUSK -> SolarPhaseVisuals(
      phase = SolarPhase.DUSK,
      labelRes = R.string.label_dusk,
      contentDescRes = R.string.cd_dusk_indicator,
      icon = Icons.Rounded.WbTwilight,
      badgeBackground = clockColors.duskBadgeBackground,
      badgeForeground = clockColors.duskBadgeForeground,
      badgeBorder = clockColors.duskBadgeBorder,
      ambientGlow = clockColors.duskAmbientGlow,
    )

    SolarPhase.NIGHT -> SolarPhaseVisuals(
      phase = SolarPhase.NIGHT,
      labelRes = R.string.label_night,
      contentDescRes = R.string.cd_nighttime_indicator,
      icon = Icons.Rounded.NightsStay,
      badgeBackground = clockColors.nightBadgeBackground,
      badgeForeground = clockColors.nightBadgeForeground,
      badgeBorder = clockColors.nightBadgeBorder,
      ambientGlow = clockColors.nightAmbientGlow,
    )
  }
}

@Composable
fun SolarPhaseBadge(
  hour24: Int,
  cityName: String,
  modifier: Modifier = Modifier,
) {
  val clockColors = LocalClockColors.current
  val visuals = resolveSolarPhaseVisuals(hour24, clockColors)
  val label = stringResource(visuals.labelRes)
  val description = stringResource(visuals.contentDescRes, cityName)

  Surface(
    shape = RoundedCornerShape(50),
    color = visuals.badgeBackground,
    border = BorderStroke(0.75.dp, visuals.badgeBorder),
    modifier = modifier.semantics { contentDescription = description },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = visuals.icon,
        contentDescription = null,
        tint = visuals.badgeForeground,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = visuals.badgeForeground,
        maxLines = 1,
      )
    }
  }
}

/**
 * Subtle 24-hour atmospheric daylight progress bar (Night -> Dawn -> Day -> Dusk -> Night)
 * with 6h / 12h / 18h reference markers and a glowing sun/moon position dot.
 */
@Composable
fun DaylightProgressBar(
  hour24: Int,
  minute: Int,
  cityName: String,
  modifier: Modifier = Modifier,
) {
  val clockColors = LocalClockColors.current
  val colorScheme = MaterialTheme.colorScheme
  val fraction = SolarUtils.dayProgressFraction(hour24, minute)
  val visuals = resolveSolarPhaseVisuals(hour24, clockColors)
  val cd = stringResource(R.string.cd_daylight_progress, cityName)

  val nightStop = clockColors.nightBadgeForeground.copy(alpha = 0.45f)
  val dawnStop = clockColors.dawnBadgeForeground.copy(alpha = 0.72f)
  val dayStop = clockColors.dayBadgeForeground.copy(alpha = 0.80f)
  val duskStop = clockColors.duskBadgeForeground.copy(alpha = 0.75f)
  val markerColor = visuals.badgeForeground
  val markerHalo = visuals.badgeBackground
  val tickColor = colorScheme.onSurface.copy(alpha = 0.20f)

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(14.dp)
      .semantics { contentDescription = cd },
  ) {
    val trackHeight = 4.dp.toPx()
    val centerY = size.height / 2f
    val top = centerY - trackHeight / 2f
    val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

    // 24h atmospheric sky spectrum track
    drawRoundRect(
      brush = Brush.horizontalGradient(
        colorStops = arrayOf(
          0.00f to nightStop,
          0.20f to nightStop,
          0.27f to dawnStop,
          0.38f to dayStop,
          0.66f to dayStop,
          0.77f to duskStop,
          0.86f to nightStop,
          1.00f to nightStop,
        ),
      ),
      topLeft = Offset(0f, top),
      size = Size(size.width, trackHeight),
      cornerRadius = corner,
    )

    // Subtle 06:00, 12:00, 18:00 tick dots
    listOf(0.25f, 0.50f, 0.75f).forEach { stop ->
      val x = size.width * stop
      drawCircle(
        color = tickColor,
        radius = 1.1.dp.toPx(),
        center = Offset(x, centerY),
      )
    }

    // Current solar position dot
    val dotX = (size.width * fraction).coerceIn(5.dp.toPx(), size.width - 5.dp.toPx())
    drawCircle(
      color = markerHalo,
      radius = 5.5.dp.toPx(),
      center = Offset(dotX, centerY),
    )
    drawCircle(
      color = markerColor,
      radius = 3.5.dp.toPx(),
      center = Offset(dotX, centerY),
    )
  }
}

@Composable
fun CityNicknameBadge(
  cityId: String,
  nickname: String,
  onClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = colorScheme.secondaryContainer,
    border = BorderStroke(0.5.dp, colorScheme.outlineVariant),
    modifier = modifier
      .clip(RoundedCornerShape(6.dp))
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .testTag("city_nickname_$cityId"),
  ) {
    Text(
      text = nickname,
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
      ),
      color = colorScheme.onSecondaryContainer,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
fun DragReorderHandle(
  cityId: String,
  cityName: String,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val cd = stringResource(R.string.cd_drag_to_reorder, cityName)
  Box(
    modifier = modifier
      .size(38.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(colorScheme.surfaceContainer)
      .semantics { contentDescription = cd }
      .testTag("drag_handle_$cityId"),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.Rounded.DragHandle,
      contentDescription = null,
      tint = colorScheme.onSurfaceVariant,
      modifier = Modifier.size(20.dp),
    )
  }
}
