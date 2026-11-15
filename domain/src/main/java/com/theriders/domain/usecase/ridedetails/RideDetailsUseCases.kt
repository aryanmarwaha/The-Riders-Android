package com.theriders.domain.usecase.ridedetails

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.ride.Participant
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.repository.RemoteOutcome
import com.theriders.domain.repository.RideDetailsRepository
import com.theriders.domain.repository.UserSessionRepository
import javax.inject.Inject

class GetRideDetailsUseCase @Inject constructor(
    private val rides: RideDetailsRepository,
) {
    suspend operator fun invoke(rideId: String): RemoteOutcome<RideDetails> = rides.getRide(rideId)
}

/** What a rider (not the organizer) can do with their participation. */
enum class ParticipationAction { JOIN, LEAVE }

/** Join / request to join, or leave / withdraw the request. Guests get [RemoteError.LoginRequired] without a call. */
class ChangeParticipationUseCase @Inject constructor(
    private val rides: RideDetailsRepository,
    private val session: UserSessionRepository,
) {
    suspend operator fun invoke(
        rideId: String,
        action: ParticipationAction
    ): RemoteOutcome<RideDetails> {
        if (session.currentSession() == null) return DomainResult.Failure(RemoteError.LoginRequired)
        return when (action) {
            ParticipationAction.JOIN -> rides.join(rideId)
            ParticipationAction.LEAVE -> rides.leave(rideId)
        }
    }
}

/** Organizer lifecycle actions. */
enum class RideLifecycleAction { START, COMPLETE, CANCEL }

class ChangeRideLifecycleUseCase @Inject constructor(
    private val rides: RideDetailsRepository,
) {
    suspend operator fun invoke(
        rideId: String,
        action: RideLifecycleAction
    ): RemoteOutcome<RideDetails> = when (action) {
        RideLifecycleAction.START -> rides.start(rideId)
        RideLifecycleAction.COMPLETE -> rides.complete(rideId)
        RideLifecycleAction.CANCEL -> rides.cancel(rideId)
    }
}

/** Riders going on the ride (JOINED), oldest first. */
class GetRideRidersUseCase @Inject constructor(
    private val rides: RideDetailsRepository,
) {
    suspend operator fun invoke(
        rideId: String,
        cursor: String? = null,
        limit: Int = PAGE_SIZE
    ): RemoteOutcome<Page<Participant>> =
        rides.getParticipants(rideId, ParticipationStatus.JOINED, cursor, limit)

    companion object {
        const val PAGE_SIZE = 20
    }
}

/** Pending join requests (organizer only). */
class GetJoinRequestsUseCase @Inject constructor(
    private val rides: RideDetailsRepository,
) {
    suspend operator fun invoke(
        rideId: String,
        cursor: String? = null,
        limit: Int = PAGE_SIZE
    ): RemoteOutcome<Page<Participant>> =
        rides.getParticipants(rideId, ParticipationStatus.PENDING, cursor, limit)

    companion object {
        const val PAGE_SIZE = 50
    }
}

class RespondToJoinRequestUseCase @Inject constructor(
    private val rides: RideDetailsRepository,
) {
    suspend operator fun invoke(
        rideId: String,
        userId: String,
        approve: Boolean
    ): RemoteOutcome<Participant> =
        rides.respondToRequest(rideId, userId, approve)
}
