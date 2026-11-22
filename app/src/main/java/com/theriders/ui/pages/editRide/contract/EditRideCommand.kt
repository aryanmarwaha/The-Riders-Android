package com.theriders.ui.pages.editRide.contract

import com.theriders.domain.model.ride.RideEditForm
import com.theriders.domain.model.ride.RideRouteEdit
import com.theriders.ui.pages.routeEditor.contract.RouteEditorCommand

sealed interface EditRideCommand {
    data class LoadRide(val rideId: String) : EditRideCommand
    data class Validate(
        val original: RideEditForm,
        val form: RideEditForm,
        val participantCount: Int
    ) :
        EditRideCommand

    /** Validates, then sends the new [route] (if any) and the changed fields. */
    data class Save(
        val rideId: String,
        val original: RideEditForm,
        val form: RideEditForm,
        val participantCount: Int,
        val route: RideRouteEdit?,
    ) : EditRideCommand

    data class Route(val command: RouteEditorCommand) : EditRideCommand

    /** Import → upload each → reload the ride. */
    data class AddPhotos(val rideId: String, val uris: List<String>, val alreadyAttached: Int) :
        EditRideCommand

    data class RemovePhoto(val rideId: String, val imageId: String) : EditRideCommand
    data class SetCover(val rideId: String, val imageIds: List<String>, val imageId: String) :
        EditRideCommand
}
