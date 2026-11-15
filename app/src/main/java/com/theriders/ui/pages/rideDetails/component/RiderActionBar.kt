package com.theriders.ui.pages.rideDetails.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideStatus
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.PrimaryButton
import com.theriders.ui.pages.createRide.component.SecondaryButton
import com.theriders.ui.pages.rideDetails.contract.RideAction
import com.theriders.ui.pages.rideDetails.mapper.RideDetailsUiMapper
import com.theriders.ui.pages.rideDetails.reducer.RideDetailsReducer
import com.theriders.ui.pages.rideDetails.reducer.RiderButtonState
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.Teal

/** The rider's bottom bar: join / request / pending / going / full / log in, plus a one-line note. */
@Composable
fun RiderActionBar(
    ride: RideDetails,
    isGuest: Boolean,
    pendingAction: RideAction?,
    onJoin: () -> Unit,
    onLeave: () -> Unit,
    onCancelRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    val organizer = RideDetailsUiMapper.organizerFirstName(ride, resources)
    val state = RideDetailsReducer.riderState(ride, isGuest)
    val note = when (state) {
        RiderButtonState.CAN_JOIN -> stringResource(
            if (ride.status == RideStatus.ONGOING) R.string.ride_details_note_join_ongoing else R.string.ride_details_note_join
        )

        RiderButtonState.CAN_REQUEST -> stringResource(
            R.string.ride_details_note_request,
            organizer
        )

        RiderButtonState.GUEST -> stringResource(R.string.ride_details_note_guest)
        RiderButtonState.FULL -> stringResource(R.string.ride_details_note_full)
        RiderButtonState.PENDING -> stringResource(R.string.ride_details_note_pending, organizer)
        RiderButtonState.JOINED -> stringResource(
            R.string.ride_details_note_joined,
            RideDetailsUiMapper.waypointName(ride.route?.start, resources),
            RideDetailsUiMapper.meetTime(ride, locale),
        )

        RiderButtonState.REMOVED -> stringResource(R.string.ride_details_note_removed)
        RiderButtonState.CANCELLED -> stringResource(R.string.ride_details_note_cancelled)
        RiderButtonState.COMPLETED -> stringResource(R.string.ride_details_note_completed)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBlack)
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (state) {
            RiderButtonState.CAN_JOIN, RiderButtonState.GUEST -> PrimaryButton(
                text = stringResource(if (state == RiderButtonState.GUEST) R.string.ride_details_login_to_join else R.string.ride_details_join),
                onClick = onJoin,
                modifier = Modifier.fillMaxWidth(),
                isLoading = pendingAction == RideAction.JOIN,
            )

            RiderButtonState.CAN_REQUEST -> PrimaryButton(
                text = stringResource(R.string.ride_details_request),
                onClick = onJoin,
                modifier = Modifier.fillMaxWidth(),
                isLoading = pendingAction == RideAction.JOIN,
            )

            RiderButtonState.FULL -> PrimaryButton(
                text = stringResource(R.string.ride_details_full),
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
            )

            RiderButtonState.JOINED -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(
                    text = stringResource(R.string.ride_details_leave),
                    onClick = onLeave,
                    modifier = Modifier
                        .width(112.dp)
                        .height(56.dp),
                )
                StatusPill(
                    text = stringResource(R.string.ride_details_going),
                    highlighted = true,
                    modifier = Modifier.weight(1f),
                )
            }

            RiderButtonState.PENDING -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusPill(
                    text = stringResource(R.string.ride_details_request_sent),
                    highlighted = false,
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = stringResource(R.string.ride_details_cancel_request),
                    onClick = onCancelRequest,
                    modifier = Modifier.height(56.dp),
                )
            }

            RiderButtonState.REMOVED, RiderButtonState.CANCELLED, RiderButtonState.COMPLETED -> Unit
        }
        Text(note, style = CreateRideText.small, textAlign = TextAlign.Center)
    }
}

@Composable
private fun StatusPill(text: String, highlighted: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .height(56.dp)
            .clip(shape)
            .background(if (highlighted) Teal else KuroiBlack)
            .then(if (highlighted) Modifier else Modifier.border(1.dp, GraphiteSlate, shape)),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (highlighted) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text,
            style = CreateRideText.button.copy(color = if (highlighted) CyberCyan else CreateRideText.body.color)
        )
    }
}

// ---------------------------------------------------------------- previews

@Composable
private fun BarPreview(ride: RideDetails, isGuest: Boolean = false, pending: RideAction? = null) {
    TheRidersTheme {
        RiderActionBar(
            ride = ride,
            isGuest = isGuest,
            pendingAction = pending,
            onJoin = {},
            onLeave = {},
            onCancelRequest = {})
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RiderActionBarJoinPreview() = BarPreview(PreviewSamples.rideDetails)

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RiderActionBarJoiningPreview() =
    BarPreview(PreviewSamples.rideDetails, pending = RideAction.JOIN)

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RiderActionBarRequestPreview() =
    BarPreview(PreviewSamples.rideDetails.copy(joinPolicy = JoinPolicy.APPROVAL_REQUIRED))

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RiderActionBarPendingPreview() =
    BarPreview(PreviewSamples.rideDetails.copy(myStatus = ParticipationStatus.PENDING))

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RiderActionBarJoinedPreview() = BarPreview(PreviewSamples.rideDetailsJoined)

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RiderActionBarFullPreview() =
    BarPreview(PreviewSamples.rideDetails.copy(spotsLeft = 0, participantCount = 15))

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RiderActionBarGuestPreview() = BarPreview(PreviewSamples.rideDetails, isGuest = true)

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RiderActionBarCancelledPreview() =
    BarPreview(PreviewSamples.rideDetails.copy(status = RideStatus.CANCELLED))
