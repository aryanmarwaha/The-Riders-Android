package com.theriders.ui.pages.rides.reducer

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.profile.Viewer
import com.theriders.domain.model.ride.RideSummary
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.rides.contract.FeedLoadStatus
import com.theriders.ui.pages.rides.contract.FeedState
import com.theriders.ui.pages.rides.contract.GreetingState
import com.theriders.ui.pages.rides.contract.RidesAction
import com.theriders.ui.pages.rides.contract.RidesCommand
import com.theriders.ui.pages.rides.contract.RidesEffect
import com.theriders.ui.pages.rides.contract.RidesIntent
import com.theriders.ui.pages.rides.contract.RidesResult
import com.theriders.ui.pages.rides.contract.RidesState
import javax.inject.Inject

private typealias RidesReduction = Reduction<RidesState, RidesCommand, RidesEffect>

/**
 * Pure state machine for the Rides tab. Pagination rules live here:
 * - only one page request at a time; LoadMore is ignored while loading, at the end, or after an error (until Retry);
 * - first load / refresh bump [FeedState.generation]; results from an older generation are dropped;
 * - appended pages skip rides already shown (cursor pages can overlap when data changes between requests);
 * - bookmarks flip optimistically and roll back on failure; in-flight bookmark values survive a refresh.
 */
class RidesReducer @Inject constructor() :
    Reducer<RidesState, RidesAction, RidesCommand, RidesEffect> {

    override fun reduce(state: RidesState, action: RidesAction): RidesReduction = when (action) {
        is RidesIntent -> reduceIntent(state, action)
        is RidesResult -> reduceResult(state, action)
    }

    // ---------------------------------------------------------------- intents

    private fun reduceIntent(state: RidesState, intent: RidesIntent): RidesReduction =
        when (intent) {
            RidesIntent.ScreenOpened ->
            if (state.feed.generation == 0) startFirstPage(
                state,
                loadGreeting = true
            ) else RidesReduction(state)

            RidesIntent.Refresh -> startFirstPage(state, loadGreeting = true)

            // Back on the tab: pick up rides joined / left / started elsewhere without flashing a spinner.
            RidesIntent.Resumed ->
                if (state.feed.generation == 0 || state.feed.loadStatus != FeedLoadStatus.Idle) RidesReduction(
                    state
                )
                else startFirstPage(state, loadGreeting = false, silent = true)

            RidesIntent.LoadMore -> loadNextPage(state)

            RidesIntent.Retry -> when (val status = state.feed.loadStatus) {
            is FeedLoadStatus.Error ->
                if (status.isFirstPage) startFirstPage(state, loadGreeting = false)
                else loadNextPage(state.copy(feed = state.feed.copy(loadStatus = FeedLoadStatus.Idle)))

                else -> RidesReduction(state)
        }

            is RidesIntent.BookmarkClicked -> toggleBookmark(state, intent.rideId)

            is RidesIntent.RideClicked -> RidesReduction(
            state,
                effects = listOf(RidesEffect.OpenRide(intent.rideId))
        )
        // Guests log in first; while the greeting is still loading we let them through (publishing re-checks).
            RidesIntent.CreateRideClicked -> RidesReduction(
            state,
                effects = listOf(if (state.isGuest) RidesEffect.OpenLogin else RidesEffect.OpenCreateRide),
        )

            RidesIntent.ExploreRoutesClicked -> RidesReduction(
            state,
                effects = listOf(RidesEffect.OpenExploreRoutes)
        )

            // My rides' Upcoming tab lists ongoing rides first, so it covers "Active now" too.
            RidesIntent.SeeAllClicked -> RidesReduction(
                state,
                effects = listOf(RidesEffect.OpenMyRides(MY_RIDES_UPCOMING_TAB))
            )

            RidesIntent.LoginClicked -> RidesReduction(
                state,
                effects = listOf(RidesEffect.OpenLogin)
            )

            is RidesIntent.RideChatClicked -> RidesReduction(
                state,
                effects = listOf(RidesEffect.OpenChat(intent.conversationId))
            )
    }

    /**
     * Reloads "Your upcoming rides" from its first page and "Active now".
     * @param silent keep what is on screen without a loading state (resume); errors then only show a message.
     */
    private fun startFirstPage(
        state: RidesState,
        loadGreeting: Boolean,
        silent: Boolean = false
    ): RidesReduction {
        val generation = state.feed.generation + 1
        val feed = state.feed.copy(
            generation = generation,
            loadStatus = when {
                silent -> FeedLoadStatus.Idle
                state.feed.rides.isEmpty() -> FeedLoadStatus.LoadingFirst
                else -> FeedLoadStatus.Refreshing
            },
        )
        val activeGeneration = state.active.generation + 1
        val commands = buildList {
            if (loadGreeting) add(RidesCommand.LoadGreeting)
            add(RidesCommand.LoadActive(activeGeneration))
            add(RidesCommand.LoadFeedPage(generation = generation, cursor = null, replace = true))
        }
        return RidesReduction(
            state.copy(feed = feed, active = state.active.copy(generation = activeGeneration)),
            commands = commands,
        )
    }

    private fun loadNextPage(state: RidesState): RidesReduction {
        val feed = state.feed
        val cursor = feed.nextCursor
        if (feed.loadStatus != FeedLoadStatus.Idle || feed.endReached || cursor == null) return RidesReduction(
            state
        )
        return RidesReduction(
            state.copy(feed = feed.copy(loadStatus = FeedLoadStatus.LoadingMore)),
            commands = listOf(
                RidesCommand.LoadFeedPage(
                    generation = feed.generation,
                    cursor = cursor,
                    replace = false
                )
            ),
        )
    }

    private fun toggleBookmark(state: RidesState, rideId: String): RidesReduction {
        val viewer = (state.greeting as? GreetingState.Ready)?.viewer
        if (viewer == Viewer.Guest) return RidesReduction(
            state,
            effects = listOf(RidesEffect.OpenLogin)
        )

        val feed = state.feed
        val ride = feed.rides.firstOrNull { it.id == rideId }
        if (ride == null || rideId in feed.pendingBookmarks) return RidesReduction(state)

        val newValue = !ride.isBookmarked
        return RidesReduction(
            state.copy(
                feed = feed.copy(
                    rides = feed.rides.withBookmark(rideId, newValue),
                    pendingBookmarks = feed.pendingBookmarks + rideId,
                )
            ),
            commands = listOf(RidesCommand.SetBookmark(rideId, newValue)),
        )
    }

    // ---------------------------------------------------------------- results

    private fun reduceResult(state: RidesState, result: RidesResult): RidesReduction =
        when (result) {
            is RidesResult.GreetingLoaded ->
                RidesReduction(
                    state.copy(
                        greeting = GreetingState.Ready(
                            result.period,
                            result.viewer
                        )
                    )
                )

            is RidesResult.ViewerChanged -> when (val greeting = state.greeting) {
                is GreetingState.Ready -> RidesReduction(state.copy(greeting = greeting.copy(viewer = result.viewer)))
                GreetingState.Loading -> RidesReduction(state) // GreetingLoaded brings the viewer
            }

            is RidesResult.FeedPageLoaded -> onPageLoaded(state, result)

            is RidesResult.ActiveLoaded ->
                if (result.generation != state.active.generation) RidesReduction(state)
                else RidesReduction(state.copy(active = state.active.copy(rides = result.rides)))

            // The upcoming feed reports failures (same request path); the last active rides stay up.
            is RidesResult.ActiveFailed -> RidesReduction(state)

            is RidesResult.FeedPageFailed -> onPageFailed(state, result)

            is RidesResult.BookmarkSaved ->
                RidesReduction(state.copy(feed = state.feed.copy(pendingBookmarks = state.feed.pendingBookmarks - result.rideId)))

            is RidesResult.BookmarkFailed -> {
            val feed = state.feed.copy(
                rides = state.feed.rides.withBookmark(result.rideId, result.previousValue),
                pendingBookmarks = state.feed.pendingBookmarks - result.rideId,
            )
                RidesReduction(
                state.copy(feed = feed),
                    commands = if (result.error == RemoteError.SessionExpired) listOf(RidesCommand.ClearSession) else emptyList(),
                effects = listOf(errorEffect(result.error)),
            )
        }
    }

    private fun onPageLoaded(
        state: RidesState,
        result: RidesResult.FeedPageLoaded
    ): RidesReduction {
        val feed = state.feed
        if (result.generation != feed.generation) return RidesReduction(state) // stale (refreshed meanwhile)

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
        return RidesReduction(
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

    private fun onPageFailed(
        state: RidesState,
        result: RidesResult.FeedPageFailed
    ): RidesReduction {
        val feed = state.feed
        if (result.generation != feed.generation) return RidesReduction(state)

        if (result.error == RemoteError.SessionExpired) {
            // The stored token is no longer accepted: drop it and go to login.
            return RidesReduction(
                state.copy(feed = feed.copy(loadStatus = FeedLoadStatus.Idle)),
                commands = listOf(RidesCommand.ClearSession),
                effects = listOf(RidesEffect.OpenLogin),
            )
        }
        // A failed refresh keeps what is already on screen and only shows a message.
        if (result.wasFirstPage && (feed.rides.isNotEmpty() || feed.endReached)) {
            return RidesReduction(
                state.copy(feed = feed.copy(loadStatus = FeedLoadStatus.Idle)),
                effects = listOf(RidesEffect.ShowError(result.error)),
            )
        }
        return RidesReduction(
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

    private companion object {
        /** `MyRidesTab.UPCOMING.name`. */
        const val MY_RIDES_UPCOMING_TAB = "UPCOMING"
    }

    private fun errorEffect(error: RemoteError): RidesEffect = when (error) {
        RemoteError.LoginRequired, RemoteError.SessionExpired -> RidesEffect.OpenLogin
        else -> RidesEffect.ShowError(error)
    }

    private fun List<RideSummary>.withBookmark(
        rideId: String,
        bookmarked: Boolean
    ): List<RideSummary> =
        map { if (it.id == rideId) it.copy(isBookmarked = bookmarked) else it }
}
