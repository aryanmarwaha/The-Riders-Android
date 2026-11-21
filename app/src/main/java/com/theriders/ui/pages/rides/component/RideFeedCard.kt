package com.theriders.ui.pages.rides.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.theriders.R
import com.theriders.ui.pages.rides.model.AvatarUiModel
import com.theriders.ui.pages.rides.model.MyRideStatus
import com.theriders.ui.pages.rides.model.RideCardUiModel
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.ChipScrim
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.SpotsGreen
import com.theriders.ui.theme.contants.SunAmber

/** "Upcoming rides" card: cover with spots chip + bookmark, date, title, route, stats and riders. */
@Composable
fun RideFeedCard(
    ride: RideCardUiModel,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.onTertiaryContainer, shape)
            .clickable(onClick = onClick),
    ) {
        Cover(ride = ride, onBookmarkClick = onBookmarkClick)

        Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ride.dateLine,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                ride.myStatus?.let { MyStatusPill(it) }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = ride.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            ride.routeLine?.let { route ->
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_map_pin),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = route,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            val stats = listOfNotNull(
                ride.distanceText?.let { R.drawable.ic_route to it },
                ride.durationText?.let { R.drawable.ic_clock to it },
                ride.paceText?.let { R.drawable.ic_gauge to it },
            )
            if (stats.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onTertiaryContainer)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    stats.forEachIndexed { index, (icon, text) ->
                        if (index > 0) {
                            VerticalDivider(
                                modifier = Modifier.height(20.dp),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        Stat(icon = icon, text = text, modifier = Modifier.weight(1f))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onTertiaryContainer)
            }

            if (ride.avatars.isNotEmpty() || ride.ridersText != null) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RiderAvatarStack(avatars = ride.avatars, extraRiders = ride.extraRiders)
                    ride.ridersText?.let { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } ?: Spacer(Modifier.weight(1f))
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** "Joined" / "Organizing" (cyan) or "Requested" (amber: waiting for the organizer). */
@Composable
fun MyStatusPill(status: MyRideStatus, modifier: Modifier = Modifier) {
    val (label, color) = when (status) {
        MyRideStatus.ORGANIZING -> R.string.rides_status_organizing to MaterialTheme.colorScheme.primary
        MyRideStatus.JOINED -> R.string.rides_status_joined to SpotsGreen
        MyRideStatus.REQUESTED -> R.string.rides_status_requested to SunAmber
    }
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun Cover(ride: RideCardUiModel, onBookmarkClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
    ) {
        val placeholder = Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.secondaryContainer,
                MaterialTheme.colorScheme.surfaceContainer
            )
        )
        Box(Modifier
            .fillMaxSize()
            .background(placeholder))
        if (ride.coverUrl != null) {
            AsyncImage(
                // Presigned URLs change every hour: cache by the stable media key instead.
                model = ImageRequest.Builder(LocalContext.current)
                    .data(ride.coverUrl)
                    .memoryCacheKey(ride.coverMediaKey)
                    .diskCacheKey(ride.coverMediaKey)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Fade into the card body.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.55f to Color.Transparent,
                        1f to MaterialTheme.colorScheme.surfaceContainer,
                    )
                )
        )

        ride.spotsText?.let { spots ->
            SpotsChip(
                text = spots,
                isFull = ride.isFull,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
            )
        }
        IconButton(
            onClick = onBookmarkClick,
            enabled = !ride.isBookmarkPending,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(ChipScrim),
        ) {
            Icon(
                painter = painterResource(if (ride.isBookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark),
                contentDescription = stringResource(if (ride.isBookmarked) R.string.ride_remove_bookmark else R.string.ride_bookmark),
                tint = if (ride.isBookmarked) MaterialTheme.colorScheme.primary else Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SpotsChip(text: String, isFull: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ChipScrim)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (isFull) CoralRed else SpotsGreen)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = Color.White,
        )
    }
}

@Composable
private fun Stat(@DrawableRes icon: Int, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

@Preview
@Composable
private fun RideFeedCardPreview() {
    TheRidersTheme {
        RideFeedCard(
            ride = RideCardUiModel(
                id = "1",
                title = "Midnight Coast Run",
                dateLine = "FRI, OCT 18 · 8:30 PM",
                routeLine = "Ocean Beach → Pacifica",
                distanceText = "64 km",
                durationText = "2h 15m",
                paceText = "Chill pace",
                spotsText = "12 SPOTS LEFT",
                isFull = false,
                coverMediaKey = null,
                coverUrl = null,
                isBookmarked = false,
                isBookmarkPending = false,
                avatars = listOf(
                    AvatarUiModel("a", "JR", 0),
                    AvatarUiModel("b", "MK", 1),
                    AvatarUiModel("c", "AS", 2),
                ),
                extraRiders = 8,
                ridersText = "Jordan + 10 riders",
            ),
            onClick = {},
            onBookmarkClick = {},
        )
    }
}
