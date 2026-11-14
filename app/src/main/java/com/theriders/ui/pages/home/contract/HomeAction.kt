package com.theriders.ui.pages.home.contract

import com.theriders.domain.model.common.Page
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.home.GreetingPeriod
import com.theriders.domain.model.profile.Viewer
import com.theriders.domain.model.ride.RideSummary

/** Everything the reducer reacts to. */
sealed interface HomeAction

/** Raised by the UI (or the ViewModel on its behalf). */
sealed interface HomeIntent : HomeAction {
    /** First time the tab is shown; ignored once loaded. */
    data object ScreenOpened : HomeIntent

    /** Pull-to-refresh, or the session changed (login/logout). */
    data object Refresh : HomeIntent

    /** The carousel scrolled near its end. Safe to send repeatedly. */
    data object LoadMore : HomeIntent

    /** Retry after a failed first or next page. */
    data object Retry : HomeIntent

    data class BookmarkClicked(val rideId: String) : HomeIntent
    data class RideClicked(val rideId: String) : HomeIntent
    data object CreateRideClicked : HomeIntent
    data object ExploreRoutesClicked : HomeIntent
    data object SeeAllClicked : HomeIntent
}

/** Raised by the ViewModel when a [HomeCommand] finishes. */
sealed interface HomeResult : HomeAction {
    data class GreetingLoaded(val period: GreetingPeriod, val viewer: Viewer) : HomeResult

    data class FeedPageLoaded(
        val generation: Int,
        val page: Page<RideSummary>,
        val replace: Boolean,
    ) : HomeResult

    data class FeedPageFailed(
        val generation: Int,
        val error: RemoteError,
        val wasFirstPage: Boolean,
    ) : HomeResult

    data class BookmarkSaved(val rideId: String) : HomeResult

    data class BookmarkFailed(
        val rideId: String,
        val previousValue: Boolean,
        val error: RemoteError,
    ) : HomeResult
}
