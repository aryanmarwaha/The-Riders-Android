package com.theriders.ui.pages.profile.me.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.profile.model.Bike
import com.theriders.domain.profile.model.MyRidesTab
import com.theriders.domain.profile.model.RiderStats
import com.theriders.ui.pages.profile.common.CardDivider
import com.theriders.ui.pages.profile.common.NavRow
import com.theriders.ui.pages.profile.common.ProfileAvatar
import com.theriders.ui.pages.profile.common.ProfileCard
import com.theriders.ui.pages.profile.common.ProfileCardShape
import com.theriders.ui.pages.profile.common.ProfileCover
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.common.ProfileIconButton
import com.theriders.ui.pages.profile.common.ProfilePrimaryButton
import com.theriders.ui.pages.profile.common.ProfileSecondaryButton
import com.theriders.ui.pages.profile.common.ProfileText
import com.theriders.ui.pages.profile.common.SectionLabel
import com.theriders.ui.pages.profile.common.StatsRow
import com.theriders.ui.pages.profile.common.VerifiedBadge
import com.theriders.ui.pages.profile.me.contract.ProfileMeIntent
import com.theriders.ui.pages.profile.me.contract.ProfileMeState
import com.theriders.ui.pages.profile.me.contract.ViewerKind
import com.theriders.ui.preview.ProfilePreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.Teal
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileMeScreen(
    state: ProfileMeState,
    onIntent: (ProfileMeIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { onIntent(ProfileMeIntent.Refresh) },
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.profile_title),
                    style = ProfileText.title,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                if (state.viewer == ViewerKind.MEMBER) {
                    ProfileIconButton(
                        R.drawable.ic_settings,
                        stringResource(R.string.profile_settings),
                        onClick = { onIntent(ProfileMeIntent.SettingsClicked) },
                        shape = RoundedCornerShape(50),
                    )
                }
            }
            when (state.viewer) {
                ViewerKind.LOADING -> Unit
                ViewerKind.GUEST -> GuestContent(onIntent)
                ViewerKind.MEMBER -> MemberContent(state, locale, onIntent)
            }
        }
    }
    if (state.showStatsInfo) {
        StatsInfoSheet(state.stats, locale, onIntent)
    }
}

@Composable
private fun GuestContent(onIntent: (ProfileMeIntent) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(ProfileCardShape)
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, ProfileCardShape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.profile_guest_title), style = ProfileText.section)
        Text(stringResource(R.string.profile_guest_body), style = ProfileText.bio)
        ProfilePrimaryButton(
            stringResource(R.string.profile_guest_login),
            onClick = { onIntent(ProfileMeIntent.LoginClicked) })
    }
}

@Composable
private fun MemberContent(
    state: ProfileMeState,
    locale: Locale,
    onIntent: (ProfileMeIntent) -> Unit
) {
    val resources = LocalContext.current.resources
    val profile = state.profile
    val userId = profile?.id ?: state.sessionUserId.orEmpty()
    val name = profile?.displayName ?: state.sessionName ?: stringResource(R.string.profile_unnamed)

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ProfileCover(seed = userId, url = profile?.coverUrl, cacheKey = profile?.coverKey)
        ProfileAvatar(
            name = name,
            seed = userId,
            url = profile?.avatarUrl,
            cacheKey = profile?.avatarKey,
            modifier = Modifier.offset(y = (-48).dp),
        )
        Column(
            Modifier.offset(y = (-36).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(name, style = ProfileText.title, textAlign = TextAlign.Center)
            ProfileFormat.subline(profile?.username, profile?.homeCity)?.let {
                Text(it, style = ProfileText.small.copy(fontSize = 14.sp))
            }
            profile?.bio?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = ProfileText.bio,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp)
                )
            }
            if (profile?.verified == true) VerifiedBadge(Modifier.padding(top = 4.dp))
            ProfileSecondaryButton(
                stringResource(R.string.profile_edit),
                onClick = { onIntent(ProfileMeIntent.EditClicked) },
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }

    StatsRow(
        state.stats,
        locale,
        modifier = Modifier.offset(y = (-36).dp),
        onClick = { onIntent(ProfileMeIntent.StatsClicked) })

    Column(Modifier.offset(y = (-36).dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(stringResource(R.string.profile_garage_label))
            GarageCard(
                state.primaryBike,
                state.garageLoaded
            ) { onIntent(ProfileMeIntent.GarageClicked) }
        }
        ProfileCard {
            NavRow(
                stringResource(R.string.profile_my_rides),
                onClick = { onIntent(ProfileMeIntent.MyRidesClicked(MyRidesTab.UPCOMING)) },
                value = state.stats?.upcomingCount?.takeIf { it > 0 }?.let {
                    pluralStringResource(R.plurals.profile_upcoming_count, it.toInt(), it.toInt())
                },
                icon = R.drawable.ic_route,
            )
            CardDivider()
            NavRow(
                stringResource(R.string.profile_saved_rides),
                onClick = { onIntent(ProfileMeIntent.MyRidesClicked(MyRidesTab.SAVED)) },
                value = state.stats?.savedCount?.takeIf { it > 0 }?.toString(),
                icon = R.drawable.ic_bookmark,
            )
            CardDivider()
            NavRow(
                stringResource(R.string.profile_account_settings),
                onClick = { onIntent(ProfileMeIntent.SettingsClicked) },
                icon = R.drawable.ic_settings,
            )
        }
        ProfileFormat.memberSince(profile?.memberSince, resources, locale)?.let {
            Text(
                it,
                style = ProfileText.small,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun GarageCard(bike: Bike?, loaded: Boolean, onClick: () -> Unit) {
    val resources = LocalContext.current.resources
    Row(
        Modifier
            .fillMaxWidth()
            .clip(ProfileCardShape)
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, ProfileCardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 76.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Teal),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (bike == null) R.drawable.ic_plus else R.drawable.ic_bike),
                null,
                tint = CyberCyan,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            when {
                bike != null -> {
                    Text(
                        bike.name,
                        style = ProfileText.rowTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        ProfileFormat.bikeDetails(bike, resources),
                        style = ProfileText.small,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                loaded -> {
                    Text(stringResource(R.string.profile_garage_add), style = ProfileText.rowTitle)
                    Text(
                        stringResource(R.string.profile_garage_add_hint),
                        style = ProfileText.small
                    )
                }

                else -> Text(
                    stringResource(R.string.profile_garage_label),
                    style = ProfileText.small
                )
            }
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            null,
            tint = SteelGray,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** "What your numbers mean": the definitions of rides, km and crew. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatsInfoSheet(
    stats: RiderStats?,
    locale: Locale,
    onIntent: (ProfileMeIntent) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { onIntent(ProfileMeIntent.StatsInfoDismissed) },
        sheetState = sheetState,
        containerColor = KuroiBlack,
    ) {
        StatsInfoContent(stats, locale, onIntent)
    }
}

@Composable
private fun StatsInfoContent(
    stats: RiderStats?,
    locale: Locale,
    onIntent: (ProfileMeIntent) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(R.string.profile_stats_title),
            style = ProfileText.section,
            modifier = Modifier
                .padding(bottom = 6.dp)
                .semantics { heading() },
        )
        StatDefinition(
            stats?.let { ProfileFormat.count(it.completedRides, locale) } ?: "–",
            stringResource(R.string.profile_stat_rides),
            stringResource(R.string.profile_stats_rides_body),
            stats?.upcomingCount?.takeIf { it > 0 }?.let {
                pluralStringResource(
                    R.plurals.profile_upcoming_count,
                    it.toInt(),
                    it.toInt()
                )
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
            stringResource(R.string.profile_stats_crew_body),
            null,
        )
        stats?.topCoRider?.let { top ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button) { onIntent(ProfileMeIntent.RiderClicked(top.userId)) }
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
            Text(value, style = ProfileText.stat.copy(fontSize = 26.sp))
            Text(label, style = ProfileText.rowTitle)
        }
        Text(body, style = ProfileText.bio.copy(fontSize = 14.sp))
        if (note != null) Text(note, style = ProfileText.small.copy(color = CyberCyan))
    }
}

@Preview(widthDp = 390, heightDp = 1240)
@Composable
private fun ProfileMeMemberPreview() {
    TheRidersTheme {
        ProfileMeScreen(
            ProfileMeState(
                viewer = ViewerKind.MEMBER,
                sessionUserId = "u-me",
                profile = ProfilePreviewSamples.me,
                stats = ProfilePreviewSamples.stats,
                primaryBike = ProfilePreviewSamples.himalayan,
                garageLoaded = true,
            ),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun ProfileMeNewRiderPreview() {
    TheRidersTheme {
        ProfileMeScreen(
            ProfileMeState(
                viewer = ViewerKind.MEMBER,
                sessionUserId = "u-new",
                sessionName = "Kabir Shah",
                stats = RiderStats.EMPTY,
                garageLoaded = true,
            ),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 600)
@Composable
private fun ProfileMeGuestPreview() {
    TheRidersTheme { ProfileMeScreen(ProfileMeState(viewer = ViewerKind.GUEST), onIntent = {}) }
}

@Preview(widthDp = 390, backgroundColor = 0xFF141920, showBackground = true)
@Composable
private fun StatsInfoPreview() {
    TheRidersTheme { StatsInfoContent(ProfilePreviewSamples.stats, Locale.US, onIntent = {}) }
}
