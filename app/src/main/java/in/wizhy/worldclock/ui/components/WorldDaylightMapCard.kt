package `in`.wizhy.worldclock.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.ui.theme.LocalClockColors
import `in`.wizhy.worldclock.util.GeoPoint
import `in`.wizhy.worldclock.util.SolarState
import `in`.wizhy.worldclock.util.SolarUtils
import java.time.Instant

/**
 * Lightweight, 100% offline vector Canvas banner displaying real-time global sunlight/night
 * regions (solar terminator), subsolar sun position, and pinned markers for saved cities.
 */
@Composable
fun WorldDaylightMapCard(
  instant: Instant,
  savedCities: List<City>,
  favoriteCityIds: Set<String>,
  referenceCityId: String?,
  expanded: Boolean,
  onToggleExpanded: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val clockColors = LocalClockColors.current
  val haptics = LocalHapticFeedback.current

  val solarState = remember(instant) { SolarUtils.computeSolarState(instant) }
  val cityPins = remember(savedCities, instant) {
    savedCities.map { city ->
      city to SolarUtils.resolveCityCoordinates(city, instant)
    }
  }
  val mapCd = stringResource(R.string.cd_world_daylight_map)
  val toggleCd = stringResource(R.string.cd_toggle_daylight_map)

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("world_daylight_map_card"),
    shape = RoundedCornerShape(22.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outlineVariant),
    shadowElevation = 1.dp,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Compact interactive header strip
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClickLabel = toggleCd) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onToggleExpanded()
          }
          .padding(horizontal = 14.dp, vertical = 10.dp)
          .testTag("daylight_map_toggle"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(26.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Public,
              contentDescription = null,
              tint = colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = stringResource(R.string.daylight_map_title),
            style = MaterialTheme.typography.titleSmall,
            color = colorScheme.onSurface,
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = clockColors.dayBadgeBackground,
            border = BorderStroke(0.5.dp, clockColors.dayBadgeBorder),
          ) {
            Text(
              text = stringResource(R.string.daylight_map_live_badge),
              style = MaterialTheme.typography.labelSmall,
              color = clockColors.dayBadgeForeground,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (savedCities.isNotEmpty()) {
            Text(
              text = stringResource(R.string.daylight_map_cities_pinned, savedCities.size),
              style = MaterialTheme.typography.labelSmall,
              color = colorScheme.onSurfaceVariant,
            )
          }
          Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = toggleCd,
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      AnimatedVisibility(
        visible = expanded,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  clockColors.localHeroStart,
                  clockColors.localHeroEnd,
                ),
              ),
            )
            .semantics { contentDescription = mapCd }
            .testTag("world_daylight_map_canvas"),
        ) {
          val oceanGlow = Color(0x16FDECDD)
          val landFill = Color(0x3AFDECDD)
          val landStroke = Color(0x66FDECDD)
          val gridLine = Color(0x22FDECDD)
          val nightShade = Color(0x9E071820)
          val twilightEdge = Color(0xCCF4A64A)
          val sunColor = Color(0xFFF4A64A)
          val favPinColor = Color(0xFFF6B76A)
          val refPinColor = Color(0xFF5EEAD4)
          val cityPinColor = Color(0xFFFDECDD)

          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(116.dp),
          ) {
            drawMeridianGrid(gridLine)
            drawSimplifiedContinents(landFill, landStroke)
            drawSolarTerminatorAndNight(
              solarState = solarState,
              nightShade = nightShade,
              twilightEdge = twilightEdge,
              sunColor = sunColor,
              oceanGlow = oceanGlow,
            )

            // Draw pinned city markers
            cityPins.forEach { (city, point) ->
              val pos = geoToOffset(point.latitude, point.longitude, size.width, size.height)
              val isFavorite = favoriteCityIds.contains(city.id)
              val isReference = city.id == referenceCityId
              val coreColor = when {
                isReference -> refPinColor
                isFavorite -> favPinColor
                else -> cityPinColor
              }
              drawCircle(
                color = coreColor.copy(alpha = 0.28f),
                radius = if (isReference || isFavorite) 7.5.dp.toPx() else 5.5.dp.toPx(),
                center = pos,
              )
              if (isReference) {
                drawCircle(
                  color = Color.White,
                  radius = 5.dp.toPx(),
                  center = pos,
                  style = Stroke(width = 1.2.dp.toPx()),
                )
              }
              drawCircle(
                color = coreColor,
                radius = if (isFavorite || isReference) 3.2.dp.toPx() else 2.5.dp.toPx(),
                center = pos,
              )
            }
          }
        }
      }
    }
  }
}

private fun geoToOffset(latDeg: Double, lonDeg: Double, width: Float, height: Float): Offset {
  val x = ((lonDeg + 180.0) / 360.0).toFloat().coerceIn(0f, 1f) * width
  // Clamp latitudes to [-72, +78] so populated continents fill the compact banner cleanly
  val y = ((78.0 - latDeg.coerceIn(-68.0, 78.0)) / 146.0).toFloat().coerceIn(0f, 1f) * height
  return Offset(x, y)
}

private fun DrawScope.drawMeridianGrid(gridColor: Color) {
  val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f)
  // Equator
  val eqY = geoToOffset(0.0, 0.0, size.width, size.height).y
  drawLine(
    color = gridColor.copy(alpha = gridColor.alpha * 1.6f),
    start = Offset(0f, eqY),
    end = Offset(size.width, eqY),
    strokeWidth = 0.8.dp.toPx(),
    pathEffect = dash,
  )
  // Prime meridian and +/- 90 deg meridians
  listOf(-90.0, 0.0, 90.0).forEach { lon ->
    val x = geoToOffset(0.0, lon, size.width, size.height).x
    drawLine(
      color = gridColor,
      start = Offset(x, 0f),
      end = Offset(x, size.height),
      strokeWidth = 0.75.dp.toPx(),
    )
  }
}

private fun DrawScope.drawSimplifiedContinents(fill: Color, stroke: Color) {
  CONTINENT_POLYGONS.forEach { polygon ->
    val path = Path()
    polygon.forEachIndexed { idx, (lat, lon) ->
      val pt = geoToOffset(lat, lon, size.width, size.height)
      if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    path.close()
    drawPath(path = path, color = fill)
    drawPath(path = path, color = stroke, style = Stroke(width = 0.8.dp.toPx()))
  }
}

private fun DrawScope.drawSolarTerminatorAndNight(
  solarState: SolarState,
  nightShade: Color,
  twilightEdge: Color,
  sunColor: Color,
  oceanGlow: Color,
) {
  val steps = 72
  val curvePath = Path()
  val nightPath = Path()
  val northIsNight = solarState.declinationDeg < 0.0
  val poleY = if (northIsNight) 0f else size.height

  for (i in 0..steps) {
    val lon = -180.0 + (360.0 * i / steps)
    val lat = SolarUtils.terminatorLatitudeDeg(lon, solarState)
    val pt = geoToOffset(lat, lon, size.width, size.height)
    if (i == 0) {
      curvePath.moveTo(pt.x, pt.y)
      nightPath.moveTo(0f, poleY)
      nightPath.lineTo(pt.x, pt.y)
    } else {
      curvePath.lineTo(pt.x, pt.y)
      nightPath.lineTo(pt.x, pt.y)
    }
  }
  nightPath.lineTo(size.width, poleY)
  nightPath.close()

  // Warm sunlit radial glow around subsolar point
  val sunPos = geoToOffset(
    solarState.subsolarLatitudeDeg,
    solarState.subsolarLongitudeDeg,
    size.width,
    size.height,
  )
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(sunColor.copy(alpha = 0.24f), oceanGlow, Color.Transparent),
      center = sunPos,
      radius = size.width * 0.28f,
    ),
    radius = size.width * 0.28f,
    center = sunPos,
  )

  // Night hemisphere overlay + twilight terminator stroke
  drawPath(path = nightPath, color = nightShade)
  drawPath(
    path = curvePath,
    color = twilightEdge,
    style = Stroke(width = 1.5.dp.toPx()),
  )

  // Crisp subsolar sun dot
  drawCircle(
    color = sunColor.copy(alpha = 0.35f),
    radius = 6.5.dp.toPx(),
    center = sunPos,
  )
  drawCircle(
    color = sunColor,
    radius = 3.dp.toPx(),
    center = sunPos,
  )
}

/**
 * Clean, lightweight stylized world landmass polygons (latitude, longitude) for offline Canvas rendering.
 */
private val CONTINENT_POLYGONS: List<List<Pair<Double, Double>>> = listOf(
  // North America
  listOf(
    68.0 to -164.0, 70.0 to -135.0, 62.0 to -94.0, 58.0 to -78.0, 48.0 to -56.0,
    40.0 to -72.0, 26.0 to -80.0, 29.0 to -90.0, 21.0 to -87.0, 10.0 to -84.0,
    18.0 to -104.0, 32.0 to -118.0, 49.0 to -125.0, 60.0 to -142.0,
  ),
  // Greenland
  listOf(
    76.0 to -55.0, 76.0 to -20.0, 60.0 to -42.0, 66.0 to -54.0,
  ),
  // South America
  listOf(
    11.0 to -75.0, 6.0 to -54.0, -5.0 to -35.0, -23.0 to -42.0, -35.0 to -56.0,
    -54.0 to -68.0, -45.0 to -75.0, -18.0 to -72.0, -2.0 to -81.0,
  ),
  // Europe
  listOf(
    36.0 to -9.0, 43.0 to -9.0, 48.0 to -4.0, 52.0 to 5.0, 58.0 to 8.0,
    69.0 to 18.0, 68.0 to 42.0, 56.0 to 48.0, 46.0 to 40.0, 41.0 to 29.0,
    38.0 to 22.0, 44.0 to 12.0, 43.0 to 3.0,
  ),
  // United Kingdom & Ireland
  listOf(
    50.0 to -6.0, 58.5 to -5.0, 57.5 to -1.5, 51.0 to 1.5,
  ),
  // Africa
  listOf(
    35.0 to -6.0, 37.0 to 11.0, 31.0 to 32.0, 12.0 to 44.0, 11.0 to 51.0,
    -3.0 to 40.0, -25.0 to 35.0, -35.0 to 20.0, -17.0 to 12.0, 4.0 to 9.0,
    5.0 to -8.0, 15.0 to -17.0, 28.0 to -13.0,
  ),
  // Asia
  listOf(
    42.0 to 28.0, 55.0 to 48.0, 68.0 to 50.0, 72.0 to 105.0, 66.0 to 168.0,
    55.0 to 142.0, 40.0 to 128.0, 30.0 to 122.0, 20.0 to 110.0, 10.0 to 106.0,
    1.0 to 104.0, 16.0 to 96.0, 22.0 to 89.0, 8.0 to 77.0, 24.0 to 67.0,
    26.0 to 56.0, 13.0 to 45.0, 29.0 to 35.0, 37.0 to 36.0,
  ),
  // Japan
  listOf(
    31.0 to 130.0, 36.0 to 140.0, 44.0 to 145.0, 42.0 to 140.0, 34.0 to 132.0,
  ),
  // Indonesia (stylized Sumatra/Java/Borneo)
  listOf(
    5.0 to 95.0, -7.0 to 106.0, -8.5 to 116.0, -5.0 to 116.0, 2.0 to 103.0,
  ),
  // Australia
  listOf(
    -12.0 to 130.0, -12.0 to 143.0, -24.0 to 153.0, -38.0 to 148.0,
    -35.0 to 136.0, -34.0 to 115.0, -22.0 to 114.0,
  ),
  // New Zealand
  listOf(
    -35.0 to 173.0, -38.0 to 178.0, -46.0 to 168.0, -42.0 to 171.0,
  ),
)
