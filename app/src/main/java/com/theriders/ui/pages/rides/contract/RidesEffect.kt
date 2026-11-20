package com.theriders.ui.pages.rides.contract

import com.theriders.domain.model.common.RemoteError

/** One-shot UI events (navigation, messages). */
sealed interface RidesEffect {
    data class OpenRide(val rideId: String) : RidesEffect
    data object OpenLogin : RidesEffect
    data object OpenCreateRide : RidesEffect
    data object OpenExploreRoutes : RidesEffect
    data object OpenAllRides : RidesEffect

    /** Non-blocking error (e.g. refresh or bookmark failed while content stays on screen). */
    data class ShowError(val error: RemoteError) : RidesEffect
}
