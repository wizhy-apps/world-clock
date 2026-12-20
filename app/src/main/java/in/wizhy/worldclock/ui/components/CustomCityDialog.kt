package `in`.wizhy.worldclock.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.ui.theme.ClockDigitPreviewStyle
import `in`.wizhy.worldclock.ui.theme.ClockZoneMonoStyle
import `in`.wizhy.worldclock.util.CityTimeResult
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.time.Instant
import java.time.ZoneId

@Composable
fun CustomCityDialog(
  initialCityName: String,
  currentInstant: Instant,
  use24Hour: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (name: String, country: String, timeZoneId: String) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val localZone = ZoneId.systemDefault()
  val allZones = remember { TimeZoneUtils.getAvailableCanonicalZoneIds() }

  var cityName by rememberSaveable { mutableStateOf(initialCityName.trim()) }
  var countryName by rememberSaveable { mutableStateOf("") }
  var zoneSearch by rememberSaveable { mutableStateOf("") }
  var selectedZoneId by rememberSaveable { mutableStateOf(localZone.id) }

  val filteredZones = remember(zoneSearch, allZones) {
    val q = zoneSearch.trim().lowercase()
    if (q.isEmpty()) {
      allZones
    } else {
      allZones.filter { zone ->
        zone.lowercase().contains(q) || zone.replace('_', ' ').lowercase().contains(q)
      }
    }
  }

  val canSave = cityName.trim().isNotEmpty() && selectedZoneId.isNotBlank()

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .testTag("custom_city_dialog"),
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
            imageVector = Icons.Rounded.Public,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = stringResource(R.string.custom_city_dialog_title),
            style = MaterialTheme.typography.titleLarge,
            color = colorScheme.onSurface,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
          value = cityName,
          onValueChange = { cityName = it },
          label = { Text(stringResource(R.string.custom_city_name_label)) },
          placeholder = { Text(stringResource(R.string.custom_city_name_placeholder)) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_city_name_input"),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colorScheme.primary,
            unfocusedBorderColor = colorScheme.outlineVariant,
          ),
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = countryName,
          onValueChange = { countryName = it },
          label = { Text(stringResource(R.string.custom_city_country_label)) },
          placeholder = { Text(stringResource(R.string.custom_city_country_placeholder)) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_city_country_input"),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colorScheme.primary,
            unfocusedBorderColor = colorScheme.outlineVariant,
          ),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = stringResource(R.string.custom_city_timezone_label),
          style = MaterialTheme.typography.titleSmall,
          color = colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
          value = zoneSearch,
          onValueChange = { zoneSearch = it },
          placeholder = { Text(stringResource(R.string.custom_city_timezone_search_placeholder)) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_city_zone_search_input"),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colorScheme.primary,
            unfocusedBorderColor = colorScheme.outlineVariant,
          ),
        )

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .heightIn(min = 80.dp, max = 180.dp),
          shape = RoundedCornerShape(14.dp),
          color = colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("custom_city_zone_list"),
          ) {
            items(filteredZones, key = { it }) { zoneId ->
              val isSelected = zoneId == selectedZoneId
              val preview = remember(zoneId, currentInstant, use24Hour, localZone) {
                TimeZoneUtils.computeCityTime(
                  timeZoneId = zoneId,
                  instant = currentInstant,
                  use24Hour = use24Hour,
                  localZoneId = localZone,
                )
              }

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { selectedZoneId = zoneId }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("zone_option_$zoneId"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = zoneId.replace('_', ' '),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isSelected) colorScheme.primary else colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (preview is CityTimeResult.Valid) {
                    Text(
                      text = preview.offsetSummary,
                      style = ClockZoneMonoStyle,
                      color = colorScheme.onSurfaceVariant,
                      maxLines = 1,
                    )
                  }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (preview is CityTimeResult.Valid) {
                    Text(
                      text = preview.fullFormattedTime,
                      style = ClockDigitPreviewStyle,
                      color = colorScheme.onSurface,
                    )
                  }
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = stringResource(R.string.custom_city_selected_zone_label),
                      tint = colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("custom_city_cancel_button"),
          ) {
            Text(stringResource(R.string.action_cancel))
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { onConfirm(cityName.trim(), countryName.trim(), selectedZoneId) },
            enabled = canSave,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("custom_city_save_button"),
          ) {
            Text(stringResource(R.string.action_save_city))
          }
        }
      }
    }
  }
}
