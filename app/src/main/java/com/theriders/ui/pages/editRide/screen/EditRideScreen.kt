package com.theriders.ui.pages.editRide.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.createride.RideVisibility
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.RideEditForm
import com.theriders.domain.model.ride.RideEditIssue
import com.theriders.domain.model.ride.VehicleType
import com.theriders.ui.pages.createRide.component.ChipChoice
import com.theriders.ui.pages.createRide.component.ChipOption
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.PickerField
import com.theriders.ui.pages.createRide.component.PrimaryButton
import com.theriders.ui.pages.createRide.component.SegmentOption
import com.theriders.ui.pages.createRide.component.SegmentedPicker
import com.theriders.ui.pages.createRide.component.StepBottomBar
import com.theriders.ui.pages.createRide.component.StepHeader
import com.theriders.ui.pages.createRide.component.Stepper
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.pages.createRide.screen.RideDatePickerDialog
import com.theriders.ui.pages.createRide.screen.RideTextField
import com.theriders.ui.pages.createRide.screen.RideTimePickerDialog
import com.theriders.ui.pages.editRide.component.RidePhotosEditor
import com.theriders.ui.pages.editRide.component.RidersWarningSheet
import com.theriders.ui.pages.editRide.component.RouteSection
import com.theriders.ui.pages.editRide.contract.EditRideDialog
import com.theriders.ui.pages.editRide.contract.EditRideIntent
import com.theriders.ui.pages.editRide.contract.EditRideState
import com.theriders.ui.pages.editRide.mapper.EditRideUiMapper
import com.theriders.ui.pages.routeEditor.screen.RouteEditorScreen
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray

/**
 * Stateless edit-ride screen (organizer, scheduled ride): one scrolling form (route, photos, then the create flow's
 * fields), Save at the bottom. The route editor opens full screen over it.
 */
@Composable
fun EditRideScreen(
    state: EditRideState,
    onIntent: (EditRideIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = state.form
    Box(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val editor = state.routeEditor
        when {
            form != null && editor != null -> RouteEditorScreen(
                state = editor,
                title = stringResource(R.string.edit_route_title),
                subtitle = state.ride?.title.orEmpty(),
                doneText = stringResource(R.string.edit_route_done),
                onIntent = { onIntent(EditRideIntent.Route(it)) },
                onClose = { onIntent(EditRideIntent.RouteCloseClicked) },
                onDone = { onIntent(EditRideIntent.RouteDoneClicked) },
            )

            form != null -> EditRideContent(state, form, onIntent)
            state.loadError != null -> LoadFailed(
                state.loadError,
                onBack = { onIntent(EditRideIntent.BackClicked) },
                onRetry = { onIntent(EditRideIntent.Retry) },
            )

            else -> CircularProgressIndicator(
                color = CyberCyan,
                modifier = Modifier
                    .size(32.dp)
                    .align(Alignment.Center)
            )
        }
    }

    when (state.dialog) {
        EditRideDialog.DATE -> RideDatePickerDialog(
            initial = form?.date,
            onPick = { onIntent(EditRideIntent.DatePicked(it)) },
            onDismiss = { onIntent(EditRideIntent.DialogDismissed) },
        )

        EditRideDialog.TIME -> RideTimePickerDialog(
            initial = form?.time,
            onPick = { onIntent(EditRideIntent.TimePicked(it)) },
            onDismiss = { onIntent(EditRideIntent.DialogDismissed) },
        )

        EditRideDialog.DISCARD -> DiscardDialog(
            title = stringResource(R.string.edit_ride_discard_title),
            body = stringResource(R.string.edit_ride_discard_body),
            onDiscard = { onIntent(EditRideIntent.DiscardConfirmed) },
            onKeep = { onIntent(EditRideIntent.DialogDismissed) },
        )

        EditRideDialog.DISCARD_ROUTE -> DiscardDialog(
            title = stringResource(R.string.edit_route_discard_title),
            body = stringResource(R.string.edit_route_discard_body),
            onDiscard = { onIntent(EditRideIntent.DiscardConfirmed) },
            onKeep = { onIntent(EditRideIntent.DialogDismissed) },
        )

        null -> Unit
    }

    if (state.ridersWarning) {
        RidersWarningSheet(
            others = (state.participantCount - 1).coerceAtLeast(1),
            timeChanged = state.timeChanged,
            placeChanged = state.meetUpMoved,
            hasChat = state.ride?.conversationId != null,
            onSave = { onIntent(EditRideIntent.RidersWarningConfirmed(it)) },
            onDismiss = { onIntent(EditRideIntent.RidersWarningDismissed) },
        )
    }
}

@Composable
private fun EditRideContent(
    state: EditRideState,
    form: RideEditForm,
    onIntent: (EditRideIntent) -> Unit,
) {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    val issues = if (state.showIssues) state.issues else emptyList()
    val enabled = !state.isSaving
    Column(Modifier.fillMaxSize()) {
        StepHeader(
            title = stringResource(R.string.edit_ride_title),
            subtitle = state.ride?.title.orEmpty(),
            onBack = { onIntent(EditRideIntent.BackClicked) },
            step = null,
            backIcon = R.drawable.ic_close,
            backDescription = stringResource(R.string.edit_ride_close),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            RouteSection(
                route = state.currentRoute,
                edited = state.routeEdit != null,
                showVehicleHint = state.showVehicleHint,
                vehicle = form.vehicleType,
                enabled = enabled,
                onEdit = { onIntent(EditRideIntent.EditRouteClicked) },
                onUndo = { onIntent(EditRideIntent.UndoRouteClicked) },
                onRecheck = { onIntent(EditRideIntent.RecheckRouteClicked) },
            )

            RidePhotosEditor(
                images = state.images,
                busy = state.photoOp != null,
                uploadProgress = state.uploadProgress,
                onAdd = { onIntent(EditRideIntent.AddPhotosClicked) },
                onRemove = { onIntent(EditRideIntent.RemovePhotoClicked(it)) },
                onMakeCover = { onIntent(EditRideIntent.MakeCoverClicked(it)) },
            )

            // ------------------------------------------------ details
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.create_ride_name_label), style = CreateRideText.label)
                RideTextField(
                    value = form.title,
                    onValueChange = { onIntent(EditRideIntent.TitleChanged(it)) },
                    placeholder = stringResource(R.string.create_ride_name_placeholder),
                    isError = RideEditIssue.TITLE_TOO_SHORT in issues || RideEditIssue.TITLE_TOO_LONG in issues,
                    singleLine = true,
                )
                Text(
                    stringResource(R.string.create_ride_name_counter, form.title.length),
                    style = CreateRideText.small,
                    modifier = Modifier.align(Alignment.End),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.create_ride_about_label) + " " + stringResource(R.string.create_ride_optional),
                    style = CreateRideText.label,
                )
                RideTextField(
                    value = form.description,
                    onValueChange = { onIntent(EditRideIntent.DescriptionChanged(it)) },
                    placeholder = stringResource(R.string.create_ride_about_placeholder),
                    isError = RideEditIssue.DESCRIPTION_TOO_LONG in issues,
                    singleLine = false,
                    modifier = Modifier.heightIn(min = 112.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.create_ride_vehicle), style = CreateRideText.label)
                SegmentedPicker(
                    options = listOf(
                        SegmentOption(
                            VehicleType.MOTORCYCLE,
                            stringResource(R.string.create_ride_vehicle_motorcycle),
                            R.drawable.ic_bike
                        ),
                        SegmentOption(
                            VehicleType.BICYCLE,
                            stringResource(R.string.create_ride_vehicle_bicycle),
                            R.drawable.ic_route
                        ),
                    ),
                    selected = form.vehicleType,
                    onSelect = { onIntent(EditRideIntent.VehicleSelected(it)) },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.create_ride_pace), style = CreateRideText.label)
                ChipChoice(
                    options = listOf(
                        ChipOption<RideDifficulty?>(
                            RideDifficulty.EASY,
                            stringResource(R.string.create_ride_pace_easy),
                            stringResource(R.string.create_ride_pace_easy_hint)
                        ),
                        ChipOption<RideDifficulty?>(
                            RideDifficulty.MODERATE,
                            stringResource(R.string.create_ride_pace_moderate),
                            stringResource(R.string.create_ride_pace_moderate_hint)
                        ),
                        ChipOption<RideDifficulty?>(
                            RideDifficulty.HARD,
                            stringResource(R.string.create_ride_pace_hard),
                            stringResource(R.string.create_ride_pace_hard_hint)
                        ),
                    ),
                    selected = form.difficulty,
                    onSelect = { it?.let { pace -> onIntent(EditRideIntent.PaceSelected(pace)) } },
                )
            }

            // ------------------------------------------------ schedule
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PickerField(
                        label = stringResource(R.string.create_ride_date),
                        value = CreateRideUiMapper.date(form.date, locale),
                        placeholder = stringResource(R.string.create_ride_pick_date),
                        icon = R.drawable.ic_calendar,
                        onClick = { if (enabled) onIntent(EditRideIntent.DateFieldClicked) },
                        modifier = Modifier.weight(1f),
                    )
                    PickerField(
                        label = stringResource(R.string.create_ride_time),
                        value = CreateRideUiMapper.time(form.time, locale),
                        placeholder = stringResource(R.string.create_ride_pick_time),
                        icon = R.drawable.ic_clock,
                        onClick = { if (enabled) onIntent(EditRideIntent.TimeFieldClicked) },
                        modifier = Modifier.weight(1f),
                    )
                }
                InfoLine(
                    stringResource(
                        R.string.create_ride_time_zone_note,
                        CreateRideUiMapper.zoneName(form.timeZone, locale)
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.create_ride_duration), style = CreateRideText.label)
                Stepper(
                    value = form.durationMinutes?.let {
                        stringResource(
                            R.string.create_ride_duration_about,
                            CreateRideUiMapper.duration(it, resources)
                        )
                    } ?: stringResource(R.string.edit_ride_duration_unset),
                    onMinus = { onIntent(EditRideIntent.DurationStepped(-15)) },
                    onPlus = { onIntent(EditRideIntent.DurationStepped(15)) },
                    minusDescription = stringResource(R.string.create_ride_duration_less),
                    plusDescription = stringResource(R.string.create_ride_duration_more),
                    enabled = enabled,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.create_ride_group_size), style = CreateRideText.label)
                val max = form.maxParticipants
                Stepper(
                    value = if (max == null) stringResource(R.string.create_ride_no_limit)
                    else stringResource(R.string.create_ride_group_size_value, max),
                    onMinus = { onIntent(EditRideIntent.GroupSizeStepped(-1)) },
                    onPlus = { onIntent(EditRideIntent.GroupSizeStepped(1)) },
                    minusDescription = stringResource(R.string.create_ride_group_less),
                    plusDescription = stringResource(R.string.create_ride_group_more),
                    enabled = max != null && enabled,
                )
                if (state.participantCount > 1) {
                    Text(
                        stringResource(R.string.edit_ride_going_note, state.participantCount),
                        style = CreateRideText.small,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = max == null,
                            enabled = enabled,
                            role = Role.Switch,
                            onValueChange = { onIntent(EditRideIntent.NoLimitToggled(it)) },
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

            // ------------------------------------------------ who can join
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
                    selected = form.visibility,
                    onSelect = { onIntent(EditRideIntent.VisibilitySelected(it)) },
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
                    selected = form.joinPolicy,
                    onSelect = { onIntent(EditRideIntent.JoinPolicySelected(it)) },
                )
            }

            EditIssueList(issues)
        }
        StepBottomBar(
            primaryText = stringResource(
                if (state.isSaving) R.string.edit_ride_saving else R.string.edit_ride_save
            ),
            onPrimary = { onIntent(EditRideIntent.SaveClicked) },
            onSecondary = { onIntent(EditRideIntent.BackClicked) },
            secondaryText = stringResource(R.string.edit_ride_cancel),
            primaryIcon = null,
            isLoading = state.isSaving,
            enabled = state.isDirty && state.photoOp == null,
        )
    }
}

@Composable
private fun InfoLine(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = SteelGray,
            modifier = Modifier.size(18.dp)
        )
        Text(text, style = CreateRideText.small)
    }
}

/** Same look as the create flow's issue list, for [RideEditIssue]s. */
@Composable
private fun EditIssueList(issues: List<RideEditIssue>) {
    if (issues.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CoralRed.copy(alpha = 0.10f))
            .border(1.dp, CoralRed.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        issues.forEach { issue ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    painterResource(R.drawable.ic_alert),
                    contentDescription = null,
                    tint = CoralRed,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(EditRideUiMapper.issueText(issue)),
                    style = CreateRideText.body.copy(fontSize = 15.sp)
                )
            }
        }
    }
}

@Composable
private fun DiscardDialog(title: String, body: String, onDiscard: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        containerColor = KuroiBlack,
        title = {
            Text(
                title,
                style = CreateRideText.bodyStrong.copy(fontSize = CreateRideText.button.fontSize)
            )
        },
        text = {
            Text(body, style = CreateRideText.sub.copy(color = IceWhite))
        },
        confirmButton = {
            TextButton(onClick = onDiscard) {
                Text(
                    stringResource(R.string.edit_ride_discard_yes),
                    style = CreateRideText.link.copy(color = CoralRed)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onKeep) {
                Text(stringResource(R.string.edit_ride_discard_no), style = CreateRideText.link)
            }
        },
    )
}

@Composable
private fun LoadFailed(error: RemoteError, onBack: () -> Unit, onRetry: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        StepHeader(
            title = stringResource(R.string.edit_ride_title),
            subtitle = "",
            onBack = onBack,
            step = null
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                EditRideUiMapper.errorText(error, LocalContext.current.resources),
                style = CreateRideText.bodyStrong,
                textAlign = TextAlign.Center,
            )
            if (error != RemoteError.NotFound) {
                PrimaryButton(
                    text = stringResource(R.string.ride_details_retry),
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ---------------------------------------------------------------- previews

private fun previewState(): EditRideState {
    val ride = PreviewSamples.rideDetailsOrganizer
    val form = RideEditForm.from(ride)
    return EditRideState(rideId = ride.id, ride = ride, original = form, form = form)
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1500
)
@Composable
private fun EditRideScreenPreview() {
    TheRidersTheme { EditRideScreen(previewState(), onIntent = {}) }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1500
)
@Composable
private fun EditRideScreenIssuesPreview() {
    val state = previewState()
    val edited = state.form!!.copy(title = "N", maxParticipants = 2)
    TheRidersTheme {
        EditRideScreen(
            state.copy(
                form = edited,
                showIssues = true,
                issues = listOf(RideEditIssue.TITLE_TOO_SHORT, RideEditIssue.GROUP_BELOW_RIDERS),
            ),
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
private fun EditRideScreenFailedPreview() {
    TheRidersTheme {
        EditRideScreen(EditRideState(rideId = "r1", loadError = RemoteError.Network), onIntent = {})
    }
}
