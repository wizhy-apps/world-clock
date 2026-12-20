package `in`.wizhy.worldclock.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.data.WorldRegion
import `in`.wizhy.worldclock.ui.components.CitySearchResultRow
import `in`.wizhy.worldclock.ui.components.CustomCityDialog
import `in`.wizhy.worldclock.ui.theme.SectionEyebrowStyle
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCityScreen(
  savedCityIds: Set<String>,
  recentCities: List<City>,
  popularCities: List<City>,
  currentInstant: Instant,
  use24Hour: Boolean,
  searchCities: (String, WorldRegion?, Instant) -> List<City>,
  onSelectCity: (City) -> Unit,
  onAddCustomCity: (name: String, country: String, timeZoneId: String) -> Unit,
  onClearRecentCities: () -> Unit,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val localZone = ZoneId.systemDefault()
  var query by rememberSaveable { mutableStateOf("") }
  var selectedRegion by rememberSaveable { mutableStateOf<WorldRegion?>(null) }
  var showCustomCityDialog by rememberSaveable { mutableStateOf(false) }

  val isBrowsingDefault = query.trim().isEmpty() && selectedRegion == null

  val results = remember(query, selectedRegion, currentInstant) {
    searchCities(query, selectedRegion, currentInstant)
  }

  val popularIds = remember(popularCities) { popularCities.map { it.id }.toSet() }
  val remainingCities = remember(results, popularIds, isBrowsingDefault) {
    if (isBrowsingDefault) {
      results.filterNot { popularIds.contains(it.id) }
    } else {
      results
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = stringResource(R.string.add_city_title),
            style = MaterialTheme.typography.titleLarge,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("add_city_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_navigate_back),
            )
          }
        },
        actions = {
          TextButton(
            onClick = { showCustomCityDialog = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("open_custom_city_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.action_custom_city),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxSize(),
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("city_search_input"),
          placeholder = {
            Text(
              text = stringResource(R.string.search_city_placeholder),
              style = MaterialTheme.typography.bodyLarge,
              color = colorScheme.onSurfaceVariant,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = colorScheme.primary,
            )
          },
          trailingIcon = {
            if (query.isNotEmpty()) {
              IconButton(
                onClick = { query = "" },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("clear_search_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.cd_clear_search),
                )
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colorScheme.surface,
            unfocusedContainerColor = colorScheme.surface,
            focusedBorderColor = colorScheme.primary,
            unfocusedBorderColor = colorScheme.outlineVariant,
          ),
        )

        val chipColors = FilterChipDefaults.filterChipColors(
          containerColor = colorScheme.surface,
          labelColor = colorScheme.onSurfaceVariant,
          selectedContainerColor = colorScheme.primaryContainer,
          selectedLabelColor = colorScheme.onPrimaryContainer,
        )
        val chipBorder = FilterChipDefaults.filterChipBorder(
          enabled = true,
          selected = false,
          borderColor = colorScheme.outlineVariant,
          selectedBorderColor = colorScheme.primary.copy(alpha = 0.4f),
        )

        LazyRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 6.dp),
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item(key = "region_all") {
            FilterChip(
              selected = selectedRegion == null,
              onClick = { selectedRegion = null },
              label = {
                Text(
                  text = stringResource(R.string.region_all),
                  style = MaterialTheme.typography.labelMedium,
                )
              },
              shape = RoundedCornerShape(12.dp),
              colors = chipColors,
              border = if (selectedRegion == null) {
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = true,
                  selectedBorderColor = colorScheme.primary.copy(alpha = 0.35f),
                )
              } else {
                chipBorder
              },
              modifier = Modifier.testTag("region_chip_all"),
            )
          }
          items(WorldRegion.entries, key = { it.name }) { region ->
            val isSelected = selectedRegion == region
            FilterChip(
              selected = isSelected,
              onClick = {
                selectedRegion = if (isSelected) null else region
              },
              label = {
                Text(
                  text = region.label,
                  style = MaterialTheme.typography.labelMedium,
                )
              },
              shape = RoundedCornerShape(12.dp),
              colors = chipColors,
              border = if (isSelected) {
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = true,
                  selectedBorderColor = colorScheme.primary.copy(alpha = 0.35f),
                )
              } else {
                chipBorder
              },
              modifier = Modifier.testTag("region_chip_${region.name.lowercase()}"),
            )
          }
        }

        if (!isBrowsingDefault && results.isEmpty()) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 24.dp)
              .testTag("search_empty_state"),
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Rounded.SearchOff,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
              )
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = stringResource(R.string.search_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = stringResource(R.string.search_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(18.dp))
              Button(
                onClick = { showCustomCityDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("add_custom_city_from_empty_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (query.trim().isNotEmpty()) {
                    stringResource(R.string.action_add_custom_city_named, query.trim())
                  } else {
                    stringResource(R.string.action_custom_city)
                  },
                )
              }
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxSize()
              .testTag("search_results_list"),
            contentPadding = PaddingValues(
              start = 16.dp,
              end = 16.dp,
              top = 6.dp,
              bottom = 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (isBrowsingDefault) {
              if (recentCities.isNotEmpty()) {
                item(key = "section_recent_header") {
                  SearchSectionHeader(
                    title = stringResource(R.string.section_recently_searched),
                    icon = Icons.Rounded.History,
                    trailingActionLabel = stringResource(R.string.action_clear),
                    trailingActionTestTag = "clear_recent_cities_button",
                    onTrailingAction = onClearRecentCities,
                    modifier = Modifier.testTag("recently_searched_section_header"),
                  )
                }
                items(recentCities, key = { "recent_${it.id}" }) { city ->
                  val isAlreadyAdded = savedCityIds.contains(city.id)
                  val previewTime = remember(city.timeZoneId, currentInstant, use24Hour, localZone) {
                    TimeZoneUtils.computeCityTime(
                      timeZoneId = city.timeZoneId,
                      instant = currentInstant,
                      use24Hour = use24Hour,
                      localZoneId = localZone,
                    )
                  }
                  CitySearchResultRow(
                    city = city,
                    timeResult = previewTime,
                    isAlreadyAdded = isAlreadyAdded,
                    onSelect = { onSelectCity(city) },
                    rowTestTag = "recent_result_${city.id}",
                    modifier = Modifier.animateItem(),
                  )
                }
              }

              item(key = "section_popular_header") {
                SearchSectionHeader(
                  title = stringResource(R.string.section_popular_cities),
                  icon = Icons.Rounded.StarOutline,
                  modifier = Modifier
                    .padding(top = if (recentCities.isNotEmpty()) 8.dp else 0.dp)
                    .testTag("popular_cities_section_header"),
                )
              }
              items(popularCities, key = { "popular_${it.id}" }) { city ->
                val isAlreadyAdded = savedCityIds.contains(city.id)
                val previewTime = remember(city.timeZoneId, currentInstant, use24Hour, localZone) {
                  TimeZoneUtils.computeCityTime(
                    timeZoneId = city.timeZoneId,
                    instant = currentInstant,
                    use24Hour = use24Hour,
                    localZoneId = localZone,
                  )
                }
                CitySearchResultRow(
                  city = city,
                  timeResult = previewTime,
                  isAlreadyAdded = isAlreadyAdded,
                  onSelect = { onSelectCity(city) },
                  rowTestTag = "popular_result_${city.id}",
                  modifier = Modifier.animateItem(),
                )
              }

              if (remainingCities.isNotEmpty()) {
                item(key = "section_all_header") {
                  SearchSectionHeader(
                    title = stringResource(R.string.section_all_cities),
                    icon = Icons.Rounded.Public,
                    count = remainingCities.size,
                    modifier = Modifier.padding(top = 8.dp),
                  )
                }
                items(remainingCities, key = { "all_${it.id}" }) { city ->
                  val isAlreadyAdded = savedCityIds.contains(city.id)
                  val previewTime = remember(city.timeZoneId, currentInstant, use24Hour, localZone) {
                    TimeZoneUtils.computeCityTime(
                      timeZoneId = city.timeZoneId,
                      instant = currentInstant,
                      use24Hour = use24Hour,
                      localZoneId = localZone,
                    )
                  }
                  CitySearchResultRow(
                    city = city,
                    timeResult = previewTime,
                    isAlreadyAdded = isAlreadyAdded,
                    onSelect = { onSelectCity(city) },
                    rowTestTag = "search_result_${city.id}",
                    modifier = Modifier.animateItem(),
                  )
                }
              }
            } else {
              item(key = "section_results_header") {
                SearchSectionHeader(
                  title = stringResource(R.string.section_search_results),
                  icon = Icons.Rounded.Search,
                  count = results.size,
                )
              }
              items(results, key = { it.id }) { city ->
                val isAlreadyAdded = savedCityIds.contains(city.id)
                val previewTime = remember(city.timeZoneId, currentInstant, use24Hour, localZone) {
                  TimeZoneUtils.computeCityTime(
                    timeZoneId = city.timeZoneId,
                    instant = currentInstant,
                    use24Hour = use24Hour,
                    localZoneId = localZone,
                  )
                }
                CitySearchResultRow(
                  city = city,
                  timeResult = previewTime,
                  isAlreadyAdded = isAlreadyAdded,
                  onSelect = { onSelectCity(city) },
                  rowTestTag = "search_result_${city.id}",
                  modifier = Modifier.animateItem(),
                )
              }
            }
          }
        }
      }
    }
  }

  if (showCustomCityDialog) {
    CustomCityDialog(
      initialCityName = query,
      currentInstant = currentInstant,
      use24Hour = use24Hour,
      onDismiss = { showCustomCityDialog = false },
      onConfirm = { name, country, timeZoneId ->
        showCustomCityDialog = false
        onAddCustomCity(name, country, timeZoneId)
      },
    )
  }
}

@Composable
private fun SearchSectionHeader(
  title: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  count: Int? = null,
  trailingActionLabel: String? = null,
  trailingActionTestTag: String? = null,
  onTrailingAction: (() -> Unit)? = null,
) {
  val colorScheme = MaterialTheme.colorScheme
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colorScheme.primary,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = title.uppercase(),
        style = SectionEyebrowStyle,
        color = colorScheme.onSurfaceVariant,
      )
    }

    if (trailingActionLabel != null && onTrailingAction != null) {
      TextButton(
        onClick = onTrailingAction,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
        modifier = if (trailingActionTestTag != null) {
          Modifier.testTag(trailingActionTestTag)
        } else {
          Modifier
        },
      ) {
        Text(
          text = trailingActionLabel,
          style = MaterialTheme.typography.labelMedium,
          color = colorScheme.primary,
        )
      }
    } else if (count != null) {
      Surface(
        shape = RoundedCornerShape(50),
        color = colorScheme.surfaceContainer,
        border = BorderStroke(0.75.dp, colorScheme.outlineVariant),
      ) {
        Text(
          text = count.toString(),
          style = MaterialTheme.typography.labelSmall,
          color = colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }
    }
  }
}
