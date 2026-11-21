package com.theriders.ui.pages.profile.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.profile.model.RiderStats
import com.theriders.ui.preview.ProfilePreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import java.util.Locale

/**
 * "What the numbers mean": definitions of rides, km and crew, with the actual values. Used on your own profile
 * ([riderName] null) and on another rider's ([riderName] = their first name, wording in third person).
 *
 * @param onRiderClick opens the top co-rider's profile (own profile only).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsInfoSheet(
    stats: RiderStats?,
    locale: Locale,
    onDismiss: () -> Unit,
    riderName: String? = null,
    onRiderClick: ((userId: String) -> Unit)? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = KuroiBlack,
    ) {
        StatsInfoContent(stats, locale, riderName, onRiderClick)
    }
}

@Composable
fun StatsInfoContent(
    stats: RiderStats?,
    locale: Locale,
    riderName: String? = null,
    onRiderClick: ((userId: String) -> Unit)? = null,
) {
    val own = riderName == null
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            if (own) stringResource(R.string.profile_stats_title) else stringResource(R.string.profile_stats_title_other),
            style = ProfileText.section,
            modifier = Modifier
                .padding(bottom = 6.dp)
                .semantics { heading() },
        )
        StatDefinition(
            stats?.let { ProfileFormat.count(it.completedRides, locale) } ?: "–",
            stringResource(R.string.profile_stat_rides),
            if (own) stringResource(R.string.profile_stats_rides_body)
            else stringResource(R.string.profile_stats_rides_body_other, riderName.orEmpty()),
            if (own) stats?.upcomingCount?.takeIf { it > 0 }?.let {
                pluralStringResource(R.plurals.profile_upcoming_count, it.toInt(), it.toInt())
            } else stats?.ridesTogether?.takeIf { it > 0 }?.let {
                pluralStringResource(R.plurals.profile_rider_together, it.toInt(), it.toInt())
            },
        )
        StatDefinition(
            stats?.let { ProfileFormat.km(it.distanceMeters, locale) } ?: "–",
            stringResource(R.string.profile_stat_km),
            stringResource(R.string.profile_stats_km_body),
            stringResource(R.string.profile_stats_km_note),
        )
        StatDefinition(
            stats?.let { ProfileFormat.count(it.crewCount, locale) } ?: "–",
            stringResource(R.string.profile_stat_crew),
            if (own) stringResource(R.string.profile_stats_crew_body)
            else stringResource(R.string.profile_stats_crew_body_other, riderName.orEmpty()),
            null,
        )
        val top = stats?.topCoRider
        if (own && top != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (onRiderClick != null) Modifier.clickable(role = Role.Button) {
                            onRiderClick(
                                top.userId
                            )
                        }
                        else Modifier
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ProfileAvatar(top.displayName, top.userId, size = 40.dp, borderColor = null)
                Text(
                    pluralStringResource(
                        R.plurals.profile_stats_top_co_rider,
                        top.ridesTogether.toInt(),
                        top.displayName ?: stringResource(R.string.profile_unnamed),
                        top.ridesTogether.toInt(),
                    ),
                    style = ProfileText.body.copy(color = CyberCyan),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatDefinition(value: String, label: String, body: String, note: String?) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianBlack)
            .border(1.dp, GraphiteSlate, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                value,
                style = ProfileText.stat.copy(fontSize = 26.sp),
                modifier = Modifier.alignByBaseline()
            )
            Text(label, style = ProfileText.rowTitle, modifier = Modifier.alignByBaseline())
        }
        Text(body, style = ProfileText.bio.copy(fontSize = 14.sp))
        if (note != null) Text(note, style = ProfileText.small.copy(color = CyberCyan))
    }
}

@Preview(widthDp = 390, backgroundColor = 0xFF141920, showBackground = true)
@Composable
private fun StatsInfoOwnPreview() {
    TheRidersTheme { StatsInfoContent(ProfilePreviewSamples.stats, Locale.US, onRiderClick = {}) }
}

@Preview(widthDp = 390, backgroundColor = 0xFF141920, showBackground = true)
@Composable
private fun StatsInfoOtherPreview() {
    TheRidersTheme {
        StatsInfoContent(
            ProfilePreviewSamples.meeraStats,
            Locale.US,
            riderName = "Meera"
        )
    }
}
