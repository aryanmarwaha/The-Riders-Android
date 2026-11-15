package com.theriders.ui.pages.createRide.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.RideDraft

sealed interface CreateRideEffect {
    /** Leave the flow without publishing. */
    data object Close : CreateRideEffect

    /** Leave after publishing: Home should refresh. */
    data object CloseAfterPublish : CreateRideEffect

    data object OpenLogin : CreateRideEffect
    data object RequestLocationPermission : CreateRideEffect
    data class LaunchPhotoPicker(val remaining: Int) : CreateRideEffect
    data class Share(val draft: RideDraft) : CreateRideEffect

    /** Leave the flow for the published ride's details (Home refreshes too). */
    data class OpenRide(val rideId: String) : CreateRideEffect

    data class ShowRemoteError(val error: RemoteError) : CreateRideEffect
    data class ShowError(val error: CreateRideError) : CreateRideEffect

    /** Some picked photos couldn't be added. */
    data class PhotosSkipped(val failed: Int, val overLimit: Int) : CreateRideEffect
}
