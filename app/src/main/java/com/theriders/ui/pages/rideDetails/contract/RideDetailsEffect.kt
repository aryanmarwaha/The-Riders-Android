package com.theriders.ui.pages.rideDetails.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDetails

sealed interface RideDetailsEffect {
    data object Close : RideDetailsEffect
    data object OpenLogin : RideDetailsEffect
    data class Share(val ride: RideDetails) : RideDetailsEffect
    data class OpenMaps(val ride: RideDetails) : RideDetailsEffect
    data class OpenChat(val conversationId: String) : RideDetailsEffect
    data class OpenRider(val userId: String) : RideDetailsEffect
    data class OpenEdit(val rideId: String) : RideDetailsEffect

    /** A crew chat was linked from the sheet. */
    data object ChatLinked : RideDetailsEffect

    /** Short confirmation after an action ("You're going", "Request sent", …). */
    data class ActionDone(
        val action: RideAction,
        val ride: RideDetails,
        /** The viewer's participation before the action (tells "left" from "withdrew the request"). */
        val previousStatus: ParticipationStatus?,
    ) : RideDetailsEffect

    data class ShowError(val error: RemoteError) : RideDetailsEffect
}
