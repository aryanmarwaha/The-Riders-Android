package com.theriders.ui.pages.rides.contract

/** Side effects the ViewModel runs; each reports back with a [RidesResult]. */
sealed interface RidesCommand {
    /** Greeting period + current viewer from the local snapshot; also refreshes the snapshot from the server. */
    data object LoadGreeting : RidesCommand

    /** [cursor] null = first page. [replace] = the page replaces the list (first load / refresh). */
    data class LoadFeedPage(val generation: Int, val cursor: String?, val replace: Boolean) :
        RidesCommand

    /** The viewer's ongoing rides (none for guests). */
    data class LoadActive(val generation: Int) : RidesCommand

    data class SetBookmark(val rideId: String, val bookmarked: Boolean) : RidesCommand

    /** The server rejected the stored token: drop the session (no result action). */
    data object ClearSession : RidesCommand
}
