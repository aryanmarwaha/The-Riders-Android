package com.theriders.domain.usecase.ride

import com.theriders.domain.model.common.Page
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.repository.MyRidesWindow
import com.theriders.domain.repository.RemoteOutcome
import com.theriders.domain.repository.RideRepository
import javax.inject.Inject

/** Rides tab "Active now": the viewer's ongoing rides. */
class GetActiveRidesUseCase @Inject constructor(private val rideRepository: RideRepository) {
    suspend operator fun invoke(): RemoteOutcome<Page<RideSummary>> =
        rideRepository.getMyRides(MyRidesWindow.ACTIVE, cursor = null, limit = LIMIT)

    private companion object {
        const val LIMIT = 5
    }
}

/** Rides tab "Your upcoming rides": the viewer's rides that haven't started (joined, requested or organizing). */
class GetMyUpcomingRidesPageUseCase @Inject constructor(private val rideRepository: RideRepository) {
    suspend operator fun invoke(
        cursor: String?,
        limit: Int = PAGE_SIZE
    ): RemoteOutcome<Page<RideSummary>> =
        rideRepository.getMyRides(MyRidesWindow.NOT_STARTED, cursor, limit)

    companion object {
        const val PAGE_SIZE = 10
    }
}
