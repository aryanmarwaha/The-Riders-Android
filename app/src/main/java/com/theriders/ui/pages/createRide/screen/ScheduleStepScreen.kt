package com.theriders.ui.pages.createRide.screen

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import com.theriders.R
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideVisibility
import com.theriders.ui.pages.createRide.component.ChipChoice
import com.theriders.ui.pages.createRide.component.ChipOption
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.IssueList
import com.theriders.ui.pages.createRide.component.PickerField
import com.theriders.ui.pages.createRide.component.StepBottomBar
import com.theriders.ui.pages.createRide.component.StepHeader
import com.theriders.ui.pages.createRide.component.StepIntro
import com.theriders.ui.pages.createRide.component.Stepper
import com.theriders.ui.pages.createRide.contract.CreateRideIntent
import com.theriders.ui.pages.createRide.contract.CreateRideState
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.Teal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import com.theriders.domain.model.createride.DraftIssue

@Composable
fun ScheduleStepScreen(
    state: CreateRideState,
    draft: RideDraft,
    onIntent: (CreateRideIntent) -> Unit
) {
    val context = LocalContext.current
    val resources = context.resources
    val locale = LocalConfiguration.current.locales[0]
    Column(Modifier.fillMaxSize()) {
        StepHeader(
            title = stringResource(R.string.create_ride_title),
            subtitle = stringResource(
                R.string.create_ride_step_of,
                3,
                stringResource(R.string.create_ride_step_schedule)
            ),
            onBack = { onIntent(CreateRideIntent.BackClicked) },
            step = 3,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            StepIntro(
                stringResource(R.string.create_ride_schedule_heading),
                stringResource(R.string.create_ride_schedule_sub)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PickerField(
                        label = stringResource(R.string.create_ride_date),
                        value = draft.date?.let { CreateRideUiMapper.date(it, locale) },
                        placeholder = stringResource(R.string.create_ride_pick_date),
                        icon = R.drawable.ic_calendar,
                        onClick = { onIntent(CreateRideIntent.DateFieldClicked) },
                        modifier = Modifier.weight(1f),
                    )
                    PickerField(
                        label = stringResource(R.string.create_ride_time),
                        value = draft.time?.let { CreateRideUiMapper.time(it, locale) },
                        placeholder = stringResource(R.string.create_ride_pick_time),
                        icon = R.drawable.ic_clock,
                        onClick = { onIntent(CreateRideIntent.TimeFieldClicked) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.ic_info),
                        contentDescription = null,
                        tint = SteelGray,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        stringResource(
                            R.string.create_ride_time_zone_note,
                            CreateRideUiMapper.zoneName(draft.timeZone, locale)
                        ),
                        style = CreateRideText.small,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.create_ride_duration), style = CreateRideText.label)
                val minutes = draft.effectiveDurationMinutes ?: 60
                Stepper(
                    value = stringResource(
                        R.string.create_ride_duration_about,
                        CreateRideUiMapper.duration(minutes, resources)
                    ),
                    onMinus = { onIntent(CreateRideIntent.DurationStepped(-15)) },
                    onPlus = { onIntent(CreateRideIntent.DurationStepped(15)) },
                    minusDescription = stringResource(R.string.create_ride_duration_less),
                    plusDescription = stringResource(R.string.create_ride_duration_more),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.create_ride_group_size), style = CreateRideText.label)
                val max = draft.maxParticipants
                Stepper(
                    value = if (max == null) stringResource(R.string.create_ride_no_limit)
                    else stringResource(R.string.create_ride_group_size_value, max),
                    onMinus = { onIntent(CreateRideIntent.GroupSizeStepped(-1)) },
                    onPlus = { onIntent(CreateRideIntent.GroupSizeStepped(1)) },
                    minusDescription = stringResource(R.string.create_ride_group_less),
                    plusDescription = stringResource(R.string.create_ride_group_more),
                    enabled = max != null,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = max == null,
                            role = Role.Switch,
                            onValueChange = { onIntent(CreateRideIntent.NoLimitToggled(it)) },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.create_ride_no_limit),
                        style = CreateRideText.body,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = max == null,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBlack,
                            checkedTrackColor = CyberCyan,
                            uncheckedThumbColor = SteelGray,
                            uncheckedTrackColor = KuroiBlack,
                            uncheckedBorderColor = GraphiteSlate,
                        ),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.create_ride_visibility), style = CreateRideText.label)
                ChipChoice(
                    options = listOf(
                        ChipOption(
                            RideVisibility.PUBLIC,
                            stringResource(R.string.create_ride_visibility_public),
                            stringResource(R.string.create_ride_visibility_public_hint)
                        ),
                        ChipOption(
                            RideVisibility.PRIVATE,
                            stringResource(R.string.create_ride_visibility_private),
                            stringResource(R.string.create_ride_visibility_private_hint)
                        ),
                    ),
                    selected = draft.visibility,
                    onSelect = { onIntent(CreateRideIntent.VisibilitySelected(it)) },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.create_ride_joining), style = CreateRideText.label)
                ChipChoice(
                    options = listOf(
                        ChipOption(
                            JoinPolicy.OPEN,
                            stringResource(R.string.create_ride_join_open),
                            stringResource(R.string.create_ride_join_open_hint)
                        ),
                        ChipOption(
                            JoinPolicy.APPROVAL_REQUIRED,
                            stringResource(R.string.create_ride_join_approval),
                            stringResource(R.string.create_ride_join_approval_hint)
                        ),
                    ),
                    selected = draft.joinPolicy,
                    onSelect = { onIntent(CreateRideIntent.JoinPolicySelected(it)) },
                )
            }
            IssueList(state.issues)
        }
        StepBottomBar(
            primaryText = stringResource(R.string.create_ride_continue),
            onPrimary = { onIntent(CreateRideIntent.ContinueClicked) },
            onSecondary = { onIntent(CreateRideIntent.BackClicked) },
        )
    }
}

/** Material date picker limited to today and later. Dates are LocalDates (no zone conversion in the UI). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideDatePickerDialog(initial: LocalDate?, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val today = LocalDate.now()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: today).atStartOfDay(ZoneOffset.UTC).toInstant()
            .toEpochMilli(),
        yearRange = today.year..(today.year + 1),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    .isBefore(today)

            override fun isSelectableYear(year: Int): Boolean = year >= today.year
        },
    )
    val colors = DatePickerDefaults.colors(
        containerColor = KuroiBlack,
        selectedDayContainerColor = CyberCyan,
        selectedDayContentColor = ObsidianBlack,
        todayDateBorderColor = CyberCyan,
        todayContentColor = CyberCyan,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let {
                        onPick(
                            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        )
                    }
                },
                enabled = state.selectedDateMillis != null,
            ) {
                Text(
                    stringResource(R.string.create_ride_date_confirm),
                    style = CreateRideText.link
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(R.string.create_ride_date_cancel),
                    style = CreateRideText.link.copy(color = IceWhite)
                )
            }
        },
        colors = colors,
    ) {
        DatePicker(state = state, colors = colors)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideTimePickerDialog(initial: LocalTime?, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val start = initial ?: LocalTime.of(7, 0)
    val state = rememberTimePickerState(
        initialHour = start.hour,
        initialMinute = start.minute,
        is24Hour = DateFormat.is24HourFormat(context),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KuroiBlack,
        confirmButton = {
            TextButton(onClick = { onPick(LocalTime.of(state.hour, state.minute)) }) {
                Text(stringResource(R.string.create_ride_date_confirm), style = CreateRideText.link)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(R.string.create_ride_date_cancel),
                    style = CreateRideText.link.copy(color = IceWhite)
                )
            }
        },
        text = {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = Teal,
                    selectorColor = CyberCyan,
                    timeSelectorSelectedContainerColor = Teal,
                    timeSelectorSelectedContentColor = CyberCyan,
                    periodSelectorSelectedContainerColor = Teal,
                    periodSelectorSelectedContentColor = CyberCyan,
                ),
            )
        },
    )
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1080
)
@Composable
private fun ScheduleStepScreenPreview() {
    TheRidersTheme {
        ScheduleStepScreen(
            state = CreateRideState(draft = PreviewSamples.fullDraft),
            draft = PreviewSamples.fullDraft,
            onIntent = {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1080
)
@Composable
private fun ScheduleStepScreenEmptyPreview() {
    val draft = PreviewSamples.emptyDraft.copy(maxParticipants = null)
    TheRidersTheme {
        ScheduleStepScreen(
            state = CreateRideState(
                draft = draft,
                issues = listOf(DraftIssue.DATE_MISSING, DraftIssue.TIME_MISSING)
            ),
            draft = draft,
            onIntent = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 640
)
@Composable
private fun RideDatePickerDialogPreview() {
    TheRidersTheme {
        RideDatePickerDialog(
            initial = PreviewSamples.fullDraft.date,
            onPick = {},
            onDismiss = {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 640
)
@Composable
private fun RideTimePickerDialogPreview() {
    TheRidersTheme {
        RideTimePickerDialog(
            initial = PreviewSamples.fullDraft.time,
            onPick = {},
            onDismiss = {})
    }
}
