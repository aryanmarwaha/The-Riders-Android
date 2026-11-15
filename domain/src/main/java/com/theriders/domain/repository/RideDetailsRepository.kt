package com.theriders.domain.repository

import com.theriders.domain.model.common.Page
import com.theriders.domain.model.ride.Participant
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDetails

/** One ride and the actions on it (`/api/v1/rides/{id}`). Every action returns the ride as it is now. */
interface RideDetailsRepository {

    /** Public: works for guests. */
    suspend fun getRide(rideId: String): RemoteOutcome<RideDetails>

    /** OPEN → joined; APPROVAL_REQUIRED → pending request. Idempotent. */
    suspend fun join(rideId: String): RemoteOutcome<RideDetails>

    /** Leaves the ride, or withdraws a pending request. */
    suspend fun leave(rideId: String): RemoteOutcome<RideDetails>

    suspend fun start(rideId: String): RemoteOutcome<RideDetails>

    suspend fun complete(rideId: String): RemoteOutcome<RideDetails>

    suspend fun cancel(rideId: String): RemoteOutcome<RideDetails>

    /** JOINED is visible to logged-in users; other statuses to the organizer only. */
    suspend fun getParticipants(
        rideId: String,
        status: ParticipationStatus,
        cursor: String?,
        limit: Int,
    ): RemoteOutcome<Page<Participant>>

    suspend fun respondToRequest(
        rideId: String,
        userId: String,
        approve: Boolean
    ): RemoteOutcome<Participant>
}
