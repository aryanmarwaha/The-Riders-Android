package com.theriders.ui.pages.home.contract

/** Side effects the ViewModel runs; each reports back with a [HomeResult]. */
sealed interface HomeCommand {
    data object LoadGreeting : HomeCommand

    /** [cursor] null = first page. [replace] = the page replaces the list (first load / refresh). */
    data class LoadFeedPage(val generation: Int, val cursor: String?, val replace: Boolean) :
        HomeCommand

    data class SetBookmark(val rideId: String, val bookmarked: Boolean) : HomeCommand

    /** The server rejected the stored token: drop the session (no result action). */
    data object ClearSession : HomeCommand
}
