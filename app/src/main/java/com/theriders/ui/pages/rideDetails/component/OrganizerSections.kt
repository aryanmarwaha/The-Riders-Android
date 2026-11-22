package com.theriders.ui.pages.rideDetails.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.model.ride.Participant
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideStatus
import com.theriders.ui.pages.createRide.component.CardSurface
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.PrimaryButton
import com.theriders.ui.pages.rideDetails.contract.RideAction
import com.theriders.ui.pages.rideDetails.mapper.RideDetailsUiMapper
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.Teal
import java.time.Duration
import java.time.Instant

/**
 * The organizer's controls: status line, Start (from 60 min before the meet-up) or Complete, plus Edit / Cancel
 * while the ride is still scheduled.
 */
@Composable
fun ManageRideCard(
    ride: RideDetails,
    now: Instant,
    pendingAction: RideAction?,
    onStart: () -> Unit,
    onComplete: () -> Unit,
    onEdit: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val canStart = ride.canStartAt(now)
    val (title, hint) = when (ride.status) {
        RideStatus.ONGOING -> {
            val started = ride.startedAt
            (if (started != null) stringResource(
                R.string.ride_details_in_progress_since,
                RideDetailsUiMapper.relative(started, now)
            )
            else stringResource(R.string.ride_details_in_progress)) to stringResource(R.string.ride_details_in_progress_hint)
        }

        RideStatus.COMPLETED -> stringResource(R.string.ride_details_done) to stringResource(R.string.ride_details_done_hint)
        RideStatus.CANCELLED -> stringResource(R.string.ride_details_cancelled) to stringResource(R.string.ride_details_cancelled_hint)
        else ->
            if (canStart) stringResource(
                R.string.ride_details_start_soon,
                RideDetailsUiMapper.relative(ride.startsAt, now)
            ) to
                    stringResource(R.string.ride_details_start_soon_hint)
            else stringResource(
                R.string.ride_details_starts_in,
                RideDetailsUiMapper.relative(ride.startsAt, now)
            ) to
                    stringResource(R.string.ride_details_start_hint)
    }
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Teal)
            .border(BorderStroke(1.5.dp, CyberCyan), shape)
            .padding(16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_clock),
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(18.dp)
            )
            Text(title, style = CreateRideText.bodyStrong.copy(fontSize = 16.sp))
        }
        Text(hint, style = CreateRideText.body.copy(fontSize = 14.sp, color = Color(0xFFB9C2CE)))
        Text(
            RideDetailsUiMapper.meetTime(ride, locale),
            style = CreateRideText.small,
        )
        when (ride.status) {
            RideStatus.SCHEDULED -> {
                PrimaryButton(
                    text = stringResource(R.string.ride_details_start),
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canStart,
                    isLoading = pendingAction == RideAction.START,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ManageOutlineButton(
                        stringResource(R.string.ride_details_edit),
                        IceWhite,
                        onEdit,
                        Modifier.weight(1f)
                    )
                    ManageOutlineButton(
                        stringResource(R.string.ride_details_cancel_ride),
                        Color(0xFFFF8A8A),
                        onCancel,
                        Modifier.weight(1f),
                        isLoading = pendingAction == RideAction.CANCEL,
                    )
                }
            }

            RideStatus.ONGOING -> PrimaryButton(
                text = stringResource(R.string.ride_details_complete),
                onClick = onComplete,
                modifier = Modifier.fillMaxWidth(),
                isLoading = pendingAction == RideAction.COMPLETE,
            )

            else -> Unit
        }
    }
}

@Composable
private fun ManageOutlineButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !isLoading,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFF2F5361)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        // The default 24dp side padding squeezed "Cancel ride" in a half-width button.
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        if (isLoading) CircularProgressIndicator(
            color = color,
            strokeWidth = 2.dp,
            modifier = Modifier.size(16.dp)
        )
        else Text(
            text,
            style = CreateRideText.bodyStrong.copy(fontSize = 15.sp, color = color),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Pending join requests with approve / decline (organizer). */
@Composable
fun JoinRequestsSection(
    requests: List<Participant>,
    respondingTo: Set<String>,
    now: Instant,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (requests.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(R.string.ride_details_requests), style = CreateRideText.label)
            Text(
                requests.size.toString(),
                style = CreateRideText.label.copy(color = ObsidianBlack, letterSpacing = 0.sp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(CoralRed)
                    .padding(horizontal = 8.dp, vertical = 1.dp),
            )
        }
        CardSurface {
            requests.forEachIndexed { index, request ->
                if (index > 0) HorizontalDivider(color = GraphiteSlate)
                val name = request.displayName?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.ride_details_rider_unnamed)
                val busy = request.userId in respondingTo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Avatar(request.userId, name, size = 36)
                    Column(Modifier.weight(1f)) {
                        Text(
                            name,
                            style = CreateRideText.bodyStrong.copy(fontSize = 16.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        request.requestedAt?.let {
                            Text(
                                stringResource(
                                    R.string.ride_details_asked,
                                    RideDetailsUiMapper.relative(it, now)
                                ),
                                style = CreateRideText.small,
                            )
                        }
                    }
                    if (busy) {
                        CircularProgressIndicator(
                            color = CyberCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        IconButton(
                            onClick = { onReject(request.userId) },
                            modifier = Modifier
                                .size(44.dp)
                                .border(1.dp, GraphiteSlate, RoundedCornerShape(14.dp)),
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(
                                    R.string.ride_details_decline,
                                    name
                                ),
                                tint = IceWhite,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ElectricCyan),
                        ) {
                            IconButton(
                                onClick = { onApprove(request.userId) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_check),
                                    contentDescription = stringResource(
                                        R.string.ride_details_approve,
                                        name
                                    ),
                                    tint = ObsidianBlack,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- previews

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun ManageRideCardScheduledPreview() {
    TheRidersTheme {
        ManageRideCard(
            ride = PreviewSamples.rideDetailsOrganizer,
            now = Instant.now(),
            pendingAction = null,
            onStart = {}, onComplete = {}, onEdit = {}, onCancel = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun ManageRideCardStartWindowPreview() {
    val ride = PreviewSamples.rideDetailsOrganizer
    TheRidersTheme {
        ManageRideCard(
            ride = ride,
            now = ride.startsAt.minus(Duration.ofMinutes(25)),
            pendingAction = RideAction.START,
            onStart = {}, onComplete = {}, onEdit = {}, onCancel = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun ManageRideCardOngoingPreview() {
    val ride = PreviewSamples.rideDetailsOrganizer.copy(
        status = RideStatus.ONGOING,
        startedAt = Instant.now().minus(Duration.ofMinutes(72))
    )
    TheRidersTheme {
        ManageRideCard(
            ride = ride,
            now = Instant.now(),
            pendingAction = null,
            onStart = {}, onComplete = {}, onEdit = {}, onCancel = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun ManageRideCardCancelledPreview() {
    TheRidersTheme {
        ManageRideCard(
            ride = PreviewSamples.rideDetailsOrganizer.copy(status = RideStatus.CANCELLED),
            now = Instant.now(),
            pendingAction = null,
            onStart = {}, onComplete = {}, onEdit = {}, onCancel = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun JoinRequestsSectionPreview() {
    TheRidersTheme {
        JoinRequestsSection(
            requests = PreviewSamples.joinRequests,
            respondingTo = setOf(PreviewSamples.joinRequests.last().userId),
            now = Instant.now(),
            onApprove = {},
            onReject = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}
