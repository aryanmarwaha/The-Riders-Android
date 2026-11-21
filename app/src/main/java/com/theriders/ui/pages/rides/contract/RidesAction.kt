package com.theriders.ui.pages.rides.contract

import com.theriders.domain.model.common.Page
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.home.GreetingPeriod
import com.theriders.domain.model.profile.Viewer
import com.theriders.domain.model.ride.RideSummary

/** Everything the reducer reacts to. */
sealed interface RidesAction

/** Raised by the UI (or the ViewModel on its behalf). */
sealed interface RidesIntent : RidesAction {
    /** First time the tab is shown; ignored once loaded. */
    data object ScreenOpened : RidesIntent

    /** Pull-to-refresh, or the session changed (login/logout). */
    data object Refresh : RidesIntent

    /** The tab is visible again (back from ride details, another tab, the app): reload quietly, no spinner. */
    data object Resumed : RidesIntent

    /** The carousel scrolled near its end. Safe to send repeatedly. */
    data object LoadMore : RidesIntent

    /** Retry after a failed first or next page. */
    data object Retry : RidesIntent

    data class BookmarkClicked(val rideId: String) : RidesIntent
    data class RideClicked(val rideId: String) : RidesIntent
    data object CreateRideClicked : RidesIntent
    data object ExploreRoutesClicked : RidesIntent
    data object LoginClicked : RidesIntent

    /** "See all" next to "Your upcoming rides" or "Active now": both open My rides on its Upcoming tab. */
    data object SeeAllClicked : RidesIntent

    /** "Crew chat" on an active ride. */
    data class RideChatClicked(val conversationId: String) : RidesIntent
}

/** Raised by the ViewModel when a [RidesCommand] finishes. */
sealed interface RidesResult : RidesAction {
    data class GreetingLoaded(val period: GreetingPeriod, val viewer: Viewer) : RidesResult

    /** The local profile snapshot or the session changed (e.g. the profile was edited or refreshed). */
    data class ViewerChanged(val viewer: Viewer) : RidesResult

    data class FeedPageLoaded(
        val generation: Int,
        val page: Page<RideSummary>,
        val replace: Boolean,
    ) : RidesResult

    data class FeedPageFailed(
        val generation: Int,
        val error: RemoteError,
        val wasFirstPage: Boolean,
    ) : RidesResult

    data class ActiveLoaded(val generation: Int, val rides: List<RideSummary>) : RidesResult

    /** Active rides couldn't load: keep what is shown (the feed reports the error). */
    data class ActiveFailed(val generation: Int, val error: RemoteError) : RidesResult

    data class BookmarkSaved(val rideId: String) : RidesResult

    data class BookmarkFailed(
        val rideId: String,
        val previousValue: Boolean,
        val error: RemoteError,
    ) : RidesResult
}
