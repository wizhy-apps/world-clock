package `in`.wizhy.worldclock.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle

/**
 * Displays tabular clock digits (e.g. "08:45" or "20:45:12") where only the changing digit
 * smoothly rolls vertically when minutes or seconds tick, keeping colons and unchanged digits steady.
 */
@Composable
fun AnimatedClockDigits(
  digits: String,
  style: TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier.clearAndSetSemantics {
      contentDescription = digits
    },
  ) {
    digits.forEachIndexed { index, ch ->
      if (ch.isDigit()) {
        AnimatedContent(
          targetState = ch,
          transitionSpec = {
            (slideInVertically(animationSpec = tween(220)) { height -> height / 2 } +
              fadeIn(animationSpec = tween(180))) togetherWith
              (slideOutVertically(animationSpec = tween(220)) { height -> -height / 2 } +
                fadeOut(animationSpec = tween(160)))
          },
          label = "clock_digit_$index",
        ) { targetDigit ->
          Text(
            text = targetDigit.toString(),
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
          )
        }
      } else {
        Text(
          text = ch.toString(),
          style = style,
          color = color,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}
