package com.theriders.ui.pages.home.contract

import com.theriders.domain.model.common.RemoteError

/** One-shot UI events (navigation, messages). */
sealed interface HomeEffect {
    data class OpenRide(val rideId: String) : HomeEffect
    data object OpenLogin : HomeEffect
    data object OpenCreateRide : HomeEffect
    data object OpenExploreRoutes : HomeEffect
    data object OpenAllRides : HomeEffect

    /** Non-blocking error (e.g. refresh or bookmark failed while content stays on screen). */
    data class ShowError(val error: RemoteError) : HomeEffect
}
