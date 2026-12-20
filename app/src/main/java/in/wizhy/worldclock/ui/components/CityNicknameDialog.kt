package `in`.wizhy.worldclock.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.DataStorePreferencesRepository

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CityNicknameDialog(
  cityName: String,
  currentNickname: String?,
  onDismiss: () -> Unit,
  onSave: (String?) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val haptics = LocalHapticFeedback.current
  var input by remember(currentNickname) { mutableStateOf(currentNickname.orEmpty()) }
  val presets = listOf(
    stringResource(R.string.nickname_preset_hq),
    stringResource(R.string.nickname_preset_home),
    stringResource(R.string.nickname_preset_family),
    stringResource(R.string.nickname_preset_client),
    stringResource(R.string.nickname_preset_team),
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp)
        .padding(horizontal = 24.dp, vertical = 16.dp)
        .testTag("city_nickname_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = colorScheme.surface,
      border = BorderStroke(1.dp, colorScheme.outlineVariant),
      tonalElevation = 2.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Label,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = stringResource(R.string.dialog_nickname_title, cityName),
            style = MaterialTheme.typography.titleLarge,
            color = colorScheme.onSurface,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
          value = input,
          onValueChange = { updated ->
            if (updated.length <= DataStorePreferencesRepository.MAX_NICKNAME_LENGTH) {
              input = updated
            }
          },
          placeholder = {
            Text(text = stringResource(R.string.dialog_nickname_placeholder))
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colorScheme.primary,
            unfocusedBorderColor = colorScheme.outlineVariant,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("city_nickname_input"),
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = stringResource(R.string.dialog_nickname_helper),
          style = MaterialTheme.typography.bodySmall,
          color = colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          presets.forEach { preset ->
            val selected = input.equals(preset, ignoreCase = true)
            FilterChip(
              selected = selected,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                input = preset
              },
              label = {
                Text(
                  text = preset,
                  style = MaterialTheme.typography.labelMedium,
                )
              },
              shape = RoundedCornerShape(10.dp),
              colors = FilterChipDefaults.filterChipColors(
                containerColor = colorScheme.surfaceContainerLow,
                labelColor = colorScheme.onSurfaceVariant,
                selectedContainerColor = colorScheme.primaryContainer,
                selectedLabelColor = colorScheme.onPrimaryContainer,
              ),
              modifier = Modifier.testTag("nickname_preset_${preset.lowercase()}"),
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (!currentNickname.isNullOrBlank()) {
            TextButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSave(null)
              },
              modifier = Modifier.testTag("clear_nickname_button"),
            ) {
              Text(
                text = stringResource(R.string.action_clear_label),
                color = colorScheme.error,
                style = MaterialTheme.typography.labelLarge,
              )
            }
          } else {
            TextButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("cancel_nickname_button"),
            ) {
              Text(
                text = stringResource(R.string.action_cancel),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }

          TextButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              val trimmed = input.trim()
              onSave(trimmed.ifEmpty { null })
            },
            modifier = Modifier.testTag("save_nickname_button"),
          ) {
            Text(
              text = stringResource(R.string.action_save),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}
