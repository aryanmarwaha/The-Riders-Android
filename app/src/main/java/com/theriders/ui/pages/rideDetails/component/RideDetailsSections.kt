package com.theriders.ui.pages.rideDetails.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.ride.Participant
import com.theriders.domain.model.ride.ParticipantRole
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.WaypointKind
import com.theriders.ui.pages.createRide.component.CardSurface
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.RouteMap
import com.theriders.ui.pages.rides.component.RiderAvatarStack
import com.theriders.ui.pages.rides.mapper.RidesUiMapper
import com.theriders.ui.pages.rides.model.AvatarUiModel
import com.theriders.ui.pages.rideDetails.mapper.RideDetailsUiMapper
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.AvatarPalette
import com.theriders.ui.theme.contants.ChipScrim
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.SpotsGreen
import com.theriders.ui.theme.contants.Teal
import kotlin.math.abs

/** Date line, title and start → finish. */
@Composable
fun RideTitleBlock(ride: RideDetails, modifier: Modifier = Modifier) {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            RideDetailsUiMapper.dateLine(ride, locale),
            style = CreateRideText.label.copy(color = CyberCyan, letterSpacing = 1.sp),
        )
        Text(
            ride.title,
            style = CreateRideText.heading,
            modifier = Modifier.semantics { heading() })
        RideDetailsUiMapper.routeLine(ride, resources)?.let { line ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_map_pin),
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(line, style = CreateRideText.sub)
            }
        }
    }
}

/** Distance · duration · pace · vehicle. */
@Composable
fun RideStatsRow(ride: RideDetails, modifier: Modifier = Modifier) {
    val resources = LocalContext.current.resources
    val stats = listOf(
        RideDetailsUiMapper.distance(ride, resources) to R.string.ride_details_stat_distance,
        RideDetailsUiMapper.duration(ride, resources) to R.string.ride_details_stat_duration,
        RideDetailsUiMapper.pace(ride, resources) to R.string.ride_details_stat_pace,
        RideDetailsUiMapper.vehicle(ride, resources) to R.string.ride_details_stat_vehicle,
    )
    CardSurface(modifier) {
        Row(Modifier.fillMaxWidth()) {
            stats.forEachIndexed { index, (value, label) ->
                if (index > 0) Box(
                    Modifier
                        .padding(vertical = 10.dp)
                        .size(width = 1.dp, height = 36.dp)
                        .background(GraphiteSlate)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        value,
                        style = CreateRideText.bodyStrong,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(stringResource(label), style = CreateRideText.small.copy(fontSize = 12.sp))
                }
            }
        }
    }
}

/** Organizer's avatar, name and how joining works (riders' view). */
@Composable
fun OrganizerRow(ride: RideDetails, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val resources = LocalContext.current.resources
    val name = RideDetailsUiMapper.organizerName(ride, resources)
    Row(
        modifier.then(
            if (onClick != null) Modifier.clickable(
                role = Role.Button,
                onClick = onClick
            ) else Modifier
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Avatar(userId = ride.organizer.userId, name = name, size = 44)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, style = CreateRideText.bodyStrong.copy(fontSize = 16.sp))
            Text(
                stringResource(
                    R.string.ride_details_organizer,
                    stringResource(
                        if (ride.joinPolicy == JoinPolicy.OPEN) R.string.ride_details_policy_open else R.string.ride_details_policy_approval
                    ),
                ),
                style = CreateRideText.small,
            )
        }
    }
}

/**
 * Who's going: avatars, count, spots bar and (for logged-in viewers) the rider list, 5 at a time with
 * See all / Show less.
 */
@Composable
fun RidersCard(
    ride: RideDetails,
    riders: List<Participant>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier,
    onRiderClick: (userId: String) -> Unit = {},
) {
    val resources = LocalContext.current.resources
    val avatars = ride.ridersPreview.map {
        AvatarUiModel(
            it.userId,
            RidesUiMapper.initials(it.displayName),
            abs(it.userId.hashCode()) % RidesUiMapper.AVATAR_COLOR_COUNT
        )
    }
    val shown = if (expanded) riders else riders.take(COLLAPSED_RIDERS)
    CardSurface(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ride.maxParticipants?.let {
                        stringResource(
                            R.string.ride_details_riders_of,
                            ride.participantCount,
                            it
                        )
                    }
                        ?: stringResource(
                            R.string.ride_details_riders_count,
                            ride.participantCount
                        ),
                    style = CreateRideText.label,
                    modifier = Modifier.weight(1f),
                )
                if (riders.size > COLLAPSED_RIDERS) {
                    TextButton(onClick = onToggleExpanded) {
                        Text(
                            stringResource(if (expanded) R.string.ride_details_show_less else R.string.ride_details_see_all),
                            style = CreateRideText.link,
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RiderAvatarStack(
                    avatars = avatars,
                    extraRiders = (ride.participantCount - avatars.size).coerceAtLeast(0),
                    size = 32.dp,
                )
                Column {
                    Text(
                        RideDetailsUiMapper.ridersLine(ride, resources),
                        style = CreateRideText.bodyStrong.copy(fontSize = 16.sp)
                    )
                    Text(
                        RideDetailsUiMapper.spotsLine(ride, resources),
                        style = CreateRideText.small
                    )
                }
            }
            RideDetailsUiMapper.fill(ride)?.let { fill ->
                val label = stringResource(
                    R.string.ride_details_spots_bar,
                    ride.participantCount,
                    ride.maxParticipants ?: 0
                )
                LinearProgressIndicator(
                    progress = { fill },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .semantics { contentDescription = label },
                    color = CyberCyan,
                    trackColor = GraphiteSlate,
                )
            }
            if (shown.isNotEmpty()) {
                Column {
                    shown.forEachIndexed { index, rider ->
                        if (index > 0) HorizontalDivider(color = GraphiteSlate)
                        RiderRow(
                            rider,
                            isMe = ride.isOrganizer && rider.role == ParticipantRole.ORGANIZER,
                            onClick = { onRiderClick(rider.userId) },
                        )
                    }
                }
            }
        }
    }
}

private const val COLLAPSED_RIDERS = 5

@Composable
private fun RiderRow(rider: Participant, isMe: Boolean, onClick: () -> Unit) {
    val name = rider.displayName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.ride_details_rider_unnamed)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(
                if (isMe) Modifier else Modifier.clickable(
                    role = Role.Button,
                    onClick = onClick
                )
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(rider.userId, name, size = 36)
        Text(
            name,
            style = CreateRideText.body,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (rider.role == ParticipantRole.ORGANIZER) {
            Text(
                stringResource(if (isMe) R.string.ride_details_tag_you_organizer else R.string.ride_details_tag_organizer),
                style = CreateRideText.label.copy(color = CyberCyan, letterSpacing = 0.8.sp),
            )
        }
    }
}

/** Initials on a colour picked from the user id (same palette as Home). */
@Composable
fun Avatar(userId: String, name: String, size: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(AvatarPalette[abs(userId.hashCode()) % AvatarPalette.size]),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            RidesUiMapper.initials(name),
            style = CreateRideText.label.copy(
                color = Color.White,
                fontSize = (size / 3).sp,
                letterSpacing = 0.sp
            ),
        )
    }
}

@Composable
fun AboutSection(description: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.ride_details_about), style = CreateRideText.label)
        Text(description, style = CreateRideText.body.copy(lineHeight = 23.sp))
    }
}

/** A still map of the route (tap "Open in Maps" for directions) and the list of waypoints. */
@Composable
fun RouteSection(ride: RideDetails, onOpenMaps: () -> Unit, modifier: Modifier = Modifier) {
    val route = ride.route ?: return
    val resources = LocalContext.current.resources
    val (start, stops, end) = RideDetailsUiMapper.places(ride)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.ride_details_route), style = CreateRideText.label)
        Box(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(20.dp)),
        ) {
            RouteMap(
                start = start,
                stops = stops,
                end = end,
                route = ComputedRoute(
                    encodedPolyline = route.encodedPolyline,
                    distanceMeters = route.distanceMeters ?: 0,
                    durationSeconds = route.durationSeconds ?: 0,
                ),
                onLongPress = {},
                contentDescription = stringResource(
                    R.string.ride_details_map_description,
                    RideDetailsUiMapper.waypointName(route.start, resources),
                    RideDetailsUiMapper.waypointName(route.end, resources),
                ),
                modifier = Modifier.matchParentSize(),
                interactive = false,
            )
            Text(
                stringResource(R.string.ride_details_open_maps),
                style = CreateRideText.link.copy(fontSize = 14.sp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ChipScrim)
                    .clickable(role = Role.Button, onClick = onOpenMaps)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
        CardSurface {
            route.waypoints.forEachIndexed { index, waypoint ->
                if (index > 0) HorizontalDivider(color = GraphiteSlate)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .background(
                                when (waypoint.kind) {
                                    WaypointKind.START -> SpotsGreen
                                    WaypointKind.STOP -> CyberCyan
                                    WaypointKind.END -> CoralRed
                                },
                                CircleShape,
                            )
                    )
                    Column {
                        Text(
                            stringResource(
                                when (waypoint.kind) {
                                    WaypointKind.START -> R.string.ride_details_wp_start
                                    WaypointKind.STOP -> R.string.ride_details_wp_stop
                                    WaypointKind.END -> R.string.ride_details_wp_finish
                                }
                            ),
                            style = CreateRideText.label.copy(fontSize = 11.sp),
                        )
                        Text(
                            RideDetailsUiMapper.waypointName(waypoint, resources),
                            style = CreateRideText.body
                        )
                    }
                }
            }
        }
    }
}

/** The ride's crew chat (only shown to the organizer and joined riders, who get its id). */
@Composable
fun ChatCard(
    title: String,
    isOrganizer: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    CardSurface(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Teal),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_message),
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = CreateRideText.bodyStrong.copy(fontSize = 16.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    stringResource(if (isOrganizer) R.string.ride_details_chat_owner else R.string.ride_details_chat_member),
                    style = CreateRideText.small,
                )
            }
            Text(stringResource(R.string.ride_details_open), style = CreateRideText.link)
        }
    }
}

// ---------------------------------------------------------------- previews

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RideTitleBlockPreview() {
    TheRidersTheme { RideTitleBlock(PreviewSamples.rideDetails, Modifier.padding(20.dp)) }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RideStatsRowPreview() {
    TheRidersTheme { RideStatsRow(PreviewSamples.rideDetails, Modifier.padding(20.dp)) }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun OrganizerRowPreview() {
    TheRidersTheme { OrganizerRow(PreviewSamples.rideDetails, Modifier.padding(20.dp)) }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RidersCardGuestPreview() {
    TheRidersTheme {
        RidersCard(
            PreviewSamples.rideDetails,
            riders = emptyList(),
            expanded = false,
            onToggleExpanded = {},
            modifier = Modifier.padding(20.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RidersCardOrganizerPreview() {
    TheRidersTheme {
        RidersCard(
            PreviewSamples.rideDetailsOrganizer,
            riders = PreviewSamples.riders,
            expanded = false,
            onToggleExpanded = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun AvatarPreview() {
    TheRidersTheme {
        Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Avatar("u1", "Aryan Marwaha", 44)
            Avatar("u2", "Meera Kapoor", 36)
            Avatar("u3", "Jay", 28)
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun AboutSectionPreview() {
    TheRidersTheme {
        AboutSection(
            PreviewSamples.rideDetails.description.orEmpty(),
            Modifier.padding(20.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RouteSectionPreview() {
    TheRidersTheme {
        RouteSection(
            PreviewSamples.rideDetails,
            onOpenMaps = {},
            modifier = Modifier.padding(20.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun ChatCardPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ChatCard("Sunday Nandi Hills run", isOrganizer = false, onOpen = {})
            ChatCard("Sunday Nandi Hills run", isOrganizer = true, onOpen = {})
        }
    }
}
