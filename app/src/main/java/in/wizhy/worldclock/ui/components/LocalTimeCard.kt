package `in`.wizhy.worldclock.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.ClockStylePreference
import `in`.wizhy.worldclock.ui.theme.ClockDigitHeroStyle
import `in`.wizhy.worldclock.ui.theme.ClockDigitPreviewStyle
import `in`.wizhy.worldclock.ui.theme.ClockMeridiemStyle
import `in`.wizhy.worldclock.ui.theme.ClockZoneMonoStyle
import `in`.wizhy.worldclock.ui.theme.LocalClockColors
import `in`.wizhy.worldclock.ui.theme.SectionEyebrowStyle
import `in`.wizhy.worldclock.util.LocalClockSnapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LocalTimeCard(
  localClock: LocalClockSnapshot,
  clockStyle: ClockStylePreference = ClockStylePreference.DIGITAL,
  showSeconds: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val clockColors = LocalClockColors.current
  val arcColor = clockColors.localHeroSubtle.copy(alpha = 0.13f)
  val tickColor = clockColors.localHeroSubtle.copy(alpha = 0.22f)
  val gradientBrush = Brush.linearGradient(
    colors = listOf(clockColors.localHeroStart, clockColors.localHeroEnd),
  )

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("local_time_card"),
    shape = RoundedCornerShape(26.dp),
    color = clockColors.localHeroStart,
    border = BorderStroke(1.dp, clockColors.localHeroBorder),
    shadowElevation = 2.dp,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(gradientBrush)
        .drawBehind {
          val center = Offset(size.width * 0.90f, size.height * 0.30f)
          val innerR = size.height * 0.56f
          val outerR = size.height * 0.90f
          drawCircle(
            color = arcColor,
            radius = innerR,
            center = center,
            style = Stroke(width = 1.25.dp.toPx()),
          )
          drawCircle(
            color = arcColor,
            radius = outerR,
            center = center,
            style = Stroke(width = 1.dp.toPx()),
          )
          // Subtle horological dial ticks along the inner meridian ring
          for (i in 0 until 12) {
            val angle = (i * 30.0) * PI / 180.0
            val startR = innerR - 4.dp.toPx()
            val endR = innerR + 4.dp.toPx()
            drawLine(
              color = tickColor,
              start = Offset(
                x = center.x + (cos(angle) * startR).toFloat(),
                y = center.y + (sin(angle) * startR).toFloat(),
              ),
              end = Offset(
                x = center.x + (cos(angle) * endR).toFloat(),
                y = center.y + (sin(angle) * endR).toFloat(),
              ),
              strokeWidth = 1.2.dp.toPx(),
              cap = StrokeCap.Round,
            )
          }
        }
        .padding(horizontal = 22.dp, vertical = 20.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(clockColors.localHeroSubtle),
            )
            Text(
              text = stringResource(R.string.local_time_label).uppercase(),
              style = SectionEyebrowStyle,
              color = clockColors.localHeroSubtle,
            )
          }

          Surface(
            shape = RoundedCornerShape(50),
            color = clockColors.localHeroContent.copy(alpha = 0.10f),
            border = BorderStroke(0.75.dp, clockColors.localHeroSubtle.copy(alpha = 0.18f)),
          ) {
            val localSolarVisuals = resolveSolarPhaseVisuals(localClock.localHour, clockColors)
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = localSolarVisuals.icon,
                contentDescription = null,
                tint = clockColors.localHeroSubtle,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = localClock.zoneDisplayName,
                style = MaterialTheme.typography.labelSmall,
                color = clockColors.localHeroContent.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        AnimatedContent(
          targetState = clockStyle,
          transitionSpec = {
            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
          },
          label = "local_clock_style_transition",
        ) { style ->
          when (style) {
            ClockStylePreference.DIGITAL -> {
              Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.testTag("local_time_value"),
              ) {
                AnimatedClockDigits(
                  digits = localClock.timeDigits,
                  style = ClockDigitHeroStyle,
                  color = clockColors.localHeroContent,
                )
                if (localClock.amPmMarker != null) {
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = localClock.amPmMarker,
                    style = ClockMeridiemStyle,
                    color = clockColors.localHeroSubtle,
                    modifier = Modifier.padding(bottom = 8.dp),
                  )
                }
              }
            }

            ClockStylePreference.ANALOG -> {
              val heroDialColors = AnalogDialColors(
                dialBackground = clockColors.localHeroContent.copy(alpha = 0.08f),
                bezelStroke = clockColors.localHeroSubtle.copy(alpha = 0.36f),
                majorTick = clockColors.localHeroContent.copy(alpha = 0.90f),
                minorTick = clockColors.localHeroSubtle.copy(alpha = 0.42f),
                hourHand = clockColors.localHeroContent,
                minuteHand = clockColors.localHeroSubtle,
                pivotAccent = clockColors.localHeroSubtle,
                pivotCenter = clockColors.localHeroStart,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
              ) {
                AnalogClockDial(
                  hour24 = localClock.localHour,
                  minute = localClock.localMinute,
                  second = if (showSeconds) localClock.localSecond else null,
                  formattedTimeForAccessibility = localClock.fullFormattedTime,
                  dialSize = 86.dp,
                  colors = heroDialColors,
                  modifier = Modifier.testTag("local_time_analog"),
                )
                Column(modifier = Modifier.testTag("local_time_value")) {
                  Text(
                    text = localClock.fullFormattedTime,
                    style = ClockDigitPreviewStyle,
                    color = clockColors.localHeroContent,
                    maxLines = 1,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = localClock.dayAndDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = clockColors.localHeroSubtle.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = clockColors.localHeroSubtle.copy(alpha = 0.14f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = localClock.dayAndDate,
            style = MaterialTheme.typography.bodyMedium,
            color = clockColors.localHeroContent.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(10.dp))
          val zoneTag = if (
            localClock.timeZoneAbbreviation.isNotBlank() &&
            !localClock.timeZoneAbbreviation.startsWith("GMT") &&
            !localClock.timeZoneAbbreviation.startsWith("UTC")
          ) {
            "${localClock.timeZoneAbbreviation} • ${localClock.utcOffsetFormatted}"
          } else {
            localClock.utcOffsetFormatted
          }
          Text(
            text = zoneTag,
            style = ClockZoneMonoStyle,
            color = clockColors.localHeroSubtle.copy(alpha = 0.92f),
            maxLines = 1,
          )
        }
      }
    }
  }
}
