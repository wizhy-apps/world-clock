package `in`.wizhy.worldclock.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.wizhy.worldclock.R
import `in`.wizhy.worldclock.data.City
import `in`.wizhy.worldclock.ui.components.BusinessHoursDialog
import `in`.wizhy.worldclock.ui.components.CustomDurationDialog
import `in`.wizhy.worldclock.ui.components.MeetingSlotCard
import `in`.wizhy.worldclock.ui.components.MeetingSummaryCard
import `in`.wizhy.worldclock.ui.components.NoOverlapEmptyCard
import `in`.wizhy.worldclock.ui.components.PlannerCityPickerDialog
import `in`.wizhy.worldclock.ui.theme.SectionEyebrowStyle
import `in`.wizhy.worldclock.util.BusinessHoursSchedule
import `in`.wizhy.worldclock.util.BusinessHoursUtils
import `in`.wizhy.worldclock.util.MeetingPlannerUtils
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MeetingPlannerScreen(
  uiState: WorldClockUiState,
  use24Hour: Boolean,
  searchCities: (String) -> List<City>,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
  showBackNavigation: Boolean = true,
  scaffoldWindowInsets: WindowInsets = WindowInsets.safeDrawing,
) {
  val colorScheme = MaterialTheme.colorScheme
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val anchorZone = remember(uiState.referenceCity) {
    uiState.referenceCity?.let { TimeZoneUtils.parseZoneIdOrNull(it.timeZoneId) }
      ?: ZoneId.systemDefault()
  }
  val todayInAnchor = remember(uiState.currentInstant, anchorZone) {
    uiState.currentInstant.atZone(anchorZone).toLocalDate()
  }

  var selectedCities by remember {
    mutableStateOf(
      MeetingPlannerUtils.resolveInitialCities(
        savedCities = uiState.savedCities,
        popularCities = uiState.popularCities,
      ),
    )
  }
  var selectedDate by remember { mutableStateOf(todayInAnchor) }
  var durationMinutes by remember { mutableIntStateOf(60) }
  var workingHours by remember(uiState.defaultBusinessHours) {
    mutableStateOf(uiState.defaultBusinessHours)
  }
  var usePerCityOverrides by remember {
    mutableStateOf(uiState.cityBusinessHoursOverrides.isNotEmpty())
  }
  var showCityPicker by remember { mutableStateOf(false) }
  var showDatePicker by remember { mutableStateOf(false) }
  var showCustomDurationDialog by remember { mutableStateOf(false) }
  var showWorkingHoursDialog by remember { mutableStateOf(false) }
  var showAlternatives by remember { mutableStateOf(false) }
  var selectedSlotId by remember { mutableStateOf<String?>(null) }

  val effectiveOverrides = remember(usePerCityOverrides, uiState.cityBusinessHoursOverrides) {
    if (usePerCityOverrides) uiState.cityBusinessHoursOverrides else emptyMap()
  }

  val planResult = remember(
    selectedCities,
    selectedDate,
    durationMinutes,
    workingHours,
    effectiveOverrides,
    anchorZone,
    use24Hour,
  ) {
    MeetingPlannerUtils.calculateSlots(
      cities = selectedCities,
      date = selectedDate,
      durationMinutes = durationMinutes,
      defaultWorkingHours = workingHours,
      perCityWorkingHours = effectiveOverrides,
      anchorZoneId = anchorZone,
      use24Hour = use24Hour,
    )
  }

  val visibleSlots = remember(planResult, showAlternatives) {
    when {
      planResult.hasOverlap -> planResult.bestOverlappingSlots
      showAlternatives -> planResult.alternativeSlots
      else -> emptyList()
    }
  }

  LaunchedEffect(visibleSlots) {
    val stillExists = visibleSlots.any { it.id == selectedSlotId }
    if (!stillExists) {
      selectedSlotId = visibleSlots.firstOrNull { it.isTopPick }?.id
        ?: visibleSlots.firstOrNull()?.id
    }
  }

  val selectedSlot = remember(visibleSlots, selectedSlotId) {
    visibleSlots.firstOrNull { it.id == selectedSlotId }
  }

  val copiedMessage = stringResource(R.string.planner_schedule_copied)
  val shareChooserTitle = stringResource(R.string.planner_share_chooser_title)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = colorScheme.background,
    contentWindowInsets = scaffoldWindowInsets,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (!showBackNavigation) {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.EventAvailable,
                  contentDescription = null,
                  tint = colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Text(
              text = stringResource(R.string.meeting_planner_title),
              style = MaterialTheme.typography.titleLarge,
              color = colorScheme.onBackground,
              maxLines = 1,
              overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
          }
        },
        navigationIcon = {
          if (showBackNavigation) {
            IconButton(
              onClick = onNavigateBack,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("planner_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_navigate_back),
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = colorScheme.background,
          scrolledContainerColor = colorScheme.surfaceContainerLow,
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
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxSize()
          .testTag("meeting_planner_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Section 1: Select Cities (2–10)
        item(key = "section_cities") {
          PlannerSectionCard(
            title = stringResource(R.string.planner_section_cities),
            trailingBadge = stringResource(
              R.string.planner_cities_count,
              selectedCities.size,
              MeetingPlannerUtils.MAX_PARTICIPANTS,
            ),
            modifier = Modifier.testTag("planner_section_cities"),
          ) {
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              selectedCities.forEach { city ->
                InputChip(
                  selected = true,
                  onClick = {
                    selectedCities = selectedCities.filterNot { it.id == city.id }
                  },
                  label = {
                    Text(
                      text = "${city.flagEmoji} ${city.name}",
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  trailingIcon = {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = stringResource(R.string.cd_remove_participant, city.name),
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  shape = RoundedCornerShape(12.dp),
                  colors = InputChipDefaults.inputChipColors(
                    selectedContainerColor = colorScheme.primaryContainer,
                    selectedLabelColor = colorScheme.onPrimaryContainer,
                    selectedTrailingIconColor = colorScheme.onPrimaryContainer,
                  ),
                  modifier = Modifier.testTag("planner_selected_city_${city.id}"),
                )
              }

              if (selectedCities.size < MeetingPlannerUtils.MAX_PARTICIPANTS) {
                AssistChip(
                  onClick = { showCityPicker = true },
                  label = {
                    Text(
                      text = stringResource(R.string.planner_add_city),
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Rounded.Add,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  shape = RoundedCornerShape(12.dp),
                  colors = AssistChipDefaults.assistChipColors(
                    containerColor = colorScheme.surfaceContainerLow,
                    labelColor = colorScheme.primary,
                    leadingIconContentColor = colorScheme.primary,
                  ),
                  modifier = Modifier.testTag("planner_add_city_button"),
                )
              }
            }

            if (selectedCities.size < MeetingPlannerUtils.MIN_PARTICIPANTS) {
              Text(
                text = stringResource(R.string.planner_min_cities_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.error,
                modifier = Modifier.testTag("planner_min_cities_warning"),
              )
            }
          }
        }

        // Section 2: Select Date
        item(key = "section_date") {
          PlannerSectionCard(
            title = stringResource(R.string.planner_section_date),
            modifier = Modifier.testTag("planner_section_date"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = { selectedDate = selectedDate.minusDays(1) },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("planner_prev_day_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ChevronLeft,
                  contentDescription = stringResource(R.string.cd_previous_day),
                )
              }

              Surface(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { showDatePicker = true }
                  .testTag("planner_date_picker_trigger"),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = stringResource(R.string.cd_pick_date),
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = MeetingPlannerUtils.formatDateDisplay(selectedDate),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                  )
                }
              }

              IconButton(
                onClick = { selectedDate = selectedDate.plusDays(1) },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("planner_next_day_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ChevronRight,
                  contentDescription = stringResource(R.string.cd_next_day),
                )
              }
            }

            if (selectedDate != todayInAnchor) {
              TextButton(
                onClick = { selectedDate = todayInAnchor },
                modifier = Modifier.testTag("planner_today_button"),
              ) {
                Text(
                  text = stringResource(R.string.planner_action_today),
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }
          }
        }

        // Section 3: Meeting Duration
        item(key = "section_duration") {
          val isCustom = !MeetingPlannerUtils.PRESET_DURATIONS_MINUTES.contains(durationMinutes)
          val chipColors = FilterChipDefaults.filterChipColors(
            containerColor = colorScheme.surfaceContainerLow,
            labelColor = colorScheme.onSurfaceVariant,
            selectedContainerColor = colorScheme.primaryContainer,
            selectedLabelColor = colorScheme.onPrimaryContainer,
          )
          PlannerSectionCard(
            title = stringResource(R.string.planner_section_duration),
            modifier = Modifier.testTag("planner_section_duration"),
          ) {
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              MeetingPlannerUtils.PRESET_DURATIONS_MINUTES.forEach { preset ->
                val selected = durationMinutes == preset
                FilterChip(
                  selected = selected,
                  onClick = { durationMinutes = preset },
                  label = {
                    Text(
                      text = MeetingPlannerUtils.formatDurationLabel(preset),
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  shape = RoundedCornerShape(12.dp),
                  colors = chipColors,
                  modifier = Modifier.testTag("planner_duration_$preset"),
                )
              }
              FilterChip(
                selected = isCustom,
                onClick = { showCustomDurationDialog = true },
                label = {
                  Text(
                    text = if (isCustom) {
                      "${stringResource(R.string.planner_duration_custom)} (${MeetingPlannerUtils.formatDurationLabel(durationMinutes)})"
                    } else {
                      stringResource(R.string.planner_duration_custom)
                    },
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                shape = RoundedCornerShape(12.dp),
                colors = chipColors,
                modifier = Modifier.testTag("planner_duration_custom"),
              )
            }
          }
        }

        // Section 4: Working Hours
        item(key = "section_working_hours") {
          val scheduleSummary = remember(workingHours, use24Hour) {
            BusinessHoursUtils.formatScheduleSummary(workingHours, use24Hour)
          }
          PlannerSectionCard(
            title = stringResource(R.string.planner_section_working_hours),
            modifier = Modifier.testTag("planner_section_working_hours"),
          ) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { showWorkingHoursDialog = true }
                .testTag("planner_working_hours_row"),
              shape = RoundedCornerShape(14.dp),
              color = colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.WorkOutline,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = scheduleSummary,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                  )
                }
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = stringResource(R.string.action_edit),
                  tint = colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            if (uiState.cityBusinessHoursOverrides.isNotEmpty()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stringResource(R.string.planner_use_city_overrides),
                  style = MaterialTheme.typography.bodySmall,
                  color = colorScheme.onSurfaceVariant,
                  modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                )
                Switch(
                  checked = usePerCityOverrides,
                  onCheckedChange = { usePerCityOverrides = it },
                  modifier = Modifier.testTag("planner_use_overrides_switch"),
                )
              }
            }
          }
        }

        // Section 5: Available Meeting Slots
        item(key = "section_slots_header") {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.planner_section_slots).uppercase(),
              style = SectionEyebrowStyle,
              color = colorScheme.onSurfaceVariant,
            )
            if (selectedCities.size >= MeetingPlannerUtils.MIN_PARTICIPANTS) {
              Surface(
                shape = RoundedCornerShape(50),
                color = if (planResult.hasOverlap) colorScheme.tertiaryContainer else colorScheme.errorContainer,
              ) {
                Text(
                  text = stringResource(R.string.planner_slots_found, planResult.bestOverlappingSlots.size),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (planResult.hasOverlap) colorScheme.onTertiaryContainer else colorScheme.onErrorContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
              }
            }
          }
        }

        if (selectedCities.size >= MeetingPlannerUtils.MIN_PARTICIPANTS) {
          if (!planResult.hasOverlap) {
            item(key = "no_overlap_empty") {
              NoOverlapEmptyCard(
                hasAlternatives = planResult.alternativeSlots.isNotEmpty(),
                showAlternatives = showAlternatives,
                onToggleAlternatives = { showAlternatives = !showAlternatives },
              )
            }
          }

          items(
            items = visibleSlots,
            key = { it.id },
          ) { slot ->
            MeetingSlotCard(
              slot = slot,
              isSelected = slot.id == selectedSlotId,
              onSelect = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedSlotId = slot.id
              },
            )
          }

          // Section 6: Meeting Summary
          if (selectedSlot != null) {
            item(key = "section_summary_header") {
              Text(
                text = stringResource(R.string.planner_section_summary).uppercase(),
                style = SectionEyebrowStyle,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
              )
            }
            item(key = "section_summary_card") {
              MeetingSummaryCard(
                slot = selectedSlot,
                anchorDate = selectedDate,
                onCopy = {
                  val formatted = MeetingPlannerUtils.formatShareableSchedule(
                    slot = selectedSlot,
                    anchorDate = selectedDate,
                  )
                  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                  clipboard?.setPrimaryClip(ClipData.newPlainText("Meeting Schedule", formatted))
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  scope.launch {
                    snackbarHostState.showSnackbar(copiedMessage)
                  }
                },
                onShare = {
                  val formatted = MeetingPlannerUtils.formatShareableSchedule(
                    slot = selectedSlot,
                    anchorDate = selectedDate,
                  )
                  val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, shareChooserTitle)
                    putExtra(Intent.EXTRA_TEXT, formatted)
                  }
                  context.startActivity(Intent.createChooser(shareIntent, shareChooserTitle))
                },
              )
            }
          }
        }

        item(key = "bottom_spacer") {
          Spacer(modifier = Modifier.size(20.dp))
        }
      }
    }
  }

  if (showCityPicker) {
    PlannerCityPickerDialog(
      selectedCityIds = selectedCities.map { it.id }.toSet(),
      savedCities = uiState.savedCities,
      popularCities = uiState.popularCities,
      currentInstant = uiState.currentInstant,
      use24Hour = use24Hour,
      searchCities = searchCities,
      onSelectCity = { city ->
        if (selectedCities.size < MeetingPlannerUtils.MAX_PARTICIPANTS &&
          selectedCities.none { it.id == city.id }
        ) {
          selectedCities = selectedCities + city
        }
        showCityPicker = false
      },
      onDismiss = { showCityPicker = false },
    )
  }

  if (showDatePicker) {
    val initialMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
            }
            showDatePicker = false
          },
        ) {
          Text(text = stringResource(R.string.action_ok))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showCustomDurationDialog) {
    CustomDurationDialog(
      initialMinutes = durationMinutes,
      onDismiss = { showCustomDurationDialog = false },
      onConfirm = { minutes ->
        durationMinutes = minutes
        showCustomDurationDialog = false
      },
    )
  }

  if (showWorkingHoursDialog) {
    BusinessHoursDialog(
      title = stringResource(R.string.planner_section_working_hours),
      initialSchedule = workingHours,
      use24Hour = use24Hour,
      onDismiss = { showWorkingHoursDialog = false },
      onConfirm = { updated: BusinessHoursSchedule ->
        workingHours = updated
        showWorkingHoursDialog = false
      },
    )
  }
}

@Composable
private fun PlannerSectionCard(
  title: String,
  trailingBadge: String? = null,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title.uppercase(),
          style = SectionEyebrowStyle,
          color = colorScheme.onSurfaceVariant,
        )
        if (trailingBadge != null) {
          Surface(
            shape = RoundedCornerShape(50),
            color = colorScheme.surfaceContainer,
            border = BorderStroke(0.75.dp, colorScheme.outlineVariant),
          ) {
            Text(
              text = trailingBadge,
              style = MaterialTheme.typography.labelSmall,
              color = colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
            )
          }
        }
      }
      content()
    }
  }
}
