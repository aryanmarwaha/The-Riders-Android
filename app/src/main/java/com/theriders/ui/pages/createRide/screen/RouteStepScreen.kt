package com.theriders.ui.pages.createRide.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.model.createride.RideDraft
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.IssueList
import com.theriders.ui.pages.createRide.component.RouteMap
import com.theriders.ui.pages.createRide.component.StepBottomBar
import com.theriders.ui.pages.createRide.component.StepHeader
import com.theriders.ui.pages.createRide.component.StepIntro
import com.theriders.ui.pages.createRide.component.WaypointList
import com.theriders.ui.pages.createRide.contract.CreateRideIntent
import com.theriders.ui.pages.createRide.contract.CreateRideState
import com.theriders.ui.pages.createRide.contract.RouteStatus
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.DraftIssue

@Composable
fun RouteStepScreen(
    state: CreateRideState,
    draft: RideDraft,
    onIntent: (CreateRideIntent) -> Unit
) {
    val resources = LocalContext.current.resources
    Column(Modifier.fillMaxSize()) {
        StepHeader(
            title = stringResource(R.string.create_ride_title),
            subtitle = stringResource(
                R.string.create_ride_step_of,
                1,
                stringResource(R.string.create_ride_step_route)
            ),
            onBack = { onIntent(CreateRideIntent.BackClicked) },
            step = 1,
            backIcon = R.drawable.ic_close,
            backDescription = stringResource(R.string.create_ride_close),
        )
        // The map sits outside the scrolling column so its pan/zoom gestures aren't taken by the scroll.
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StepIntro(
                stringResource(R.string.create_ride_route_heading),
                stringResource(R.string.create_ride_route_sub)
            )
            RouteMap(
                start = draft.start,
                stops = draft.stops,
                end = draft.end,
                route = draft.route,
                onLongPress = { onIntent(CreateRideIntent.MapLongPressed(it)) },
                contentDescription = stringResource(R.string.create_ride_long_press_tip),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(24.dp)),
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RouteStatusRow(
                state.route,
                CreateRideUiMapper.routeSummary(draft, resources),
                onRetry = { onIntent(CreateRideIntent.RetryRouteClicked) })
            WaypointList(
                draft = draft,
                onOpenSearch = { onIntent(CreateRideIntent.SearchOpened(it)) },
                onRemoveStop = { onIntent(CreateRideIntent.RemoveStopClicked(it)) },
            )
            Text(stringResource(R.string.create_ride_long_press_tip), style = CreateRideText.small)
            IssueList(state.issues)
        }
        StepBottomBar(
            primaryText = stringResource(R.string.create_ride_continue),
            onPrimary = { onIntent(CreateRideIntent.ContinueClicked) },
        )
    }
}

@Composable
internal fun RouteStatusRow(status: RouteStatus, summary: String?, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (status) {
            is RouteStatus.Computing -> {
                CircularProgressIndicator(
                    color = CyberCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    stringResource(R.string.create_ride_route_computing),
                    style = CreateRideText.small
                )
            }

            is RouteStatus.Failed -> {
                Icon(
                    painterResource(R.drawable.ic_alert),
                    contentDescription = null,
                    tint = CoralRed,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(CreateRideUiMapper.errorText(status.error)),
                    style = CreateRideText.small,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRetry) {
                    Text(
                        stringResource(R.string.create_ride_route_retry),
                        style = CreateRideText.link
                    )
                }
            }

            RouteStatus.Idle -> if (summary != null) {
                Icon(
                    painterResource(R.drawable.ic_route),
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(summary, style = CreateRideText.body)
            }
        }
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun RouteStepScreenPreview() {
    TheRidersTheme {
        RouteStepScreen(
            state = CreateRideState(draft = PreviewSamples.fullDraft),
            draft = PreviewSamples.fullDraft,
            onIntent = {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun RouteStepScreenEmptyWithIssuesPreview() {
    val draft = PreviewSamples.emptyDraft
    TheRidersTheme {
        RouteStepScreen(
            state = CreateRideState(
                draft = draft,
                issues = listOf(DraftIssue.START_MISSING, DraftIssue.END_MISSING)
            ),
            draft = draft,
            onIntent = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RouteStatusRowPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            RouteStatusRow(RouteStatus.Computing("k"), summary = null, onRetry = {})
            RouteStatusRow(
                RouteStatus.Failed("k", CreateRideError.NoRoute),
                summary = null,
                onRetry = {})
            RouteStatusRow(RouteStatus.Idle, summary = "61.2 km · 1h 30m riding", onRetry = {})
        }
    }
}
