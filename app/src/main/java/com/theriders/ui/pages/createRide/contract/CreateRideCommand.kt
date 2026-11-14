package com.theriders.ui.pages.createRide.contract

import com.theriders.domain.model.createride.CreateRideStep
import com.theriders.domain.model.createride.DraftPhoto
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.PlaceSuggestion
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.ride.VehicleType

/** Side effects run by the ViewModel. */
sealed interface CreateRideCommand {
    data class LoadInitialDraft(val draftId: String?) : CreateRideCommand
    data class LoadSavedDraft(val id: String) : CreateRideCommand
    data class DeleteSavedDraft(val id: String) : CreateRideCommand

    /** Debounced autosave. */
    data class SaveDraft(val draft: RideDraft) : CreateRideCommand

    /** Save now (leaving with "Keep as draft"). */
    data class SaveDraftNow(val draft: RideDraft) : CreateRideCommand
    data class DiscardDraft(val draftId: String) : CreateRideCommand

    data class ValidateStep(val step: CreateRideStep, val draft: RideDraft) : CreateRideCommand
    data class ValidateDraft(val draft: RideDraft) : CreateRideCommand

    /** Debounced autocomplete; [near] biases results. */
    data class SearchPlaces(val query: String, val near: GeoPoint?) : CreateRideCommand
    data class ResolveSuggestion(val slot: WaypointSlot, val suggestion: PlaceSuggestion) :
        CreateRideCommand

    data class ResolveCurrentLocation(val slot: WaypointSlot) : CreateRideCommand
    data class ResolvePin(val slot: WaypointSlot, val point: GeoPoint) : CreateRideCommand
    data class ComputeRoute(
        val key: String,
        val waypoints: List<Place>,
        val vehicleType: VehicleType
    ) : CreateRideCommand

    data class ImportPhotos(val draftId: String, val uris: List<String>, val alreadyAttached: Int) :
        CreateRideCommand

    data class DeletePhotoFile(val photo: DraftPhoto) : CreateRideCommand

    data object LoadAdminChats : CreateRideCommand

    data class CreateRide(val draft: RideDraft) : CreateRideCommand

    /** Uploads the photos at [indices] one after another. */
    data class UploadPhotos(val rideId: String, val photos: List<IndexedPhoto>) : CreateRideCommand

    /** All uploads finished: delete the draft's local photo files. */
    data class FinishDraft(val draftId: String) : CreateRideCommand

    /** Stop uploads (user left the screen). */
    data object CancelUploads : CreateRideCommand
}

data class IndexedPhoto(val index: Int, val photo: DraftPhoto)
