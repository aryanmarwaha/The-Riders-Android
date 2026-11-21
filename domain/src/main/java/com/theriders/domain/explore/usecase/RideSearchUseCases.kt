package com.theriders.domain.explore.usecase

import com.theriders.domain.common.DomainResult
import com.theriders.domain.explore.model.NearFilter
import com.theriders.domain.explore.model.RideCount
import com.theriders.domain.explore.model.RideSearchFilters
import com.theriders.domain.explore.model.RideSearchParams
import com.theriders.domain.explore.repository.RideSearchPreferencesRepository
import com.theriders.domain.explore.repository.RideSearchRepository
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.PlaceSuggestion
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.repository.CreateRideOutcome
import com.theriders.domain.repository.PlacesRepository
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** One page of Explore routes results. */
class SearchRidesUseCase @Inject constructor(private val repository: RideSearchRepository) {
    suspend operator fun invoke(
        params: RideSearchParams,
        cursor: String?,
        limit: Int = PAGE_SIZE,
    ): RemoteOutcome<Page<RideSummary>> = repository.search(params, cursor, limit)

    companion object {
        const val PAGE_SIZE = 20
    }
}

/** "Show N rides" on the filter sheet. */
class CountRidesUseCase @Inject constructor(private val repository: RideSearchRepository) {
    suspend operator fun invoke(params: RideSearchParams): RemoteOutcome<RideCount> =
        repository.count(params)
}

/** Filters to start Explore routes with: the saved ones, else around the profile's home city (if it resolves). */
class GetInitialRideSearchFiltersUseCase @Inject constructor(
    private val preferences: RideSearchPreferencesRepository,
    private val places: PlacesRepository,
) {
    suspend operator fun invoke(homeCity: String?): RideSearchFilters {
        preferences.loadFilters()?.let { return it }
        val city = homeCity?.trim()?.takeIf { it.isNotEmpty() } ?: return RideSearchFilters()
        val suggestion =
            (places.autocomplete(city, near = null) as? DomainResult.Success)?.data?.firstOrNull()
                ?: return RideSearchFilters()
        val place = (places.resolve(suggestion) as? DomainResult.Success)?.data
            ?: return RideSearchFilters()
        return RideSearchFilters(near = NearFilter.Around(label = city, point = place.location))
    }
}

class SaveRideSearchFiltersUseCase @Inject constructor(private val preferences: RideSearchPreferencesRepository) {
    suspend operator fun invoke(filters: RideSearchFilters) = preferences.saveFilters(filters)
}

class ObserveRecentRideSearchesUseCase @Inject constructor(private val preferences: RideSearchPreferencesRepository) {
    operator fun invoke(): Flow<List<String>> = preferences.observeRecentSearches()
}

class AddRecentRideSearchUseCase @Inject constructor(private val preferences: RideSearchPreferencesRepository) {
    suspend operator fun invoke(text: String) {
        val trimmed = text.trim()
        if (trimmed.length >= MIN_RECENT_LENGTH) preferences.addRecentSearch(trimmed)
    }

    private companion object {
        const val MIN_RECENT_LENGTH = 2
    }
}

class ClearRecentRideSearchesUseCase @Inject constructor(private val preferences: RideSearchPreferencesRepository) {
    suspend operator fun invoke() = preferences.clearRecentSearches()
}

/** "Pick a place…" autocomplete (Google Places). */
class SearchPlacesForRidesUseCase @Inject constructor(private val places: PlacesRepository) {
    suspend operator fun invoke(
        query: String,
        near: GeoPoint?
    ): CreateRideOutcome<List<PlaceSuggestion>> =
        places.autocomplete(query, near)
}

class ResolvePlaceForRidesUseCase @Inject constructor(private val places: PlacesRepository) {
    suspend operator fun invoke(suggestion: PlaceSuggestion): CreateRideOutcome<Place> =
        places.resolve(suggestion)
}

/** "Near me": the device's last known location (the caller asks for the permission first). */
class GetMyLocationUseCase @Inject constructor(private val places: PlacesRepository) {
    suspend operator fun invoke(): DomainResult<GeoPoint, CreateRideError> =
        when (val result = places.currentLocation()) {
            is DomainResult.Success -> DomainResult.Success(result.data.location)
            is DomainResult.Failure -> result
        }
}
