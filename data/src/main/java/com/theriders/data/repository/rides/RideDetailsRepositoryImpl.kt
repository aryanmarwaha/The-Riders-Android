package com.theriders.data.repository.rides

import com.theriders.data.mapper.rides.toDomain
import com.theriders.data.remote.rides.RidesApi
import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.ride.Participant
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.repository.RemoteOutcome
import com.theriders.domain.repository.RideDetailsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class RideDetailsRepositoryImpl @Inject constructor(
    private val api: RidesApi,
    private val errorMapper: MapToSafeApiCall,
) : RideDetailsRepository {

    override suspend fun getRide(rideId: String): RemoteOutcome<RideDetails> =
        call { api.ride(rideId).toDomain() }

    override suspend fun join(rideId: String): RemoteOutcome<RideDetails> =
        call { api.join(rideId).toDomain() }

    override suspend fun leave(rideId: String): RemoteOutcome<RideDetails> =
        call { api.leave(rideId).toDomain() }

    override suspend fun start(rideId: String): RemoteOutcome<RideDetails> =
        call { api.start(rideId).toDomain() }

    override suspend fun complete(rideId: String): RemoteOutcome<RideDetails> =
        call { api.complete(rideId).toDomain() }

    override suspend fun cancel(rideId: String): RemoteOutcome<RideDetails> =
        call { api.cancel(rideId).toDomain() }

    override suspend fun getParticipants(
        rideId: String,
        status: ParticipationStatus,
        cursor: String?,
        limit: Int,
    ): RemoteOutcome<Page<Participant>> = call {
        api.participants(rideId, status = status.name, cursor = cursor, limit = limit)
            .toDomain { it.toDomain() }
    }

    override suspend fun respondToRequest(
        rideId: String,
        userId: String,
        approve: Boolean
    ): RemoteOutcome<Participant> =
        call {
            (if (approve) api.approve(rideId, userId) else api.reject(
                rideId,
                userId
            )).toDomain()
        }

    private suspend fun <T> call(block: suspend () -> T): RemoteOutcome<T> =
        withContext(Dispatchers.IO) { errorMapper.call(block) }
}
