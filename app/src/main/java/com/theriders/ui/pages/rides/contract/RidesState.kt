package com.theriders.ui.pages.rides.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.home.GreetingPeriod
import com.theriders.domain.model.profile.Viewer
import com.theriders.domain.model.ride.RideSummary

/** Whole Rides tab state. Holds domain models; formatting for display happens in the UI mapper. */
data class RidesState(
    val greeting: GreetingState = GreetingState.Loading,
    val feed: FeedState = FeedState(),
) {
    val isGuest: Boolean get() = (greeting as? GreetingState.Ready)?.viewer == Viewer.Guest
}

sealed interface GreetingState {
    data object Loading : GreetingState
    data class Ready(val period: GreetingPeriod, val viewer: Viewer) : GreetingState
}

/**
 * The "Upcoming rides" carousel, paginated by cursor.
 *
 * @param generation bumped on every (re)load from the first page; page results from an older generation are dropped,
 *                   so a slow response from before a refresh can never overwrite newer data.
 * @param pendingBookmarks rides whose bookmark change is in flight (optimistic UI; repeat taps are ignored).
 */
data class FeedState(
    val rides: List<RideSummary> = emptyList(),
    val nextCursor: String? = null,
    val endReached: Boolean = false,
    val loadStatus: FeedLoadStatus = FeedLoadStatus.Idle,
    val generation: Int = 0,
    val pendingBookmarks: Set<String> = emptySet(),
) {
    val isEmpty: Boolean get() = rides.isEmpty() && loadStatus == FeedLoadStatus.Idle && endReached
}

sealed interface FeedLoadStatus {
    data object Idle : FeedLoadStatus

    /** First page, nothing to show yet → skeleton. */
    data object LoadingFirst : FeedLoadStatus

    /** Pull-to-refresh with rides already on screen. */
    data object Refreshing : FeedLoadStatus

    /** Next page → trailing loader in the carousel. */
    data object LoadingMore : FeedLoadStatus

    /** [isFirstPage] = nothing could be shown (full error state); otherwise a trailing retry card. */
    data class Error(val error: RemoteError, val isFirstPage: Boolean) : FeedLoadStatus
}
