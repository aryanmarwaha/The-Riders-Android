package com.theriders.ui.pages.home.reducer

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.profile.Viewer
import com.theriders.domain.model.ride.RideSummary
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.home.contract.FeedLoadStatus
import com.theriders.ui.pages.home.contract.FeedState
import com.theriders.ui.pages.home.contract.GreetingState
import com.theriders.ui.pages.home.contract.HomeAction
import com.theriders.ui.pages.home.contract.HomeCommand
import com.theriders.ui.pages.home.contract.HomeEffect
import com.theriders.ui.pages.home.contract.HomeIntent
import com.theriders.ui.pages.home.contract.HomeResult
import com.theriders.ui.pages.home.contract.HomeState
import javax.inject.Inject

private typealias HomeReduction = Reduction<HomeState, HomeCommand, HomeEffect>

/**
 * Pure state machine for the Home tab. Pagination rules live here:
 * - only one page request at a time; LoadMore is ignored while loading, at the end, or after an error (until Retry);
 * - first load / refresh bump [FeedState.generation]; results from an older generation are dropped;
 * - appended pages skip rides already shown (cursor pages can overlap when data changes between requests);
 * - bookmarks flip optimistically and roll back on failure; in-flight bookmark values survive a refresh.
 */
class HomeReducer @Inject constructor() : Reducer<HomeState, HomeAction, HomeCommand, HomeEffect> {

    override fun reduce(state: HomeState, action: HomeAction): HomeReduction = when (action) {
        is HomeIntent -> reduceIntent(state, action)
        is HomeResult -> reduceResult(state, action)
    }

    // ---------------------------------------------------------------- intents

    private fun reduceIntent(state: HomeState, intent: HomeIntent): HomeReduction = when (intent) {
        HomeIntent.ScreenOpened ->
            if (state.feed.generation == 0) startFirstPage(
                state,
                loadGreeting = true
            ) else HomeReduction(state)

        HomeIntent.Refresh -> startFirstPage(state, loadGreeting = true)

        HomeIntent.LoadMore -> loadNextPage(state)

        HomeIntent.Retry -> when (val status = state.feed.loadStatus) {
            is FeedLoadStatus.Error ->
                if (status.isFirstPage) startFirstPage(state, loadGreeting = false)
                else loadNextPage(state.copy(feed = state.feed.copy(loadStatus = FeedLoadStatus.Idle)))

            else -> HomeReduction(state)
        }

        is HomeIntent.BookmarkClicked -> toggleBookmark(state, intent.rideId)

        is HomeIntent.RideClicked -> HomeReduction(
            state,
            effects = listOf(HomeEffect.OpenRide(intent.rideId))
        )
        // Guests log in first; while the greeting is still loading we let them through (publishing re-checks).
        HomeIntent.CreateRideClicked -> HomeReduction(
            state,
            effects = listOf(if (state.isGuest) HomeEffect.OpenLogin else HomeEffect.OpenCreateRide),
        )

        HomeIntent.ExploreRoutesClicked -> HomeReduction(
            state,
            effects = listOf(HomeEffect.OpenExploreRoutes)
        )

        HomeIntent.SeeAllClicked -> HomeReduction(state, effects = listOf(HomeEffect.OpenAllRides))
    }

    private fun startFirstPage(state: HomeState, loadGreeting: Boolean): HomeReduction {
        val generation = state.feed.generation + 1
        val feed = state.feed.copy(
            generation = generation,
            loadStatus = if (state.feed.rides.isEmpty()) FeedLoadStatus.LoadingFirst else FeedLoadStatus.Refreshing,
        )
        val commands = buildList {
            if (loadGreeting) add(HomeCommand.LoadGreeting)
            add(HomeCommand.LoadFeedPage(generation = generation, cursor = null, replace = true))
        }
        return HomeReduction(state.copy(feed = feed), commands = commands)
    }

    private fun loadNextPage(state: HomeState): HomeReduction {
        val feed = state.feed
        val cursor = feed.nextCursor
        if (feed.loadStatus != FeedLoadStatus.Idle || feed.endReached || cursor == null) return HomeReduction(
            state
        )
        return HomeReduction(
            state.copy(feed = feed.copy(loadStatus = FeedLoadStatus.LoadingMore)),
            commands = listOf(
                HomeCommand.LoadFeedPage(
                    generation = feed.generation,
                    cursor = cursor,
                    replace = false
                )
            ),
        )
    }

    private fun toggleBookmark(state: HomeState, rideId: String): HomeReduction {
        val viewer = (state.greeting as? GreetingState.Ready)?.viewer
        if (viewer == Viewer.Guest) return HomeReduction(
            state,
            effects = listOf(HomeEffect.OpenLogin)
        )

        val feed = state.feed
        val ride = feed.rides.firstOrNull { it.id == rideId }
        if (ride == null || rideId in feed.pendingBookmarks) return HomeReduction(state)

        val newValue = !ride.isBookmarked
        return HomeReduction(
            state.copy(
                feed = feed.copy(
                    rides = feed.rides.withBookmark(rideId, newValue),
                    pendingBookmarks = feed.pendingBookmarks + rideId,
                )
            ),
            commands = listOf(HomeCommand.SetBookmark(rideId, newValue)),
        )
    }

    // ---------------------------------------------------------------- results

    private fun reduceResult(state: HomeState, result: HomeResult): HomeReduction = when (result) {
        is HomeResult.GreetingLoaded ->
            HomeReduction(state.copy(greeting = GreetingState.Ready(result.period, result.viewer)))

        is HomeResult.FeedPageLoaded -> onPageLoaded(state, result)

        is HomeResult.FeedPageFailed -> onPageFailed(state, result)

        is HomeResult.BookmarkSaved ->
            HomeReduction(state.copy(feed = state.feed.copy(pendingBookmarks = state.feed.pendingBookmarks - result.rideId)))

        is HomeResult.BookmarkFailed -> {
            val feed = state.feed.copy(
                rides = state.feed.rides.withBookmark(result.rideId, result.previousValue),
                pendingBookmarks = state.feed.pendingBookmarks - result.rideId,
            )
            HomeReduction(
                state.copy(feed = feed),
                commands = if (result.error == RemoteError.SessionExpired) listOf(HomeCommand.ClearSession) else emptyList(),
                effects = listOf(errorEffect(result.error)),
            )
        }
    }

    private fun onPageLoaded(state: HomeState, result: HomeResult.FeedPageLoaded): HomeReduction {
        val feed = state.feed
        if (result.generation != feed.generation) return HomeReduction(state) // stale (refreshed meanwhile)

        val incoming = result.page.items.map { ride ->
            // Keep the optimistic value of bookmarks still in flight.
            if (ride.id in feed.pendingBookmarks) {
                val local = feed.rides.firstOrNull { it.id == ride.id }
                if (local != null) ride.copy(isBookmarked = local.isBookmarked) else ride
            } else ride
        }
        val rides = if (result.replace) {
            incoming.distinctBy { it.id }
        } else {
            val shown = feed.rides.mapTo(HashSet()) { it.id }
            feed.rides + incoming.filter { shown.add(it.id) }
        }
        return HomeReduction(
            state.copy(
                feed = feed.copy(
                    rides = rides,
                    nextCursor = result.page.nextCursor,
                    endReached = result.page.isLastPage,
                    loadStatus = FeedLoadStatus.Idle,
                )
            )
        )
    }

    private fun onPageFailed(state: HomeState, result: HomeResult.FeedPageFailed): HomeReduction {
        val feed = state.feed
        if (result.generation != feed.generation) return HomeReduction(state)

        if (result.error == RemoteError.SessionExpired) {
            // The stored token is no longer accepted: drop it and go to login.
            return HomeReduction(
                state.copy(feed = feed.copy(loadStatus = FeedLoadStatus.Idle)),
                commands = listOf(HomeCommand.ClearSession),
                effects = listOf(HomeEffect.OpenLogin),
            )
        }
        // A failed refresh keeps what is already on screen and only shows a message.
        if (result.wasFirstPage && feed.rides.isNotEmpty()) {
            return HomeReduction(
                state.copy(feed = feed.copy(loadStatus = FeedLoadStatus.Idle)),
                effects = listOf(HomeEffect.ShowError(result.error)),
            )
        }
        return HomeReduction(
            state.copy(
                feed = feed.copy(
                    loadStatus = FeedLoadStatus.Error(
                        result.error,
                        result.wasFirstPage
                    )
                )
            )
        )
    }

    private fun errorEffect(error: RemoteError): HomeEffect = when (error) {
        RemoteError.LoginRequired, RemoteError.SessionExpired -> HomeEffect.OpenLogin
        else -> HomeEffect.ShowError(error)
    }

    private fun List<RideSummary>.withBookmark(
        rideId: String,
        bookmarked: Boolean
    ): List<RideSummary> =
        map { if (it.id == rideId) it.copy(isBookmarked = bookmarked) else it }
}
