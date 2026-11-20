package com.theriders.ui.pages.profile.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.theriders.R
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideStatus
import com.theriders.domain.model.ride.RideSummary
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.RoyalViolet
import com.theriders.ui.theme.contants.SpotsGreen
import java.time.DateTimeException
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Badge on a ride row (My rides, rider profile). */
enum class RideBadge(val textRes: Int, val color: Color) {
    ORGANIZER(R.string.profile_badge_organizer, RoyalViolet),
    GOING(R.string.profile_badge_going, SpotsGreen),
    REQUESTED(R.string.profile_badge_requested, Color(0xFFFFC857)),
    RODE(R.string.profile_badge_rode, CyberCyan),
    ORGANIZED(R.string.profile_badge_organized, RoyalViolet),
    CANCELLED(R.string.profile_badge_cancelled, CoralRed);

    companion object {
        /** From the viewer's role and the ride's state. Null when nothing useful to say. */
        fun of(ride: RideSummary, viewerId: String?): RideBadge? {
            val organizer = viewerId != null && ride.organizer.userId == viewerId
            return when (ride.status) {
                RideStatus.CANCELLED -> CANCELLED
                RideStatus.COMPLETED -> when {
                    organizer -> ORGANIZED
                    ride.myParticipationStatus == ParticipationStatus.JOINED -> RODE
                    else -> null
                }

                RideStatus.SCHEDULED, RideStatus.ONGOING -> when {
                    organizer -> ORGANIZER
                    ride.myParticipationStatus == ParticipationStatus.JOINED -> GOING
                    ride.myParticipationStatus == ParticipationStatus.PENDING -> REQUESTED
                    else -> null
                }

                RideStatus.UNKNOWN -> null
            }
        }
    }
}

/** "SAT, NOV 29 · 5:45 AM" in the ride's time zone. */
fun rideDateLine(ride: RideSummary, locale: Locale): String {
    val zone = try {
        ZoneId.of(ride.timeZone)
    } catch (e: DateTimeException) {
        ZoneId.systemDefault()
    }
    val local = ride.startsAt.atZone(zone)
    return DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a", locale).format(local)
        .uppercase(locale)
}

@Composable
fun ProfileRideRow(
    ride: RideSummary,
    dateLine: String,
    subtitle: String?,
    badge: RideBadge?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1F3B52), Color(0xFF12202D)))),
        ) {
            val cover = ride.coverImage
            if (cover?.url != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(cover.url)
                        .memoryCacheKey(cover.mediaKey)
                        .diskCacheKey(cover.mediaKey)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp),
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    dateLine,
                    style = ProfileText.label.copy(
                        fontSize = 11.sp,
                        color = CyberCyan,
                        letterSpacing = 1.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (badge != null) BadgePill(badge)
            }
            Text(
                ride.title,
                style = ProfileText.rowTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) Text(
                subtitle,
                style = ProfileText.small,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BadgePill(badge: RideBadge) {
    Text(
        stringResource(badge.textRes),
        style = ProfileText.label.copy(
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            color = badge.color
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(badge.color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Preview(widthDp = 390, backgroundColor = 0xFF0B0D10, showBackground = true)
@Composable
private fun ProfileRideRowPreview() {
    val ride = PreviewSamples.rideSummaries.first()
    TheRidersTheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileRideRow(
                ride,
                rideDateLine(ride, Locale.US),
                "7 going · 3 spots left",
                RideBadge.GOING,
                onClick = {})
            ProfileRideRow(
                ride,
                rideDateLine(ride, Locale.US),
                null,
                RideBadge.CANCELLED,
                onClick = {})
        }
    }
}

