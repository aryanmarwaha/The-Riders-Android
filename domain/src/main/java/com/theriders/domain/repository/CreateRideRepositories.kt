package com.theriders.domain.repository

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.createride.AdminConversation
import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.DraftPhoto
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.PlaceSuggestion
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideDraftSummary
import com.theriders.domain.model.ride.VehicleType
import kotlinx.coroutines.flow.Flow

typealias CreateRideOutcome<T> = DomainResult<T, CreateRideError>

/** Google Places (New). Autocomplete session tokens are handled inside the implementation. */
interface PlacesRepository {

    /** @param near biases results; null = no bias. */
    suspend fun autocomplete(
        query: String,
        near: GeoPoint?
    ): CreateRideOutcome<List<PlaceSuggestion>>

    /** Coordinates and address for a suggestion; ends the autocomplete session. */
    suspend fun resolve(suggestion: PlaceSuggestion): CreateRideOutcome<Place>

    /** The device's last known location (needs the location permission). */
    suspend fun currentLocation(): CreateRideOutcome<Place>

    /** A dropped pin, named by reverse geocoding when possible. */
    suspend fun placeAt(point: GeoPoint): CreateRideOutcome<Place>
}

/** Google Routes API. */
interface RoutesRepository {

    /** @param waypoints START, STOPs, END (2..25). */
    suspend fun computeRoute(
        waypoints: List<GeoPoint>,
        vehicleType: VehicleType
    ): CreateRideOutcome<ComputedRoute>
}

/** Locally saved drafts (Room). */
interface RideDraftRepository {

    /** Most recently edited first. */
    fun observeDrafts(): Flow<List<RideDraftSummary>>

    suspend fun get(id: String): RideDraft?

    suspend fun save(draft: RideDraft)

    suspend fun delete(id: String)

    suspend fun draftIds(): Set<String>
}

/** Photo files that belong to drafts, kept in app storage. */
interface DraftPhotoStore {

    /** Copies and downsizes [sourceUri] (a content:// URI from the picker) into the draft's folder. */
    suspend fun import(draftId: String, sourceUri: String): CreateRideOutcome<DraftPhoto>

    suspend fun delete(photo: DraftPhoto)

    suspend fun deleteAll(draftId: String)

    /** Removes folders of drafts that no longer exist. */
    suspend fun deleteAllExcept(draftIds: Set<String>)
}

/** Publishing to the backend. */
interface RideCreationRepository {

    /**
     * `POST /rides` with `Idempotency-Key = draft.id`: calling it again for the same draft returns the same ride.
     * @return the new ride's id.
     */
    suspend fun createRide(draft: RideDraft): RemoteOutcome<String>

    /** upload-url → PUT to storage → confirm. */
    suspend fun uploadPhoto(rideId: String, photo: DraftPhoto): RemoteOutcome<Unit>
}

/** Chats (`/api/v1/conversations`). */
interface ConversationRepository {

    /** Group chats where the user is OWNER or ADMIN. */
    suspend fun getAdminConversations(
        cursor: String?,
        limit: Int
    ): RemoteOutcome<Page<AdminConversation>>
}
