package com.theriders.ui.pages.profile.myRides.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.profile.model.MyRidesRole
import com.theriders.domain.profile.model.MyRidesTab

/**
 * My rides: Upcoming / Past / Saved, filtered by role (not on Saved). Cursor-paginated.
 *
 * @param generation bumped when the tab or filter changes; older page results are dropped.
 * @param rides null while the first page of this generation is loading.
 */
data class MyRidesState(
    val viewerId: String? = null,
    val tab: MyRidesTab = MyRidesTab.UPCOMING,
    val role: MyRidesRole = MyRidesRole.ALL,
    val rides: List<RideSummary>? = null,
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false,
    val error: RemoteError? = null,
    val generation: Int = 0,
) {
    val endReached: Boolean get() = rides != null && nextCursor == null
}

sealed interface MyRidesAction

sealed interface MyRidesIntent : MyRidesAction {
    data class Opened(val tab: MyRidesTab, val viewerId: String?) : MyRidesIntent
    data class TabSelected(val tab: MyRidesTab) : MyRidesIntent
    data class RoleSelected(val role: MyRidesRole) : MyRidesIntent
    data object LoadMore : MyRidesIntent
    data object Retry : MyRidesIntent
    data class RideClicked(val rideId: String) : MyRidesIntent
    data object BackClicked : MyRidesIntent
}

sealed interface MyRidesResult : MyRidesAction {
    data class PageLoaded(
        val generation: Int,
        val rides: List<RideSummary>,
        val nextCursor: String?,
        val append: Boolean
    ) : MyRidesResult

    data class PageFailed(val generation: Int, val error: RemoteError) : MyRidesResult
}

sealed interface MyRidesCommand {
    data class LoadPage(
        val generation: Int,
        val tab: MyRidesTab,
        val role: MyRidesRole,
        val cursor: String?
    ) : MyRidesCommand
}

sealed interface MyRidesEffect {
    data class OpenRide(val rideId: String) : MyRidesEffect
    data object Close : MyRidesEffect
    data object OpenLogin : MyRidesEffect
    data class ShowError(val error: RemoteError) : MyRidesEffect
}
