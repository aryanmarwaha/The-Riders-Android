package com.theriders.domain.model.createride

data class GeoPoint(val lat: Double, val lng: Double)

/**
 * A resolved point on the route.
 * @param placeId Google place id; null for a dropped pin or the current location.
 */
data class Place(
    val placeId: String?,
    val name: String,
    val address: String?,
    val location: GeoPoint,
)

/** One autocomplete row. Resolve it with `ResolvePlaceUseCase` to get coordinates. */
data class PlaceSuggestion(
    val placeId: String,
    val primaryText: String,
    val secondaryText: String?,
)

/** A road route through the waypoints. [encodedPolyline] is Google's format, precision 5 (what the backend expects). */
data class ComputedRoute(
    val encodedPolyline: String,
    val distanceMeters: Int,
    val durationSeconds: Int,
)
