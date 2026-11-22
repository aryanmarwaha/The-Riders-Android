package com.theriders.ui.pages.rideDetails.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideStatus
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.PrimaryButton
import com.theriders.ui.pages.createRide.component.StepHeader
import com.theriders.ui.pages.rideDetails.component.AboutSection
import com.theriders.ui.pages.rideDetails.component.AddChatCard
import com.theriders.ui.pages.rideDetails.component.ChatCard
import com.theriders.ui.pages.rideDetails.component.ChatLinkSheet
import com.theriders.ui.pages.rideDetails.component.ConfirmSheet
import com.theriders.ui.pages.rideDetails.component.JoinRequestsSection
import com.theriders.ui.pages.rideDetails.component.ManageRideCard
import com.theriders.ui.pages.rideDetails.component.OrganizerRow
import com.theriders.ui.pages.rideDetails.component.RideCover
import com.theriders.ui.pages.rideDetails.component.RideStatsRow
import com.theriders.ui.pages.rideDetails.component.RideTitleBlock
import com.theriders.ui.pages.rideDetails.component.RiderActionBar
import com.theriders.ui.pages.rideDetails.component.RidersCard
import com.theriders.ui.pages.rideDetails.component.RouteSection
import com.theriders.ui.pages.rideDetails.contract.RideAction
import com.theriders.ui.pages.rideDetails.contract.RideDetailsIntent
import com.theriders.ui.pages.rideDetails.contract.RideDetailsState
import com.theriders.ui.pages.rideDetails.mapper.RideDetailsUiMapper
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ObsidianBlack
import java.time.Duration
import java.time.Instant

/**
 * Stateless ride details: riders see the join bar at the bottom; the organizer sees the manage card and join
 * requests instead. Pull to refresh.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideDetailsScreen(
    state: RideDetailsState,
    onIntent: (RideDetailsIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val ride = state.ride
    Box(modifier
        .fillMaxSize()
        .background(ObsidianBlack)) {
        when {
            ride != null -> RideDetailsContent(state, ride, onIntent)
            state.loadError != null ->
                LoadFailed(
                    state.loadError,
                    onBack = { onIntent(RideDetailsIntent.BackClicked) },
                    onRetry = { onIntent(RideDetailsIntent.Retry) })

            else -> CircularProgressIndicator(
                color = CyberCyan,
                modifier = Modifier
                    .size(32.dp)
                    .align(Alignment.Center)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RideDetailsContent(
    state: RideDetailsState,
    ride: RideDetails,
    onIntent: (RideDetailsIntent) -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        val resources = LocalContext.current.resources
        val (chipText, chipTone) = RideDetailsUiMapper.coverChip(ride, state.now, resources)

        Column(Modifier.fillMaxSize()) {
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onIntent(RideDetailsIntent.Refresh) },
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                ) {
                    RideCover(
                        images = ride.images,
                        chipText = chipText,
                        chipTone = chipTone,
                        isBookmarked = ride.isBookmarked,
                        showBookmark = !ride.isOrganizer,
                        onBack = { onIntent(RideDetailsIntent.BackClicked) },
                        onShare = { onIntent(RideDetailsIntent.ShareClicked) },
                        onBookmark = { onIntent(RideDetailsIntent.BookmarkClicked) },
                        height = if (ride.isOrganizer) 220.dp else 280.dp,
                    )
                    Column(
                        Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        RideTitleBlock(ride)
                        if (ride.isOrganizer) {
                            ManageRideCard(
                                ride = ride,
                                now = state.now,
                                pendingAction = state.pendingAction,
                                onStart = { onIntent(RideDetailsIntent.StartClicked) },
                                onComplete = { onIntent(RideDetailsIntent.CompleteClicked) },
                                onEdit = { onIntent(RideDetailsIntent.EditClicked) },
                                onCancel = { onIntent(RideDetailsIntent.CancelRideClicked) },
                            )
                            JoinRequestsSection(
                                requests = state.requests,
                                respondingTo = state.respondingTo,
                                now = state.now,
                                onApprove = { onIntent(RideDetailsIntent.ApproveClicked(it)) },
                                onReject = { onIntent(RideDetailsIntent.RejectClicked(it)) },
                            )
                        }
                        RideStatsRow(ride)
                        if (!ride.isOrganizer) OrganizerRow(
                            ride,
                            onClick = { onIntent(RideDetailsIntent.RiderClicked(ride.organizer.userId)) })
                        RidersCard(
                            ride = ride,
                            riders = state.riders,
                            expanded = state.ridersExpanded,
                            onToggleExpanded = { onIntent(RideDetailsIntent.RidersExpandToggled) },
                            onRiderClick = { onIntent(RideDetailsIntent.RiderClicked(it)) },
                        )
                        ride.description?.let { AboutSection(it) }
                        RouteSection(
                            ride,
                            onOpenMaps = { onIntent(RideDetailsIntent.OpenMapsClicked) })
                        if (ride.conversationId != null) {
                            ChatCard(
                                title = ride.title,
                                isOrganizer = ride.isOrganizer,
                                onOpen = { onIntent(RideDetailsIntent.OpenChatClicked) })
                        } else if (state.canAddChat) {
                            AddChatCard(onAdd = { onIntent(RideDetailsIntent.AddChatClicked) })
                        }
                    }
                }
            }
            if (!ride.isOrganizer) {
                RiderActionBar(
                    ride = ride,
                    isGuest = state.isGuest,
                    pendingAction = state.pendingAction,
                    onJoin = { onIntent(RideDetailsIntent.JoinClicked) },
                    onLeave = { onIntent(RideDetailsIntent.LeaveClicked) },
                    onCancelRequest = { onIntent(RideDetailsIntent.CancelRequestClicked) },
                    modifier = Modifier.navigationBarsPadding(),
                )
            }
        }

        state.chatSheet?.let { sheet ->
            ChatLinkSheet(
                sheet = sheet,
                onCreate = { onIntent(RideDetailsIntent.CreateChatOptionClicked) },
                onAttach = { onIntent(RideDetailsIntent.AttachChatOptionClicked) },
                onPick = { onIntent(RideDetailsIntent.AdminChatPicked(it)) },
                onRetry = { onIntent(RideDetailsIntent.RetryAdminChatsClicked) },
                onConfirm = { onIntent(RideDetailsIntent.ChatLinkConfirmed) },
                onDismiss = { onIntent(RideDetailsIntent.ChatSheetDismissed) },
            )
        }

        state.confirm?.let { kind ->
            ConfirmSheet(
                kind = kind,
                ride = ride,
                onConfirm = { onIntent(RideDetailsIntent.ConfirmAccepted) },
                onDismiss = { onIntent(RideDetailsIntent.ConfirmDismissed) },
            )
        }
    }
}

@Composable
private fun LoadFailed(error: RemoteError, onBack: () -> Unit, onRetry: () -> Unit) {
    Column(Modifier
        .fillMaxSize()
        .statusBarsPadding()) {
        StepHeader(title = "", subtitle = "", onBack = onBack, step = null)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(if (error == RemoteError.NotFound) R.string.ride_details_not_found else R.string.ride_details_load_failed),
                style = CreateRideText.bodyStrong,
                textAlign = TextAlign.Center,
            )
            if (error != RemoteError.NotFound) {
                Text(
                    RideDetailsUiMapper.errorText(error, LocalContext.current.resources),
                    style = CreateRideText.sub,
                    textAlign = TextAlign.Center,
                )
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

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1480
)
@Composable
private fun RideDetailsRiderPreview() {
    TheRidersTheme {
        RideDetailsScreen(
            state = RideDetailsState(
                rideId = "r1",
                ride = PreviewSamples.rideDetails,
                isGuest = false,
                now = Instant.now()
            ),
            onIntent = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1480
)
@Composable
private fun RideDetailsJoinedPreview() {
    TheRidersTheme {
        RideDetailsScreen(
            state = RideDetailsState(
                rideId = "r1",
                ride = PreviewSamples.rideDetailsJoined.copy(isBookmarked = true),
                isGuest = false,
                now = Instant.now(),
                riders = PreviewSamples.riders,
            ),
            onIntent = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1480
)
@Composable
private fun RideDetailsGuestPreview() {
    TheRidersTheme {
        RideDetailsScreen(
            state = RideDetailsState(
                rideId = "r1",
                ride = PreviewSamples.rideDetails,
                isGuest = true,
                now = Instant.now()
            ),
            onIntent = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1500
)
@Composable
private fun RideDetailsOrganizerPreview() {
    val ride = PreviewSamples.rideDetailsOrganizer
    TheRidersTheme {
        RideDetailsScreen(
            state = RideDetailsState(
                rideId = "r1",
                ride = ride,
                isGuest = false,
                now = ride.startsAt.minus(Duration.ofMinutes(25)),
                riders = PreviewSamples.riders,
                requests = PreviewSamples.joinRequests,
            ),
            onIntent = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 1300
)
@Composable
private fun RideDetailsOrganizerOngoingPreview() {
    val ride = PreviewSamples.rideDetailsOrganizer.copy(
        status = RideStatus.ONGOING,
        startedAt = Instant.now().minus(Duration.ofMinutes(40))
    )
    TheRidersTheme {
        RideDetailsScreen(
            state = RideDetailsState(
                rideId = "r1",
                ride = ride,
                isGuest = false,
                now = Instant.now(),
                pendingAction = RideAction.COMPLETE
            ),
            onIntent = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun RideDetailsLoadingPreview() {
    TheRidersTheme { RideDetailsScreen(state = RideDetailsState(rideId = "r1"), onIntent = {}) }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun RideDetailsErrorPreview() {
    TheRidersTheme {
        RideDetailsScreen(
            state = RideDetailsState(
                rideId = "r1",
                loadError = RemoteError.Network
            ), onIntent = {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun RideDetailsNotFoundPreview() {
    TheRidersTheme {
        RideDetailsScreen(
            state = RideDetailsState(
                rideId = "r1",
                loadError = RemoteError.NotFound
            ), onIntent = {})
    }
}
