package com.theriders.domain.usecase.ride

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.repository.RemoteOutcome
import com.theriders.domain.repository.RideRepository
import com.theriders.domain.repository.UserSessionRepository
import javax.inject.Inject

/** Saves or unsaves a ride. Guests get [RemoteError.LoginRequired] without a network call. */
class SetRideBookmarkUseCase @Inject constructor(
    private val rideRepository: RideRepository,
    private val userSessionRepository: UserSessionRepository,
) {
    suspend operator fun invoke(rideId: String, bookmarked: Boolean): RemoteOutcome<Unit> {
        if (userSessionRepository.currentSession() == null) return DomainResult.Failure(RemoteError.LoginRequired)
        return rideRepository.setBookmarked(rideId, bookmarked)
    }
}
