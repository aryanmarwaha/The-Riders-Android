package com.theriders.data.repository.explore

import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.data.mapper.rides.toDomain
import com.theriders.data.remote.rides.RidesApi
import com.theriders.domain.explore.model.RideCount
import com.theriders.domain.explore.model.RideSearchParams
import com.theriders.domain.explore.repository.RideSearchRepository
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject

class RideSearchRepositoryImpl @Inject constructor(
    private val api: RidesApi,
    private val errorMapper: MapToSafeApiCall,
) : RideSearchRepository {

    override suspend fun search(
        params: RideSearchParams,
        cursor: String?,
        limit: Int,
    ): RemoteOutcome<Page<RideSummary>> = withContext(Dispatchers.IO) {
        errorMapper.call {
            api.discover(
                cursor = cursor,
                limit = limit,
                q = params.text,
                near = params.nearParam(),
                radiusKm = params.radiusKm,
                from = params.from?.toString(),
                to = params.to?.toString(),
                vehicleType = params.vehicleType?.name,
                minKm = params.minKm,
                maxKm = params.maxKm,
                minDurationMin = params.minDurationMinutes,
                maxDurationMin = params.maxDurationMinutes,
                difficulty = params.difficulties.map { it.name }.sorted()
                    .takeIf { it.isNotEmpty() },
                hasSpots = params.hasSpotsOnly.takeIf { it },
            ).toDomain { it.toDomain() }
        }
    }

    override suspend fun count(params: RideSearchParams): RemoteOutcome<RideCount> =
        withContext(Dispatchers.IO) {
            errorMapper.call {
                val dto = api.count(
                    q = params.text,
                    near = params.nearParam(),
                    radiusKm = params.radiusKm,
                    from = params.from?.toString(),
                    to = params.to?.toString(),
                    vehicleType = params.vehicleType?.name,
                    minKm = params.minKm,
                    maxKm = params.maxKm,
                    minDurationMin = params.minDurationMinutes,
                    maxDurationMin = params.maxDurationMinutes,
                    difficulty = params.difficulties.map { it.name }.sorted()
                        .takeIf { it.isNotEmpty() },
                    hasSpots = params.hasSpotsOnly.takeIf { it },
                )
                RideCount(dto.count, dto.capped)
            }
        }

    /** "lat,lng" with a dot decimal separator whatever the device locale. */
    private fun RideSearchParams.nearParam(): String? =
        near?.let { String.format(Locale.ROOT, "%.6f,%.6f", it.lat, it.lng) }
}
