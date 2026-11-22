package com.theriders.ui.pages.editRide.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.createride.RideVisibility
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.RideEditIssue
import com.theriders.domain.model.ride.VehicleType
import com.theriders.ui.pages.routeEditor.contract.RouteEditorIntent
import com.theriders.ui.pages.routeEditor.contract.RouteEditorResult
import java.time.LocalDate
import java.time.LocalTime

sealed interface EditRideAction

sealed interface EditRideIntent : EditRideAction {
    data class Opened(val rideId: String) : EditRideIntent
    data object Retry : EditRideIntent
    data object BackClicked : EditRideIntent
    data object SaveClicked : EditRideIntent
    data object DiscardConfirmed : EditRideIntent
    data object DialogDismissed : EditRideIntent

    data class TitleChanged(val value: String) : EditRideIntent
    data class DescriptionChanged(val value: String) : EditRideIntent
    data class VehicleSelected(val value: VehicleType) : EditRideIntent
    data class PaceSelected(val value: RideDifficulty) : EditRideIntent

    data object DateFieldClicked : EditRideIntent
    data object TimeFieldClicked : EditRideIntent
    data class DatePicked(val date: LocalDate) : EditRideIntent
    data class TimePicked(val time: LocalTime) : EditRideIntent
    data class DurationStepped(val deltaMinutes: Int) : EditRideIntent
    data class GroupSizeStepped(val delta: Int) : EditRideIntent
    data class NoLimitToggled(val noLimit: Boolean) : EditRideIntent
    data class VisibilitySelected(val value: RideVisibility) : EditRideIntent
    data class JoinPolicySelected(val value: JoinPolicy) : EditRideIntent

    // Route
    data object EditRouteClicked : EditRideIntent

    /** The vehicle changed: open the route editor and recompute for the new vehicle. */
    data object RecheckRouteClicked : EditRideIntent
    data object UndoRouteClicked : EditRideIntent
    data class Route(val intent: RouteEditorIntent) : EditRideIntent
    data object RouteDoneClicked : EditRideIntent
    data object RouteCloseClicked : EditRideIntent

    // Riders-affected warning (before saving)
    data class RidersWarningConfirmed(val tellCrew: Boolean) : EditRideIntent
    data object RidersWarningDismissed : EditRideIntent

    // Photos (applied right away)
    data object AddPhotosClicked : EditRideIntent
    data class PhotosPicked(val uris: List<String>) : EditRideIntent
    data class RemovePhotoClicked(val imageId: String) : EditRideIntent
    data class MakeCoverClicked(val imageId: String) : EditRideIntent
}

sealed interface EditRideResult : EditRideAction {
    data class RideLoaded(val ride: RideDetails) : EditRideResult
    data class RideLoadFailed(val error: RemoteError) : EditRideResult

    /** Live re-check after a change, once Save was pressed with problems. */
    data class Validated(val issues: List<RideEditIssue>) : EditRideResult

    /** Save was pressed but the form has problems; nothing was sent. */
    data class SaveBlocked(val issues: List<RideEditIssue>) : EditRideResult
    data class Saved(val ride: RideDetails) : EditRideResult
    data class SaveFailed(val error: RemoteError) : EditRideResult

    /** The new route was saved, the other fields weren't. */
    data class RouteSavedOnly(val ride: RideDetails, val error: RemoteError) : EditRideResult

    data class Route(val result: RouteEditorResult) : EditRideResult

    data class PhotosUpdated(val ride: RideDetails) : EditRideResult
    data class PhotoUploadProgress(val done: Int, val total: Int) : EditRideResult

    /** Uploads finished; [failed] photos couldn't be added. [ride] null = the reload failed. */
    data class PhotosAdded(val ride: RideDetails?, val failed: Int) : EditRideResult
    data class PhotoOpFailed(val error: RemoteError) : EditRideResult
}
