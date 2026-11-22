package com.theriders.ui.pages.editRide.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.ride.MEET_UP_MOVED_METERS
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideEditForm
import com.theriders.domain.model.ride.RideEditIssue
import com.theriders.domain.model.ride.RideImage
import com.theriders.domain.model.ride.RideRouteEdit
import com.theriders.domain.model.ride.RideUpdate
import com.theriders.domain.model.ride.VehicleType
import com.theriders.domain.model.ride.metersTo
import com.theriders.domain.model.ride.toRouteEdit
import com.theriders.ui.pages.routeEditor.contract.RouteEditorState

/**
 * Edit a scheduled ride (organizer): route, photos, details, schedule, group size, visibility and joining.
 *
 * @param original the form as loaded; [form] is what's on screen.
 * @param issues shown once Save was pressed ([showIssues]) and kept in sync after that.
 * @param routeEditor the full-screen route editor while open.
 * @param routeEdit a new route accepted from the editor, sent with Save; null = route unchanged.
 * @param routeVehicle the vehicle the shown route was computed for.
 * @param ridersWarning the "riders are going" sheet before saving.
 * @param changedOnServer photos (or the route, after a partial save) were already saved: details must reload.
 */
data class EditRideState(
    val rideId: String = "",
    val ride: RideDetails? = null,
    val original: RideEditForm? = null,
    val form: RideEditForm? = null,
    val loadError: RemoteError? = null,
    val issues: List<RideEditIssue> = emptyList(),
    val showIssues: Boolean = false,
    val isSaving: Boolean = false,
    val dialog: EditRideDialog? = null,
    val routeEditor: RouteEditorState? = null,
    val routeEdit: RideRouteEdit? = null,
    val routeVehicle: VehicleType? = null,
    val ridersWarning: Boolean = false,
    val openChatAfterSave: Boolean = false,
    val photoOp: PhotoOp? = null,
    val uploadProgress: UploadProgress? = null,
    val changedOnServer: Boolean = false,
) {
    val isLoading: Boolean get() = form == null && loadError == null

    /** Something would be sent on Save. */
    val isDirty: Boolean
        get() {
            if (routeEdit != null) return true
            val o = original ?: return false
            val f = form ?: return false
            return !RideUpdate.between(o, f).isEmpty
        }

    /** Riders already going (organizer included): the group size can't go below it. */
    val participantCount: Int get() = ride?.participantCount ?: 0

    /** The route on screen: the edited one, else the published one. */
    val currentRoute: RideRouteEdit? get() = routeEdit ?: ride?.toRouteEdit()

    /** The vehicle changed since the route was computed: offer to re-check it. */
    val showVehicleHint: Boolean
        get() {
            val vehicle = form?.vehicleType ?: return false
            return currentRoute != null && routeVehicle != null && vehicle != VehicleType.UNKNOWN &&
                    routeVehicle != VehicleType.UNKNOWN && vehicle != routeVehicle
        }

    val images: List<RideImage> get() = ride?.images.orEmpty()
    val photoSlotsLeft: Int get() = (RideDraft.MAX_PHOTOS - images.size).coerceAtLeast(0)

    val timeChanged: Boolean
        get() {
            val o = original ?: return false
            val f = form ?: return false
            return o.startsAt != f.startsAt
        }

    /** The meet-up point moved more than [MEET_UP_MOVED_METERS]. */
    val meetUpMoved: Boolean
        get() {
            val newStart = routeEdit?.start?.location ?: return false
            val oldStart = ride?.toRouteEdit()?.start?.location ?: return true
            return oldStart.metersTo(newStart) > MEET_UP_MOVED_METERS
        }

    /** Other riders are going and the meet-up time or place changes: warn before saving. */
    val affectsRiders: Boolean get() = participantCount > 1 && (timeChanged || meetUpMoved)
}

enum class EditRideDialog { DATE, TIME, DISCARD, DISCARD_ROUTE }

enum class PhotoOp { ADDING, REMOVING, COVER }

data class UploadProgress(val done: Int, val total: Int)
