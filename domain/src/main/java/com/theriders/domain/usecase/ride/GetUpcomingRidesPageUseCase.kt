package com.theriders.domain.usecase.ride

import com.theriders.domain.model.common.Page
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.repository.RemoteOutcome
import com.theriders.domain.repository.RideRepository
import javax.inject.Inject

/** One page of the "Upcoming rides" feed (guests included). */
class GetUpcomingRidesPageUseCase @Inject constructor(
    private val rideRepository: RideRepository,
) {
    suspend operator fun invoke(
        cursor: String?,
        limit: Int = DEFAULT_PAGE_SIZE
    ): RemoteOutcome<Page<RideSummary>> =
        rideRepository.getUpcomingRides(cursor, limit)

    companion object {
        const val DEFAULT_PAGE_SIZE = 10
    }
}
