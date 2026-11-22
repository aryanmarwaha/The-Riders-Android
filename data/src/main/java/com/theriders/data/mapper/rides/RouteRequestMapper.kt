package com.theriders.data.mapper.rides

import com.theriders.data.remote.rides.RouteRequestDto
import com.theriders.data.remote.rides.WaypointRequestDto
import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.createride.Place

/** Route body shared by create (`POST /rides`) and replace (`PUT /rides/{id}/route`). */
internal fun routeRequest(start: Place, stops: List<Place>, end: Place, route: ComputedRoute) =
    RouteRequestDto(
        encodedPolyline = route.encodedPolyline,
        distanceMeters = route.distanceMeters,
        durationSeconds = route.durationSeconds,
        waypoints = listOf(start.toWaypointRequest("START")) +
                stops.map { it.toWaypointRequest("STOP") } +
                end.toWaypointRequest("END"),
    )

internal fun Place.toWaypointRequest(kind: String) = WaypointRequestDto(
    kind = kind,
    lat = location.lat,
    lng = location.lng,
    name = name.trim().take(200).ifBlank { null },
    placeId = placeId?.take(300),
)
