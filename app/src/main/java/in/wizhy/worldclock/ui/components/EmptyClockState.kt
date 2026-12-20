package `in`.wizhy.worldclock.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.wizhy.worldclock.R

@Composable
fun EmptyClockState(
  onAddFirstCity: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val outerRingColor = colorScheme.primary.copy(alpha = 0.14f)
  val innerRingColor = colorScheme.primary.copy(alpha = 0.24f)

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("empty_clock_state"),
    shape = RoundedCornerShape(24.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier = Modifier
          .size(88.dp)
          .drawBehind {
            drawCircle(
              color = outerRingColor,
              radius = size.minDimension / 2f,
              style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
              color = innerRingColor,
              radius = size.minDimension * 0.39f,
              style = Stroke(width = 1.25.dp.toPx()),
            )
          },
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(colorScheme.primaryContainer.copy(alpha = 0.85f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Public,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier.size(28.dp),
          )
        }

        Surface(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .offset(x = (-10).dp, y = (-10).dp)
            .size(24.dp),
          shape = CircleShape,
          color = colorScheme.surface,
          border = BorderStroke(1.dp, colorScheme.outlineVariant),
          shadowElevation = 1.dp,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = stringResource(R.string.empty_state_title),
        style = MaterialTheme.typography.titleLarge,
        color = colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = stringResource(R.string.empty_state_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 280.dp),
      )

      Spacer(modifier = Modifier.height(22.dp))

      Button(
        onClick = onAddFirstCity,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = colorScheme.primary,
          contentColor = colorScheme.onPrimary,
        ),
        modifier = Modifier
          .height(50.dp)
          .testTag("add_first_city_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.action_add_first_city),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}
