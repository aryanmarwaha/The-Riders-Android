package com.theriders.domain.repository

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.ride.RideSummary

typealias RemoteOutcome<T> = DomainResult<T, RemoteError>

/** Rides from the backend (`/api/v1/rides`). */
interface RideRepository {

    /**
     * Upcoming PUBLIC rides, soonest first (public endpoint: works for guests).
     * @param cursor null for the first page, else [com.theriders.domain.model.common.Page.nextCursor].
     */
    suspend fun getUpcomingRides(cursor: String?, limit: Int): RemoteOutcome<Page<RideSummary>>

    /** Idempotent save/unsave. Requires login. */
    suspend fun setBookmarked(rideId: String, bookmarked: Boolean): RemoteOutcome<Unit>
}
