package com.theriders.ui.pages.exploreRides.contract

import com.theriders.domain.explore.model.DistanceFilter
import com.theriders.domain.explore.model.DurationFilter
import com.theriders.domain.explore.model.RideCount
import com.theriders.domain.explore.model.RideModeFilter
import com.theriders.domain.explore.model.RideSearchFilters
import com.theriders.domain.explore.model.WhenFilter
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.PlaceSuggestion
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.RideSummary
import java.time.LocalDate

/**
 * Explore routes (ride search). Results follow [query] + [filters]; every new search bumps [generation] so a slow
 * older response can never replace newer results.
 *
 * @param filtersReady the saved / default filters were loaded; nothing is searched before that.
 * @param sheet the filter sheet while open; it edits a draft that only applies on "Show rides".
 */
data class ExploreRidesState(
    val query: String = "",
    val filters: RideSearchFilters = RideSearchFilters(),
    val filtersReady: Boolean = false,
    val results: List<RideSummary> = emptyList(),
    val nextCursor: String? = null,
    val endReached: Boolean = false,
    val status: SearchStatus = SearchStatus.LoadingFirst,
    val generation: Int = 0,
    val recentSearches: List<String> = emptyList(),
    val sheet: FiltersSheetState? = null,
    val pendingBookmarks: Set<String> = emptySet(),
    val isGuest: Boolean = true,
) {
    val isEmpty: Boolean get() = results.isEmpty() && endReached && status == SearchStatus.Idle
}

sealed interface SearchStatus {
    data object Idle : SearchStatus

    /** Nothing to show yet: shimmer. */
    data object LoadingFirst : SearchStatus

    /** New query / filters with results on screen: they stay (dimmed) until the new ones arrive. */
    data object Refreshing : SearchStatus
    data object LoadingMore : SearchStatus
    data class Error(val error: RemoteError, val isFirstPage: Boolean) : SearchStatus
}

/** Sections of the filter sheet; a filter chip opens the sheet scrolled to its section. */
enum class FilterSection { NEAR, WHEN, DISTANCE, DURATION, DIFFICULTY, SPOTS }

/**
 * @param count "Show N rides" for [draft]; null while unknown.
 * @param countGeneration same stale-result rule as [ExploreRidesState.generation].
 * @param placePicker "Pick a place…" search while open.
 * @param pickingDates the date range dialog is open.
 * @param locating "Near me" is waiting for the device location.
 */
data class FiltersSheetState(
    val draft: RideSearchFilters,
    val focus: FilterSection? = null,
    val count: RideCount? = null,
    val countGeneration: Int = 0,
    val placePicker: PlacePickerState? = null,
    val pickingDates: Boolean = false,
    val locating: Boolean = false,
)

data class PlacePickerState(
    val query: String = "",
    val suggestions: List<PlaceSuggestion> = emptyList(),
    val isLoading: Boolean = false,
    val isResolving: Boolean = false,
)

sealed interface ExploreRidesAction

sealed interface ExploreRidesIntent : ExploreRidesAction {
    data object BackClicked : ExploreRidesIntent
    data class QueryChanged(val query: String) : ExploreRidesIntent

    /** Keyboard search action: also remembered as a recent search. */
    data object SearchSubmitted : ExploreRidesIntent
    data class RecentSearchClicked(val text: String) : ExploreRidesIntent
    data object ClearRecentSearchesClicked : ExploreRidesIntent
    data class ModeSelected(val mode: RideModeFilter) : ExploreRidesIntent

    /** Filters button ([section] null) or one of the filter chips. */
    data class FiltersOpened(val section: FilterSection?) : ExploreRidesIntent
    data object ClearAllClicked : ExploreRidesIntent
    data object Refresh : ExploreRidesIntent
    data object LoadMore : ExploreRidesIntent
    data object Retry : ExploreRidesIntent
    data class RideClicked(val rideId: String) : ExploreRidesIntent
    data class BookmarkClicked(val rideId: String) : ExploreRidesIntent

    // ---------------------------------------------------------------- filter sheet (edits the draft)
    data object SheetDismissed : ExploreRidesIntent
    data object SheetReset : ExploreRidesIntent
    data object SheetApplied : ExploreRidesIntent
    data object NearAnywhereClicked : ExploreRidesIntent
    data object NearMeClicked : ExploreRidesIntent

    /** Answer to the location permission prompt that "Near me" asked for. */
    data class LocationPermissionResult(val granted: Boolean) : ExploreRidesIntent
    data class NearRadiusSelected(val radiusKm: Int) : ExploreRidesIntent
    data object PickPlaceClicked : ExploreRidesIntent
    data class PlaceQueryChanged(val query: String) : ExploreRidesIntent
    data class PlaceSuggestionClicked(val suggestion: PlaceSuggestion) : ExploreRidesIntent
    data object PlacePickerClosed : ExploreRidesIntent
    data class WhenSelected(val whenFilter: WhenFilter) : ExploreRidesIntent
    data object PickDatesClicked : ExploreRidesIntent
    data class DatesPicked(val first: LocalDate, val last: LocalDate) : ExploreRidesIntent
    data object DatesDismissed : ExploreRidesIntent
    data class DistanceSelected(val distance: DistanceFilter) : ExploreRidesIntent
    data class DurationSelected(val duration: DurationFilter) : ExploreRidesIntent
    data class DifficultyToggled(val difficulty: RideDifficulty) : ExploreRidesIntent
    data class SpotsOnlyChanged(val spotsOnly: Boolean) : ExploreRidesIntent
}

sealed interface ExploreRidesResult : ExploreRidesAction {
    data class InitialFiltersLoaded(val filters: RideSearchFilters) : ExploreRidesResult
    data class SessionChanged(val isGuest: Boolean) : ExploreRidesResult
    data class RecentSearchesChanged(val texts: List<String>) : ExploreRidesResult
    data class PageLoaded(val generation: Int, val page: Page<RideSummary>, val replace: Boolean) :
        ExploreRidesResult

    data class PageFailed(val generation: Int, val error: RemoteError, val wasFirstPage: Boolean) :
        ExploreRidesResult

    data class CountLoaded(val generation: Int, val count: RideCount) : ExploreRidesResult
    data class CountFailed(val generation: Int) : ExploreRidesResult
    data class MyLocationResolved(val point: GeoPoint?) : ExploreRidesResult
    data class PlaceSuggestionsLoaded(val query: String, val suggestions: List<PlaceSuggestion>) :
        ExploreRidesResult

    data class PlaceResolved(val place: Place?) : ExploreRidesResult
    data class BookmarkSaved(val rideId: String) : ExploreRidesResult
    data class BookmarkFailed(
        val rideId: String,
        val previousValue: Boolean,
        val error: RemoteError
    ) : ExploreRidesResult
}

sealed interface ExploreRidesCommand {
    data object LoadInitialFilters : ExploreRidesCommand

    /**
     * One page for [query] + [filters]. [debounce] = typing: wait a moment, and any newer search cancels this one.
     */
    data class Search(
        val generation: Int,
        val query: String,
        val filters: RideSearchFilters,
        val cursor: String?,
        val replace: Boolean,
        val debounce: Boolean = false,
    ) : ExploreRidesCommand

    /** "Show N rides" for the sheet's draft (debounced; a newer count cancels this one). */
    data class Count(val generation: Int, val query: String, val filters: RideSearchFilters) :
        ExploreRidesCommand

    data class SaveFilters(val filters: RideSearchFilters) : ExploreRidesCommand
    data class AddRecentSearch(val text: String) : ExploreRidesCommand
    data object ClearRecentSearches : ExploreRidesCommand
    data object ResolveMyLocation : ExploreRidesCommand
    data class AutocompletePlaces(val query: String, val near: GeoPoint?) : ExploreRidesCommand
    data class ResolvePlace(val suggestion: PlaceSuggestion) : ExploreRidesCommand
    data class SetBookmark(val rideId: String, val bookmarked: Boolean) : ExploreRidesCommand
}

sealed interface ExploreRidesEffect {
    data object Close : ExploreRidesEffect
    data class OpenRide(val rideId: String) : ExploreRidesEffect
    data object OpenLogin : ExploreRidesEffect
    data object RequestLocationPermission : ExploreRidesEffect
    data class ShowError(val error: RemoteError) : ExploreRidesEffect

    /** "Couldn't find your location" / "Couldn't load that place". */
    data class ShowMessage(val messageRes: Int) : ExploreRidesEffect
}
