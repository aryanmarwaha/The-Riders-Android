package com.theriders.domain.usecase.createride

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.PlaceSuggestion
import com.theriders.domain.model.ride.VehicleType
import com.theriders.domain.repository.CreateRideOutcome
import com.theriders.domain.repository.PlacesRepository
import com.theriders.domain.repository.RoutesRepository
import javax.inject.Inject

/** Autocomplete. Queries shorter than [MIN_QUERY_LENGTH] return an empty list without a call. */
class SearchPlacesUseCase @Inject constructor(
    private val places: PlacesRepository,
) {
    suspend operator fun invoke(
        query: String,
        near: GeoPoint?
    ): CreateRideOutcome<List<PlaceSuggestion>> {
        val trimmed = query.trim()
        if (trimmed.length < MIN_QUERY_LENGTH) return DomainResult.Success(emptyList())
        return places.autocomplete(trimmed, near)
    }

    companion object {
        const val MIN_QUERY_LENGTH = 2
    }
}

class ResolvePlaceUseCase @Inject constructor(
    private val places: PlacesRepository,
) {
    suspend operator fun invoke(suggestion: PlaceSuggestion): CreateRideOutcome<Place> {
        return places.resolve(suggestion)
    }
}

class GetCurrentLocationPlaceUseCase @Inject constructor(
    private val places: PlacesRepository,
) {
    suspend operator fun invoke(): CreateRideOutcome<Place> {
        return places.currentLocation()
    }
}

class GetPlaceAtUseCase @Inject constructor(
    private val places: PlacesRepository,
) {
    suspend operator fun invoke(point: GeoPoint): CreateRideOutcome<Place> {
        return places.placeAt(point)
    }
}

/** Road route through START, STOPs and END. Needs at least two points. */
class ComputeRouteUseCase @Inject constructor(
    private val routes: RoutesRepository,
) {
    suspend operator fun invoke(
        waypoints: List<Place>,
        vehicleType: VehicleType
    ): CreateRideOutcome<ComputedRoute> {
        if (waypoints.size < 2) return DomainResult.Failure(CreateRideError.NoRoute)
        return routes.computeRoute(waypoints.map { it.location }, vehicleType)
    }
}
