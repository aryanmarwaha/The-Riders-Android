package com.theriders.ui.pages.profile.rider.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.ui.pages.profile.common.ProfileAvatar
import com.theriders.ui.pages.profile.common.ProfileCover
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.common.ProfileMessage
import com.theriders.ui.pages.profile.common.ProfileRideRow
import com.theriders.ui.pages.profile.common.ProfileText
import com.theriders.ui.pages.profile.common.ProfileTopBar
import com.theriders.ui.pages.profile.common.SectionLabel
import com.theriders.ui.pages.profile.common.StatsInfoSheet
import com.theriders.ui.pages.profile.common.StatsRow
import com.theriders.ui.pages.profile.common.VerifiedBadge
import com.theriders.ui.pages.profile.common.rideDateLine
import com.theriders.ui.pages.profile.rider.contract.RiderProfileIntent
import com.theriders.ui.pages.profile.rider.contract.RiderProfileState
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.preview.ProfilePreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.Teal

@Composable
fun RiderProfileScreen(
    state: RiderProfileState,
    onIntent: (RiderProfileIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ProfileTopBar(title = null, onBack = { onIntent(RiderProfileIntent.BackClicked) })
        val profile = state.profile
        if (profile == null) {
            Box(Modifier.fillMaxSize()) {
                if (state.error != null) ProfileMessage(
                    title = stringResource(R.string.profile_load_failed),
                    body = ProfileFormat.errorText(state.error, resources),
                    action = stringResource(R.string.profile_retry),
                    onAction = { onIntent(RiderProfileIntent.Retry) },
                ) else CircularProgressIndicator(
                    color = CyberCyan,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp)
                )
            }
            return@Column
        }
        val name = profile.displayName ?: stringResource(R.string.profile_unnamed)
        if (state.showStatsInfo) {
            StatsInfoSheet(
                stats = state.stats,
                locale = locale,
                onDismiss = { onIntent(RiderProfileIntent.StatsInfoDismissed) },
                riderName = name.substringBefore(' '),
            )
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                ProfileCover(seed = profile.id, url = profile.coverUrl)
                ProfileAvatar(
                    name,
                    profile.id,
                    url = profile.avatarUrl,
                    modifier = Modifier.offset(y = (-48).dp)
                )
                Column(
                    Modifier.offset(y = (-36).dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(name, style = ProfileText.title, textAlign = TextAlign.Center)
                    ProfileFormat.subline(profile.username, profile.homeCity)?.let {
                        Text(it, style = ProfileText.small.copy(fontSize = 14.sp))
                    }
                    profile.bio?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            it,
                            style = ProfileText.bio,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 320.dp)
                        )
                    }
                    if (profile.verified) VerifiedBadge(Modifier.padding(top = 4.dp))
                    state.stats?.ridesTogether?.takeIf { it > 0 }?.let { together ->
                        Text(
                            pluralStringResource(
                                R.plurals.profile_rider_together,
                                together.toInt(),
                                together.toInt()
                            ),
                            style = ProfileText.small.copy(
                                color = CyberCyan,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Teal)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            StatsRow(
                state.stats,
                locale,
                modifier = Modifier.offset(y = (-36).dp),
                onClick = { onIntent(RiderProfileIntent.StatsClicked) },
            )
            val rides = state.upcomingRides
            if (!rides.isNullOrEmpty()) {
                Column(
                    Modifier.offset(y = (-36).dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionLabel(
                        profile.primaryBike?.let {
                            stringResource(
                                R.string.profile_rider_rides_on,
                                it.name
                            )
                        }
                            ?: stringResource(R.string.profile_rider_rides),
                        color = CyberCyan,
                    )
                    Text(
                        stringResource(
                            R.string.profile_rider_upcoming_by,
                            name.substringBefore(' ')
                        ), style = ProfileText.section
                    )
                    rides.forEach { ride ->
                        ProfileRideRow(
                            ride = ride,
                            dateLine = rideDateLine(ride, locale),
                            subtitle = ride.spotsLeft?.let { spots ->
                                pluralStringResource(
                                    R.plurals.profile_rider_going_spots,
                                    ride.participantCount,
                                    ride.participantCount,
                                    spots
                                )
                            } ?: pluralStringResource(
                                R.plurals.profile_rider_going,
                                ride.participantCount,
                                ride.participantCount
                            ),
                            badge = null,
                            onClick = { onIntent(RiderProfileIntent.RideClicked(ride.id)) },
                        )
                    }
                }
            } else {
                profile.primaryBike?.let { bike ->
                    Column(
                        Modifier.offset(y = (-36).dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SectionLabel(stringResource(R.string.profile_garage_label))
                        Text(bike.name, style = ProfileText.rowTitle)
                        Text(ProfileFormat.bikeDetails(bike, resources), style = ProfileText.small)
                    }
                }
            }
            ProfileFormat.memberSince(profile.memberSince, resources, locale)?.let {
                Text(
                    it,
                    style = ProfileText.small,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-36).dp)
                )
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 1200)
@Composable
private fun RiderProfilePreview() {
    TheRidersTheme {
        RiderProfileScreen(
            RiderProfileState(
                userId = "u-meera",
                profile = ProfilePreviewSamples.meera,
                stats = ProfilePreviewSamples.meeraStats,
                upcomingRides = PreviewSamples.rideSummaries.take(2),
            ),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 500)
@Composable
private fun RiderProfileErrorPreview() {
    TheRidersTheme {
        RiderProfileScreen(
            RiderProfileState(
                userId = "x",
                error = com.theriders.domain.model.common.RemoteError.NotFound
            ), onIntent = {})
    }
}
