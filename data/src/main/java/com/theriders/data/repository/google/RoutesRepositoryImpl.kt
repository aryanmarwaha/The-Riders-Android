package com.theriders.data.repository.google

import com.theriders.data.buildconfig.MapsConfig
import com.theriders.data.remote.google.ComputeRoutesRequestDto
import com.theriders.data.remote.google.LatLngDto
import com.theriders.data.remote.google.RouteLocationDto
import com.theriders.data.remote.google.RouteWaypointDto
import com.theriders.data.remote.google.RoutesApi
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.ride.VehicleType
import com.theriders.domain.repository.CreateRideOutcome
import com.theriders.domain.repository.RoutesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/**
 * Motorcycles route as TWO_WHEELER and bicycles as BICYCLE. Those modes aren't available everywhere, so when Google
 * returns no route we fall back to DRIVE (a car route is still a sensible line on the map).
 */
class RoutesRepositoryImpl @Inject constructor(
    private val api: RoutesApi,
    private val config: MapsConfig,
) : RoutesRepository {

    override suspend fun computeRoute(
        waypoints: List<GeoPoint>,
        vehicleType: VehicleType
    ): CreateRideOutcome<ComputedRoute> =
        withContext(Dispatchers.IO) {
            if (!config.isConfigured) return@withContext DomainResult.Failure(
                CreateRideError.Unknown(
                    MISSING_KEY
                )
            )
            if (waypoints.size < 2) return@withContext DomainResult.Failure(CreateRideError.NoRoute)
            try {
                val preferred =
                    if (vehicleType == VehicleType.BICYCLE) MODE_BICYCLE else MODE_TWO_WHEELER
                val route = request(waypoints, preferred) ?: request(waypoints, MODE_DRIVE)
                if (route == null) {
                    DomainResult.Failure(CreateRideError.NoRoute)
                } else {
                    DomainResult.Success(
                        route
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                DomainResult.Failure(CreateRideError.Network)
            } catch (e: HttpException) {
                // 400 = unsupported mode/region for these points → treat like "no route" so DRIVE can be tried.
                DomainResult.Failure(
                    if (e.code() == 400) CreateRideError.NoRoute else CreateRideError.Unknown(
                        "Routes API ${e.code()}"
                    )
                )
            }
        }

    private suspend fun request(points: List<GeoPoint>, mode: String): ComputedRoute? {
        val body = ComputeRoutesRequestDto(
            origin = points.first().toDto(),
            destination = points.last().toDto(),
            intermediates = points.subList(1, points.size - 1).map { it.toDto() },
            travelMode = mode,
            routingPreference = if (mode == MODE_BICYCLE) null else "TRAFFIC_UNAWARE",
        )
        val response = try {
            api.computeRoutes(body)
        } catch (e: HttpException) {
            if (e.code() == 400 && mode != MODE_DRIVE) return null else throw e
        }
        val route = response.routes.firstOrNull() ?: return null
        val polyline = route.polyline?.encodedPolyline?.takeIf { it.isNotBlank() } ?: return null
        val seconds = route.duration?.removeSuffix("s")?.toDoubleOrNull()?.toInt() ?: 0
        return ComputedRoute(polyline, route.distanceMeters, seconds)
    }

    private fun GeoPoint.toDto() = RouteWaypointDto(RouteLocationDto(LatLngDto(lat, lng)))

    private companion object {
        const val MODE_DRIVE = "DRIVE"
        const val MODE_TWO_WHEELER = "TWO_WHEELER"
        const val MODE_BICYCLE = "BICYCLE"
        const val MISSING_KEY = "GOOGLE_MAPS_API_KEY is not set"
    }
}
