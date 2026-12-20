package `in`.wizhy.worldclock.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.wizhy.worldclock.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class AnalogDialColors(
  val dialBackground: Color,
  val bezelStroke: Color,
  val majorTick: Color,
  val minorTick: Color,
  val hourHand: Color,
  val minuteHand: Color,
  val pivotAccent: Color,
  val pivotCenter: Color,
)

@Composable
fun defaultCardDialColors(): AnalogDialColors {
  val scheme = MaterialTheme.colorScheme
  return AnalogDialColors(
    dialBackground = scheme.surfaceContainerLow,
    bezelStroke = scheme.outlineVariant,
    majorTick = scheme.onSurface.copy(alpha = 0.80f),
    minorTick = scheme.onSurfaceVariant.copy(alpha = 0.35f),
    hourHand = scheme.onSurface,
    minuteHand = scheme.onSurface.copy(alpha = 0.85f),
    pivotAccent = scheme.secondary,
    pivotCenter = scheme.surface,
  )
}

@Composable
fun AnalogClockDial(
  hour24: Int,
  minute: Int,
  formattedTimeForAccessibility: String,
  modifier: Modifier = Modifier,
  second: Int? = null,
  dialSize: Dp = 86.dp,
  colors: AnalogDialColors = defaultCardDialColors(),
) {
  val accessibilityLabel = stringResource(
    R.string.cd_analog_clock_time,
    formattedTimeForAccessibility,
  )

  Canvas(
    modifier = modifier
      .size(dialSize)
      .semantics { contentDescription = accessibilityLabel },
  ) {
    val diameter = size.minDimension
    val radius = diameter / 2f
    val center = Offset(size.width / 2f, size.height / 2f)

    // Dial face fill & crisp outer bezel
    drawCircle(
      color = colors.dialBackground,
      radius = radius - 1.dp.toPx(),
      center = center,
    )
    drawCircle(
      color = colors.bezelStroke,
      radius = radius - 1.dp.toPx(),
      center = center,
      style = Stroke(width = 1.5.dp.toPx()),
    )

    // 12 hour markers (cardinal 12/3/6/9 are bolder and slightly longer)
    val outerTickRadius = radius * 0.86f
    for (index in 0 until 12) {
      val angleRad = (index * 30.0 - 90.0) * PI / 180.0
      val isCardinal = index % 3 == 0
      val innerTickRadius = if (isCardinal) radius * 0.68f else radius * 0.76f
      val strokeWidth = if (isCardinal) 2.2.dp.toPx() else 1.2.dp.toPx()

      drawLine(
        color = if (isCardinal) colors.majorTick else colors.minorTick,
        start = Offset(
          x = center.x + (cos(angleRad) * innerTickRadius).toFloat(),
          y = center.y + (sin(angleRad) * innerTickRadius).toFloat(),
        ),
        end = Offset(
          x = center.x + (cos(angleRad) * outerTickRadius).toFloat(),
          y = center.y + (sin(angleRad) * outerTickRadius).toFloat(),
        ),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
      )
    }

    // Hour hand (smoothly accounts for minutes past the hour)
    val hourFraction = (hour24 % 12) + (minute / 60.0)
    val hourAngleRad = (hourFraction * 30.0 - 90.0) * PI / 180.0
    val hourLength = radius * 0.48f
    drawLine(
      color = colors.hourHand,
      start = center,
      end = Offset(
        x = center.x + (cos(hourAngleRad) * hourLength).toFloat(),
        y = center.y + (sin(hourAngleRad) * hourLength).toFloat(),
      ),
      strokeWidth = 3.2.dp.toPx(),
      cap = StrokeCap.Round,
    )

    // Minute hand (smoothly accounts for seconds when shown)
    val minuteFraction = minute + (second?.div(60.0) ?: 0.0)
    val minuteAngleRad = (minuteFraction * 6.0 - 90.0) * PI / 180.0
    val minuteLength = radius * 0.70f
    drawLine(
      color = colors.minuteHand,
      start = center,
      end = Offset(
        x = center.x + (cos(minuteAngleRad) * minuteLength).toFloat(),
        y = center.y + (sin(minuteAngleRad) * minuteLength).toFloat(),
      ),
      strokeWidth = 2.1.dp.toPx(),
      cap = StrokeCap.Round,
    )

    // Optional second hand with subtle counterbalance tail
    if (second != null) {
      val secondAngleRad = (second * 6.0 - 90.0) * PI / 180.0
      val secondLength = radius * 0.76f
      val tailLength = radius * 0.18f
      drawLine(
        color = colors.pivotAccent,
        start = Offset(
          x = center.x - (cos(secondAngleRad) * tailLength).toFloat(),
          y = center.y - (sin(secondAngleRad) * tailLength).toFloat(),
        ),
        end = Offset(
          x = center.x + (cos(secondAngleRad) * secondLength).toFloat(),
          y = center.y + (sin(secondAngleRad) * secondLength).toFloat(),
        ),
        strokeWidth = 1.15.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    // Center horological pivot jewel
    drawCircle(
      color = colors.pivotAccent,
      radius = 3.8.dp.toPx(),
      center = center,
    )
    drawCircle(
      color = colors.pivotCenter,
      radius = 1.5.dp.toPx(),
      center = center,
    )
  }
}
