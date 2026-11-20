package com.theriders.ui.pages.profile.myRides.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.profile.model.MyRidesRole
import com.theriders.domain.profile.model.MyRidesTab
import com.theriders.ui.pages.profile.common.ProfileChip
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.common.ProfileMessage
import com.theriders.ui.pages.profile.common.ProfileRideRow
import com.theriders.ui.pages.profile.common.ProfileTopBar
import com.theriders.ui.pages.profile.common.RideBadge
import com.theriders.ui.pages.profile.common.rideDateLine
import com.theriders.ui.pages.profile.myRides.contract.MyRidesIntent
import com.theriders.ui.pages.profile.myRides.contract.MyRidesState
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ObsidianBlack

@Composable
fun MyRidesScreen(
    state: MyRidesState,
    onIntent: (MyRidesIntent) -> Unit,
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
        ProfileTopBar(
            stringResource(R.string.profile_my_rides),
            onBack = { onIntent(MyRidesIntent.BackClicked) })
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MyRidesTab.entries.forEach { tab ->
                ProfileChip(
                    stringResource(tab.labelRes()),
                    selected = state.tab == tab,
                    onClick = { onIntent(MyRidesIntent.TabSelected(tab)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (state.tab != MyRidesTab.SAVED) {
            Row(
                Modifier
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MyRidesRole.entries.forEach { role ->
                    ProfileChip(
                        stringResource(role.labelRes()),
                        selected = state.role == role,
                        onClick = { onIntent(MyRidesIntent.RoleSelected(role)) },
                    )
                }
            }
        }
        val rides = state.rides
        Box(Modifier
            .weight(1f)
            .fillMaxWidth()) {
            when {
                rides == null && state.error != null -> ProfileMessage(
                    title = stringResource(R.string.profile_load_failed),
                    body = ProfileFormat.errorText(state.error, resources),
                    action = stringResource(R.string.profile_retry),
                    onAction = { onIntent(MyRidesIntent.Retry) },
                )

                rides == null -> CircularProgressIndicator(
                    color = CyberCyan,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp)
                )

                rides.isEmpty() -> ProfileMessage(
                    title = stringResource(state.tab.emptyTitleRes()),
                    body = stringResource(state.tab.emptyBodyRes()),
                )

                else -> {
                    val listState = rememberLazyListState()
                    val nearEnd by remember {
                        derivedStateOf {
                            val last =
                                listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                            last >= listState.layoutInfo.totalItemsCount - 3
                        }
                    }
                    LaunchedEffect(
                        nearEnd,
                        rides.size
                    ) { if (nearEnd) onIntent(MyRidesIntent.LoadMore) }
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(rides, key = { it.id }) { ride ->
                            ProfileRideRow(
                                ride = ride,
                                dateLine = rideDateLine(ride, locale),
                                subtitle = listOfNotNull(ride.startName, ride.endName).joinToString(
                                    " → "
                                ).ifEmpty { null },
                                badge = RideBadge.of(ride, state.viewerId),
                                onClick = { onIntent(MyRidesIntent.RideClicked(ride.id)) },
                            )
                        }
                        if (state.isLoadingMore) {
                            item {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = CyberCyan,
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }
                        if (state.error != null) {
                            item {
                                ProfileMessage(
                                    title = stringResource(R.string.profile_load_failed),
                                    body = null,
                                    action = stringResource(R.string.profile_retry),
                                    onAction = { onIntent(MyRidesIntent.Retry) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun MyRidesTab.labelRes(): Int = when (this) {
    MyRidesTab.UPCOMING -> R.string.profile_rides_upcoming
    MyRidesTab.PAST -> R.string.profile_rides_past
    MyRidesTab.SAVED -> R.string.profile_rides_saved
}

private fun MyRidesTab.emptyTitleRes(): Int = when (this) {
    MyRidesTab.UPCOMING -> R.string.profile_rides_empty_upcoming
    MyRidesTab.PAST -> R.string.profile_rides_empty_past
    MyRidesTab.SAVED -> R.string.profile_rides_empty_saved
}

private fun MyRidesTab.emptyBodyRes(): Int = when (this) {
    MyRidesTab.UPCOMING -> R.string.profile_rides_empty_upcoming_body
    MyRidesTab.PAST -> R.string.profile_rides_empty_past_body
    MyRidesTab.SAVED -> R.string.profile_rides_empty_saved_body
}

private fun MyRidesRole.labelRes(): Int = when (this) {
    MyRidesRole.ALL -> R.string.profile_rides_role_all
    MyRidesRole.ORGANIZING -> R.string.profile_rides_role_organizing
    MyRidesRole.RIDING -> R.string.profile_rides_role_riding
}

@Preview(widthDp = 390, heightDp = 1000)
@Composable
private fun MyRidesPreview() {
    TheRidersTheme {
        MyRidesScreen(
            MyRidesState(viewerId = "u1", rides = PreviewSamples.rideSummaries),
            onIntent = {})
    }
}

@Preview(widthDp = 390, heightDp = 600)
@Composable
private fun MyRidesEmptyPreview() {
    TheRidersTheme {
        MyRidesScreen(
            MyRidesState(tab = MyRidesTab.SAVED, rides = emptyList()),
            onIntent = {})
    }
}
