package com.theriders.ui.pages.rides.screen

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.model.common.RemoteError
import com.theriders.ui.component.common.cards.GreetingHeaderState
import com.theriders.ui.component.common.cards.GreetingHeaderCard
import com.theriders.ui.pages.rides.component.CarouselFooter
import com.theriders.ui.pages.rides.component.FeedMessageCard
import com.theriders.ui.pages.rides.component.FeedSectionHeader
import com.theriders.ui.pages.rides.component.RideCardShimmer
import com.theriders.ui.pages.rides.component.RideCarousel
import com.theriders.ui.pages.rides.contract.FeedLoadStatus
import com.theriders.ui.pages.rides.contract.GreetingState
import com.theriders.ui.pages.rides.contract.RidesIntent
import com.theriders.ui.pages.rides.contract.RidesState
import com.theriders.ui.pages.rides.mapper.RidesUiMapper
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import com.theriders.domain.model.home.GreetingPeriod
import com.theriders.domain.model.profile.UserProfile
import com.theriders.domain.model.profile.Viewer
import com.theriders.ui.pages.rides.contract.FeedState

/** Stateless Rides tab: renders [state], reports user actions as [RidesIntent]s. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RidesScreen(
    state: RidesState,
    onIntent: (RidesIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = context.resources
    val locale = LocalConfiguration.current.locales[0]

    val greetingHeader = when (val greeting = state.greeting) {
        GreetingState.Loading -> GreetingHeaderState.Loading
        is GreetingState.Ready -> remember(greeting, locale) {
            val ui = RidesUiMapper.greeting(greeting.period, greeting.viewer, resources)
            GreetingHeaderState.Success(
                firstName = ui.name,
                nameInitials = ui.initials,
                greetingResId = ui.greetingResId,
                profileImg = ui.avatarUrl,
            )
        }
    }
    val feed = state.feed
    val cards = remember(feed.rides, feed.pendingBookmarks, locale) {
        feed.rides.map { ride ->
            RidesUiMapper.rideCard(
                ride,
                isBookmarkPending = ride.id in feed.pendingBookmarks,
                resources,
                locale
            )
        }
    }

    PullToRefreshBox(
        isRefreshing = feed.loadStatus == FeedLoadStatus.Refreshing,
        onRefresh = { onIntent(RidesIntent.Refresh) },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 24.dp),
        ) {
            item(key = "greeting") {
                GreetingHeaderCard(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    greetingHeaderState = greetingHeader,
                    onCreateRideClick = { onIntent(RidesIntent.CreateRideClicked) },
                    onExploreRoutesClick = { onIntent(RidesIntent.ExploreRoutesClicked) },
                )
            }
            item(key = "rides-header") {
                Spacer(Modifier.height(36.dp))
                FeedSectionHeader(
                    eyebrowResId = R.string.rides_up_next,
                    titleResId = R.string.rides_upcoming,
                    actionResId = if (cards.isNotEmpty()) R.string.rides_see_all else null,
                    onActionClick = { onIntent(RidesIntent.SeeAllClicked) },
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Spacer(Modifier.height(12.dp))
            }
            item(key = "rides") {
                val status = feed.loadStatus
                when {
                    cards.isNotEmpty() -> RideCarousel(
                        rides = cards,
                        footer = when {
                            status == FeedLoadStatus.LoadingMore -> CarouselFooter.LOADING
                            status is FeedLoadStatus.Error && !status.isFirstPage -> CarouselFooter.ERROR
                            else -> CarouselFooter.NONE
                        },
                        onLoadMore = { onIntent(RidesIntent.LoadMore) },
                        onRetry = { onIntent(RidesIntent.Retry) },
                        onRideClick = { onIntent(RidesIntent.RideClicked(it)) },
                        onBookmarkClick = { onIntent(RidesIntent.BookmarkClicked(it)) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    status is FeedLoadStatus.Error -> FeedMessageCard(
                        title = stringResource(R.string.rides_feed_error_title),
                        body = stringResource(errorMessageRes(status.error)),
                        actionLabel = stringResource(R.string.rides_retry),
                        onAction = { onIntent(RidesIntent.Retry) },
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )

                    feed.isEmpty -> FeedMessageCard(
                        title = stringResource(R.string.rides_feed_empty_title),
                        body = stringResource(R.string.rides_feed_empty_body),
                        actionLabel = stringResource(R.string.create_a_ride),
                        onAction = { onIntent(RidesIntent.CreateRideClicked) },
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )

                    else -> RideCardShimmer(Modifier
                        .padding(horizontal = 24.dp)
                        .fillMaxWidth())
                }
            }
            // "Popular routes" is hidden until the backend has a routes module.
        }
    }
}

/** User-facing text for feed errors. */
fun errorMessageRes(error: RemoteError): Int = when (error) {
    RemoteError.Network -> R.string.rides_error_network
    else -> R.string.rides_error_generic
}

private val previewMember = Viewer.Member(
    UserProfile(
        id = "u1",
        displayName = "Aryan Marwaha",
        firstName = "Aryan",
        lastName = "Marwaha"
    )
)

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun RidesScreenPreview() {
    TheRidersTheme {
        RidesScreen(
            state = RidesState(
                greeting = GreetingState.Ready(GreetingPeriod.MORNING, previewMember),
                feed = FeedState(rides = PreviewSamples.rideSummaries, endReached = true),
            ),
            onIntent = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun RidesScreenLoadingPreview() {
    TheRidersTheme {
        RidesScreen(
            state = RidesState(feed = FeedState(loadStatus = FeedLoadStatus.LoadingFirst)),
            onIntent = {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun RidesScreenEmptyGuestPreview() {
    TheRidersTheme {
        RidesScreen(
            state = RidesState(
                greeting = GreetingState.Ready(GreetingPeriod.EVENING, Viewer.Guest),
                feed = FeedState(endReached = true),
            ),
            onIntent = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun RidesScreenErrorPreview() {
    TheRidersTheme {
        RidesScreen(
            state = RidesState(
                greeting = GreetingState.Ready(GreetingPeriod.AFTERNOON, previewMember),
                feed = FeedState(
                    loadStatus = FeedLoadStatus.Error(
                        RemoteError.Network,
                        isFirstPage = true
                    )
                ),
            ),
            onIntent = {},
        )
    }
}
