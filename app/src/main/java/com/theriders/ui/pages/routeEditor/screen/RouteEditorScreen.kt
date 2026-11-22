package com.theriders.ui.pages.routeEditor.screen

import android.content.res.Resources
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.ride.VehicleType
import com.theriders.domain.model.ride.toRouteEdit
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.PlaceSearchSheet
import com.theriders.ui.pages.createRide.component.RouteMap
import com.theriders.ui.pages.createRide.component.StepBottomBar
import com.theriders.ui.pages.createRide.component.StepHeader
import com.theriders.ui.pages.createRide.component.WaypointList
import com.theriders.ui.pages.createRide.contract.RouteStatus
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.pages.createRide.screen.RouteStatusRow
import com.theriders.ui.pages.routeEditor.contract.RouteEditorIntent
import com.theriders.ui.pages.routeEditor.contract.RouteEditorState
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.ObsidianBlack

/**
 * Full-screen route editor (map, status, start / stops / finish, place search). Stateless: the embedding screen owns
 * [state] and decides what [onDone] does.
 */
@Composable
fun RouteEditorScreen(
    state: RouteEditorState,
    title: String,
    subtitle: String,
    doneText: String,
    onIntent: (RouteEditorIntent) -> Unit,
    onClose: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        StepHeader(
            title = title,
            subtitle = subtitle,
            onBack = onClose,
            step = null,
            backIcon = R.drawable.ic_close,
            backDescription = stringResource(R.string.edit_route_close),
        )
        // The map sits outside the scrolling column so its pan/zoom gestures aren't taken by the scroll.
        RouteMap(
            start = state.start,
            stops = state.stops,
            end = state.end,
            route = state.route,
            onLongPress = { onIntent(RouteEditorIntent.MapLongPressed(it)) },
            contentDescription = stringResource(R.string.create_ride_long_press_tip),
            modifier = Modifier
                .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(24.dp)),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RouteStatusRow(
                state.status,
                state.route?.let { routeSummary(it, resources) },
                onRetry = { onIntent(RouteEditorIntent.RetryRouteClicked) },
            )
            WaypointList(
                start = state.start,
                stops = state.stops,
                end = state.end,
                onOpenSearch = { onIntent(RouteEditorIntent.SearchOpened(it)) },
                onRemoveStop = { onIntent(RouteEditorIntent.RemoveStopClicked(it)) },
            )
            Text(stringResource(R.string.create_ride_long_press_tip), style = CreateRideText.small)
        }
        StepBottomBar(
            primaryText = doneText,
            onPrimary = onDone,
            onSecondary = onClose,
            secondaryText = stringResource(R.string.edit_ride_cancel),
            primaryIcon = null,
            enabled = state.isReady,
        )
    }

    state.search?.let { search ->
        PlaceSearchSheet(
            search = search,
            isLocating = state.isLocating,
            onQueryChange = { onIntent(RouteEditorIntent.SearchQueryChanged(it)) },
            onPick = { onIntent(RouteEditorIntent.SuggestionPicked(it)) },
            onUseCurrentLocation = { onIntent(RouteEditorIntent.UseCurrentLocationClicked) },
            onDismiss = { onIntent(RouteEditorIntent.SearchClosed) },
        )
    }
}

/** "84 km · 2h 30m riding". */
fun routeSummary(route: ComputedRoute, resources: Resources): String =
    resources.getString(
        R.string.create_ride_route_summary,
        CreateRideUiMapper.distance(route.distanceMeters, resources),
        CreateRideUiMapper.duration(
            ((route.durationSeconds + 59) / 60).coerceAtLeast(1),
            resources
        ),
    )

// ---------------------------------------------------------------- previews

private fun previewState(): RouteEditorState =
    RouteEditorState.of(PreviewSamples.rideDetailsOrganizer.toRouteEdit()!!, VehicleType.MOTORCYCLE)

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun RouteEditorScreenPreview() {
    TheRidersTheme {
        RouteEditorScreen(
            previewState(),
            "Edit route",
            "Sunday Nandi Hills run",
            "Use this route",
            {},
            {},
            {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun RouteEditorScreenComputingPreview() {
    val state = previewState().let { it.copy(route = null, status = RouteStatus.Computing(it.key)) }
    TheRidersTheme {
        RouteEditorScreen(
            state,
            "Edit route",
            "Sunday Nandi Hills run",
            "Use this route",
            {},
            {},
            {})
    }
}
