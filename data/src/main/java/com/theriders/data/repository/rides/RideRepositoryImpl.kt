package com.theriders.data.repository.rides

import com.theriders.data.mapper.rides.toDomain
import com.theriders.data.remote.rides.RidesApi
import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.repository.MyRidesWindow
import com.theriders.domain.repository.RemoteOutcome
import com.theriders.domain.repository.RideRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class RideRepositoryImpl @Inject constructor(
    private val api: RidesApi,
    private val errorMapper: MapToSafeApiCall,
) : RideRepository {

    private val io: CoroutineDispatcher = Dispatchers.IO

    override suspend fun getUpcomingRides(
        cursor: String?,
        limit: Int
    ): RemoteOutcome<Page<RideSummary>> =
        withContext(io) {
            errorMapper.call {
                api.discover(cursor = cursor, limit = limit).toDomain { it.toDomain() }
            }
        }

    override suspend fun getMyRides(
        window: MyRidesWindow,
        cursor: String?,
        limit: Int,
    ): RemoteOutcome<Page<RideSummary>> =
        withContext(io) {
            errorMapper.call {
                api.mine(role = "ALL", whenFilter = window.name, cursor = cursor, limit = limit)
                    .toDomain { it.toDomain() }
            }
        }

    override suspend fun setBookmarked(rideId: String, bookmarked: Boolean): RemoteOutcome<Unit> =
        withContext(io) {
            errorMapper.call {
                if (bookmarked) api.bookmark(rideId) else api.removeBookmark(rideId)
            }
        }
}
