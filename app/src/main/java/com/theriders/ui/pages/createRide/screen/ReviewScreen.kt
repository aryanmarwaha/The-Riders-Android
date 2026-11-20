package com.theriders.ui.pages.createRide.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.model.createride.CreateRideStep
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideVisibility
import com.theriders.ui.pages.createRide.component.CardSurface
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.PrimaryButton
import com.theriders.ui.pages.createRide.component.StepHeader
import com.theriders.ui.pages.createRide.component.StepIntro
import com.theriders.ui.pages.createRide.contract.CreateRideIntent
import com.theriders.ui.pages.createRide.contract.CreateRideState
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.pages.rides.component.RideFeedCard
import com.theriders.ui.theme.contants.GraphiteSlate
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import com.theriders.domain.model.ride.Rider
import com.theriders.ui.pages.createRide.contract.PublishState

@Composable
fun ReviewScreen(state: CreateRideState, draft: RideDraft, onIntent: (CreateRideIntent) -> Unit) {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    val card = remember(draft, state.organizer, locale) {
        CreateRideUiMapper.previewCard(
            draft,
            state.organizer,
            resources,
            locale
        )
    }
    val publishing = state.publish.isCreating
    val onEdit: (CreateRideStep) -> Unit =
        { if (!publishing) onIntent(CreateRideIntent.EditStepClicked(it)) }

    Column(Modifier.fillMaxSize()) {
        StepHeader(
            title = stringResource(R.string.create_ride_review_title),
            subtitle = stringResource(R.string.create_ride_review_subtitle),
            onBack = { if (!publishing) onIntent(CreateRideIntent.BackClicked) },
            step = null,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            StepIntro(
                stringResource(R.string.create_ride_review_heading),
                stringResource(R.string.create_ride_review_sub)
            )
            RideFeedCard(
                ride = card,
                onClick = {},
                onBookmarkClick = {},
                modifier = Modifier.fillMaxWidth()
            )
            CardSurface {
                SummaryRow(
                    stringResource(R.string.create_ride_review_route),
                    CreateRideUiMapper.routeLine(draft, resources)
                ) { onEdit(CreateRideStep.ROUTE) }
                HorizontalDivider(color = GraphiteSlate)
                SummaryRow(
                    stringResource(R.string.create_ride_review_details),
                    CreateRideUiMapper.detailsLine(draft, resources)
                ) { onEdit(CreateRideStep.DETAILS) }
                HorizontalDivider(color = GraphiteSlate)
                SummaryRow(
                    stringResource(R.string.create_ride_review_when),
                    CreateRideUiMapper.whenLine(draft, resources, locale)
                ) { onEdit(CreateRideStep.SCHEDULE) }
                HorizontalDivider(color = GraphiteSlate)
                SummaryRow(
                    stringResource(R.string.create_ride_review_crew),
                    CreateRideUiMapper.crewLine(draft, resources)
                ) { onEdit(CreateRideStep.SCHEDULE) }
                HorizontalDivider(color = GraphiteSlate)
                SummaryRow(
                    stringResource(R.string.create_ride_review_chat),
                    CreateRideUiMapper.chatLine(draft, resources)
                ) { onEdit(CreateRideStep.CHAT) }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PrimaryButton(
                text = stringResource(if (publishing) R.string.create_ride_publishing else R.string.create_ride_publish),
                onClick = { onIntent(CreateRideIntent.PublishClicked) },
                modifier = Modifier.fillMaxWidth(),
                icon = R.drawable.ic_send,
                isLoading = publishing,
            )
            Text(
                stringResource(
                    if (draft.visibility == RideVisibility.PUBLIC) R.string.create_ride_publish_note else R.string.create_ride_publish_note_private
                ),
                style = CreateRideText.small,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, onEdit: () -> Unit) {
    val editLabel = stringResource(R.string.create_ride_edit_section, label.lowercase())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = editLabel, onClick = onEdit)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = CreateRideText.label)
            Text(value, style = CreateRideText.body)
        }
        Text(stringResource(R.string.create_ride_edit), style = CreateRideText.link)
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1180
)
@Composable
private fun ReviewScreenPreview() {
    TheRidersTheme {
        ReviewScreen(
            state = CreateRideState(
                draft = PreviewSamples.fullDraft,
                organizer = Rider("u1", "Aryan Marwaha")
            ),
            draft = PreviewSamples.fullDraft,
            onIntent = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1180
)
@Composable
private fun ReviewScreenPublishingPreview() {
    TheRidersTheme {
        ReviewScreen(
            state = CreateRideState(
                draft = PreviewSamples.fullDraft,
                publish = PublishState(isCreating = true)
            ),
            draft = PreviewSamples.fullDraft,
            onIntent = {},
        )
    }
}
