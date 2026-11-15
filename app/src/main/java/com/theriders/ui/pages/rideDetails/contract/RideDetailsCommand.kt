package com.theriders.ui.pages.rideDetails.contract

sealed interface RideDetailsCommand {
    data class LoadRide(val rideId: String) : RideDetailsCommand
    data class LoadRiders(val rideId: String) : RideDetailsCommand
    data class LoadRequests(val rideId: String) : RideDetailsCommand
    data class RunAction(val rideId: String, val action: RideAction) : RideDetailsCommand
    data class SetBookmark(val rideId: String, val bookmarked: Boolean) : RideDetailsCommand
    data class AnswerRequest(val rideId: String, val userId: String, val approve: Boolean) :
        RideDetailsCommand
}
