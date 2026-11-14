package com.theriders.ui.pages.createRide.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.model.createride.DraftIssue
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.VehicleType
import com.theriders.ui.pages.createRide.component.ChipChoice
import com.theriders.ui.pages.createRide.component.ChipOption
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.IssueList
import com.theriders.ui.pages.createRide.component.PhotoStrip
import com.theriders.ui.pages.createRide.component.SectionLabel
import com.theriders.ui.pages.createRide.component.SegmentOption
import com.theriders.ui.pages.createRide.component.SegmentedPicker
import com.theriders.ui.pages.createRide.component.StepBottomBar
import com.theriders.ui.pages.createRide.component.StepHeader
import com.theriders.ui.pages.createRide.component.StepIntro
import com.theriders.ui.pages.createRide.contract.CreateRideIntent
import com.theriders.ui.pages.createRide.contract.CreateRideState
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.SteelGray
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples

@Composable
fun DetailsStepScreen(
    state: CreateRideState,
    draft: RideDraft,
    onIntent: (CreateRideIntent) -> Unit
) {
    val titleError =
        state.issues.any { it == DraftIssue.TITLE_TOO_SHORT || it == DraftIssue.TITLE_TOO_LONG }
    Column(Modifier.fillMaxSize()) {
        StepHeader(
            title = stringResource(R.string.create_ride_title),
            subtitle = stringResource(
                R.string.create_ride_step_of,
                2,
                stringResource(R.string.create_ride_step_details)
            ),
            onBack = { onIntent(CreateRideIntent.BackClicked) },
            step = 2,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            StepIntro(
                stringResource(R.string.create_ride_details_heading),
                stringResource(R.string.create_ride_details_sub)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(
                    stringResource(R.string.create_ride_photos),
                    trailing = stringResource(R.string.create_ride_photos_count, draft.photos.size),
                )
                PhotoStrip(
                    photos = draft.photos,
                    isImporting = state.isImportingPhotos,
                    onAdd = { onIntent(CreateRideIntent.AddPhotosClicked) },
                    onRemove = { onIntent(CreateRideIntent.RemovePhotoClicked(it)) },
                    onMakeCover = { onIntent(CreateRideIntent.MakeCoverClicked(it)) },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.create_ride_name_label), style = CreateRideText.label)
                RideTextField(
                    value = draft.title,
                    onValueChange = { onIntent(CreateRideIntent.TitleChanged(it)) },
                    placeholder = stringResource(R.string.create_ride_name_placeholder),
                    isError = titleError,
                    singleLine = true,
                )
                Text(
                    stringResource(R.string.create_ride_name_counter, draft.title.length),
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
                    value = draft.description,
                    onValueChange = { onIntent(CreateRideIntent.DescriptionChanged(it)) },
                    placeholder = stringResource(R.string.create_ride_about_placeholder),
                    isError = DraftIssue.DESCRIPTION_TOO_LONG in state.issues,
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
                    selected = draft.vehicleType,
                    onSelect = { onIntent(CreateRideIntent.VehicleSelected(it)) },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.create_ride_pace), style = CreateRideText.label)
                ChipChoice(
                    options = listOf(
                        ChipOption(
                            RideDifficulty.EASY,
                            stringResource(R.string.create_ride_pace_easy),
                            stringResource(R.string.create_ride_pace_easy_hint)
                        ),
                        ChipOption(
                            RideDifficulty.MODERATE,
                            stringResource(R.string.create_ride_pace_moderate),
                            stringResource(R.string.create_ride_pace_moderate_hint)
                        ),
                        ChipOption(
                            RideDifficulty.HARD,
                            stringResource(R.string.create_ride_pace_hard),
                            stringResource(R.string.create_ride_pace_hard_hint)
                        ),
                    ),
                    selected = draft.difficulty,
                    onSelect = { onIntent(CreateRideIntent.PaceSelected(it)) },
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

@Composable
internal fun RideTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isError: Boolean,
    singleLine: Boolean,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, style = CreateRideText.body.copy(color = SteelGray)) },
        singleLine = singleLine,
        isError = isError,
        textStyle = CreateRideText.body.copy(fontSize = if (singleLine) CreateRideText.button.fontSize else CreateRideText.body.fontSize),
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = KuroiBlack,
            unfocusedContainerColor = KuroiBlack,
            errorContainerColor = KuroiBlack,
            focusedBorderColor = CyberCyan,
            unfocusedBorderColor = GraphiteSlate,
            errorBorderColor = CoralRed,
            cursorColor = CyberCyan,
        ),
    )
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1040
)
@Composable
private fun DetailsStepScreenPreview() {
    TheRidersTheme {
        DetailsStepScreen(
            state = CreateRideState(draft = PreviewSamples.fullDraft),
            draft = PreviewSamples.fullDraft,
            onIntent = {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1040
)
@Composable
private fun DetailsStepScreenEmptyPreview() {
    val draft = PreviewSamples.emptyDraft.copy(vehicleType = VehicleType.BICYCLE)
    TheRidersTheme {
        DetailsStepScreen(
            state = CreateRideState(draft = draft, issues = listOf(DraftIssue.TITLE_TOO_SHORT)),
            draft = draft,
            onIntent = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RideTextFieldPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RideTextField(
                value = "Sunday Nandi Hills run",
                onValueChange = {},
                placeholder = "Ride name",
                isError = false,
                singleLine = true
            )
            RideTextField(
                value = "",
                onValueChange = {},
                placeholder = "e.g. Sunday Nandi Hills run",
                isError = true,
                singleLine = true
            )
        }
    }
}
