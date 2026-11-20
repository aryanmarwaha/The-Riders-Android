package com.theriders.data.remote.google

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/** Google Routes API v2 (REST). Base URL [BASE_URL]; the key is added by [com.theriders.data.remote.interceptors.GoogleApiKeyInterceptor]. */
interface RoutesApi {

    @POST("directions/v2:computeRoutes")
    suspend fun computeRoutes(
        @Body body: ComputeRoutesRequestDto,
        @Header("X-Goog-FieldMask") fieldMask: String = FIELD_MASK,
    ): ComputeRoutesResponseDto

    companion object {
        const val BASE_URL = "https://routes.googleapis.com/"
        const val FIELD_MASK =
            "routes.distanceMeters,routes.duration,routes.polyline.encodedPolyline"
    }
}

@Serializable
data class ComputeRoutesRequestDto(
    val origin: RouteWaypointDto,
    val destination: RouteWaypointDto,
    val intermediates: List<RouteWaypointDto> = emptyList(),
    /** DRIVE, TWO_WHEELER or BICYCLE. */
    val travelMode: String,
    /** Only allowed for DRIVE / TWO_WHEELER; omitted (null) for BICYCLE. */
    val routingPreference: String? = null,
    val polylineEncoding: String = "ENCODED_POLYLINE",
)

@Serializable
data class RouteWaypointDto(val location: RouteLocationDto)

@Serializable
data class RouteLocationDto(val latLng: LatLngDto)

@Serializable
data class LatLngDto(val latitude: Double, val longitude: Double)

/** `routes` is absent when no route was found. */
@Serializable
data class ComputeRoutesResponseDto(val routes: List<RouteDto> = emptyList())

@Serializable
data class RouteDto(
    val distanceMeters: Int = 0,
    /** Like "5400s". */
    val duration: String? = null,
    val polyline: EncodedPolylineDto? = null,
)

@Serializable
data class EncodedPolylineDto(val encodedPolyline: String? = null)
