package com.theriders.domain.explore.repository

import com.theriders.domain.explore.model.RideCount
import com.theriders.domain.explore.model.RideSearchFilters
import com.theriders.domain.explore.model.RideSearchParams
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.flow.Flow

/** Public ride search (`GET /api/v1/rides`, `GET /api/v1/rides/count`); works for guests. */
interface RideSearchRepository {

    /** Upcoming public rides matching [params], soonest first. */
    suspend fun search(
        params: RideSearchParams,
        cursor: String?,
        limit: Int
    ): RemoteOutcome<Page<RideSummary>>

    /** How many rides [search] would return (capped). */
    suspend fun count(params: RideSearchParams): RemoteOutcome<RideCount>
}

/** On-device memory for Explore routes: the last filters and recent search texts. */
interface RideSearchPreferencesRepository {

    /** Null = never saved (first visit). */
    suspend fun loadFilters(): RideSearchFilters?

    suspend fun saveFilters(filters: RideSearchFilters)

    /** Newest first, at most [MAX_RECENT_SEARCHES]. */
    fun observeRecentSearches(): Flow<List<String>>

    suspend fun addRecentSearch(text: String)

    suspend fun clearRecentSearches()

    companion object {
        const val MAX_RECENT_SEARCHES = 8
    }
}
