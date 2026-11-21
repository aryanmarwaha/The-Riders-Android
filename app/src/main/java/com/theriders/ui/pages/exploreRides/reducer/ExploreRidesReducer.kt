package com.theriders.ui.pages.exploreRides.reducer

import com.theriders.R
import com.theriders.domain.explore.model.NearFilter
import com.theriders.domain.explore.model.RideSearchFilters
import com.theriders.domain.explore.model.WhenFilter
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.ride.RideSummary
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesAction
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesCommand
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesEffect
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesIntent
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesResult
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesState
import com.theriders.ui.pages.exploreRides.contract.FiltersSheetState
import com.theriders.ui.pages.exploreRides.contract.PlacePickerState
import com.theriders.ui.pages.exploreRides.contract.SearchStatus
import javax.inject.Inject

private typealias ExploreReduction = Reduction<ExploreRidesState, ExploreRidesCommand, ExploreRidesEffect>

/**
 * Explore routes state machine.
 * - Every change of text, mode or applied filters starts a new search generation (typing is debounced by the
 *   ViewModel); stale pages are dropped.
 * - The filter sheet edits a draft; "Show rides" applies it, dismissing discards it. Each draft change re-counts.
 * - Mode chips and applied filters are saved on the device; the search text is only kept as a recent search.
 */
class ExploreRidesReducer @Inject constructor() :
    Reducer<ExploreRidesState, ExploreRidesAction, ExploreRidesCommand, ExploreRidesEffect> {

    override fun reduce(state: ExploreRidesState, action: ExploreRidesAction): ExploreReduction =
        when (action) {
            is ExploreRidesIntent -> reduceIntent(state, action)
            is ExploreRidesResult -> reduceResult(state, action)
        }

    // ---------------------------------------------------------------- intents

    private fun reduceIntent(
        state: ExploreRidesState,
        intent: ExploreRidesIntent
    ): ExploreReduction = when (intent) {
        ExploreRidesIntent.BackClicked -> ExploreReduction(
            state,
            effects = listOf(ExploreRidesEffect.Close)
        )

        is ExploreRidesIntent.QueryChanged ->
            if (intent.query == state.query) ExploreReduction(state)
            else newSearch(state.copy(query = intent.query), debounce = true)

        ExploreRidesIntent.SearchSubmitted -> ExploreReduction(
            state,
            commands = state.query.trim().takeIf { it.isNotEmpty() }
                ?.let { listOf(ExploreRidesCommand.AddRecentSearch(it)) }.orEmpty(),
        )

        is ExploreRidesIntent.RecentSearchClicked -> newSearch(state.copy(query = intent.text))
            .plusCommand(ExploreRidesCommand.AddRecentSearch(intent.text))

        ExploreRidesIntent.ClearRecentSearchesClicked -> ExploreReduction(
            state.copy(recentSearches = emptyList()),
            commands = listOf(ExploreRidesCommand.ClearRecentSearches),
        )

        is ExploreRidesIntent.ModeSelected ->
            if (intent.mode == state.filters.mode) ExploreReduction(state)
            else applyFilters(state, state.filters.copy(mode = intent.mode))

        is ExploreRidesIntent.FiltersOpened -> {
            val sheet = FiltersSheetState(
                draft = state.filters,
                focus = intent.section,
                countGeneration = (state.sheet?.countGeneration ?: 0) + 1,
            )
            ExploreReduction(
                state.copy(sheet = sheet),
                commands = listOf(
                    ExploreRidesCommand.Count(
                        sheet.countGeneration,
                        state.query,
                        sheet.draft
                    )
                ),
            )
        }

        ExploreRidesIntent.ClearAllClicked -> applyFilters(
            state.copy(query = ""),
            RideSearchFilters()
        )

        ExploreRidesIntent.Refresh -> newSearch(state, pullToRefresh = true)

        ExploreRidesIntent.LoadMore -> loadNextPage(state)

        ExploreRidesIntent.Retry -> when (val status = state.status) {
            is SearchStatus.Error ->
                if (status.isFirstPage) newSearch(state)
                else loadNextPage(state.copy(status = SearchStatus.Idle))

            else -> ExploreReduction(state)
        }

        is ExploreRidesIntent.RideClicked ->
            ExploreReduction(state, effects = listOf(ExploreRidesEffect.OpenRide(intent.rideId)))

        is ExploreRidesIntent.BookmarkClicked -> toggleBookmark(state, intent.rideId)

        // ---------------------------------------------------------------- sheet
        ExploreRidesIntent.SheetDismissed -> ExploreReduction(state.copy(sheet = null))

        ExploreRidesIntent.SheetReset -> editDraft(state) { it.resetSheet() }

        ExploreRidesIntent.SheetApplied -> {
            val sheet = state.sheet ?: return ExploreReduction(state)
            applyFilters(state.copy(sheet = null), sheet.draft)
        }

        ExploreRidesIntent.NearAnywhereClicked -> editDraft(state) { it.copy(near = NearFilter.Anywhere) }

        ExploreRidesIntent.NearMeClicked ->
            if (state.sheet == null) ExploreReduction(state)
            else ExploreReduction(
                state,
                effects = listOf(ExploreRidesEffect.RequestLocationPermission)
            )

        is ExploreRidesIntent.LocationPermissionResult -> {
            val sheet = state.sheet
            when {
                sheet == null -> ExploreReduction(state)
                intent.granted -> ExploreReduction(
                    state.copy(sheet = sheet.copy(locating = true)),
                    commands = listOf(ExploreRidesCommand.ResolveMyLocation),
                )

                else -> ExploreReduction(
                    state,
                    effects = listOf(ExploreRidesEffect.ShowMessage(R.string.explore_location_needed)),
                )
            }
        }

        is ExploreRidesIntent.NearRadiusSelected -> editDraft(state) { draft ->
            val near = draft.near as? NearFilter.Around ?: return@editDraft draft
            draft.copy(near = near.copy(radiusKm = intent.radiusKm))
        }

        ExploreRidesIntent.PickPlaceClicked -> {
            val sheet = state.sheet ?: return ExploreReduction(state)
            ExploreReduction(state.copy(sheet = sheet.copy(placePicker = PlacePickerState())))
        }

        is ExploreRidesIntent.PlaceQueryChanged -> {
            val sheet = state.sheet ?: return ExploreReduction(state)
            val picker = sheet.placePicker ?: return ExploreReduction(state)
            val query = intent.query
            val searchable = query.trim().length >= MIN_PLACE_QUERY
            ExploreReduction(
                state.copy(
                    sheet = sheet.copy(
                        placePicker = picker.copy(
                            query = query,
                            suggestions = if (searchable) picker.suggestions else emptyList(),
                            isLoading = searchable,
                        )
                    )
                ),
                commands = if (searchable) {
                    listOf(
                        ExploreRidesCommand.AutocompletePlaces(
                            query.trim(),
                            near = (sheet.draft.near as? NearFilter.Around)?.point,
                        )
                    )
                } else emptyList(),
            )
        }

        is ExploreRidesIntent.PlaceSuggestionClicked -> {
            val sheet = state.sheet ?: return ExploreReduction(state)
            val picker = sheet.placePicker ?: return ExploreReduction(state)
            ExploreReduction(
                state.copy(sheet = sheet.copy(placePicker = picker.copy(isResolving = true))),
                commands = listOf(ExploreRidesCommand.ResolvePlace(intent.suggestion)),
            )
        }

        ExploreRidesIntent.PlacePickerClosed -> {
            val sheet = state.sheet ?: return ExploreReduction(state)
            ExploreReduction(state.copy(sheet = sheet.copy(placePicker = null)))
        }

        is ExploreRidesIntent.WhenSelected -> editDraft(state) { it.copy(whenFilter = intent.whenFilter) }

        ExploreRidesIntent.PickDatesClicked -> {
            val sheet = state.sheet ?: return ExploreReduction(state)
            ExploreReduction(state.copy(sheet = sheet.copy(pickingDates = true)))
        }

        is ExploreRidesIntent.DatesPicked -> {
            val sheet = state.sheet ?: return ExploreReduction(state)
            editDraft(state.copy(sheet = sheet.copy(pickingDates = false))) {
                it.copy(whenFilter = WhenFilter.Between(intent.first, intent.last))
            }
        }

        ExploreRidesIntent.DatesDismissed -> {
            val sheet = state.sheet ?: return ExploreReduction(state)
            ExploreReduction(state.copy(sheet = sheet.copy(pickingDates = false)))
        }

        is ExploreRidesIntent.DistanceSelected -> editDraft(state) { it.copy(distance = intent.distance) }

        is ExploreRidesIntent.DurationSelected -> editDraft(state) { it.copy(duration = intent.duration) }

        is ExploreRidesIntent.DifficultyToggled -> editDraft(state) { draft ->
            val difficulties =
                if (intent.difficulty in draft.difficulties) draft.difficulties - intent.difficulty
                else draft.difficulties + intent.difficulty
            draft.copy(difficulties = difficulties)
        }

        is ExploreRidesIntent.SpotsOnlyChanged -> editDraft(state) { it.copy(hasSpotsOnly = intent.spotsOnly) }
    }

    // ---------------------------------------------------------------- results

    private fun reduceResult(
        state: ExploreRidesState,
        result: ExploreRidesResult
    ): ExploreReduction = when (result) {
        is ExploreRidesResult.InitialFiltersLoaded ->
            if (state.filtersReady) ExploreReduction(state)
            else newSearch(state.copy(filters = result.filters, filtersReady = true))

        is ExploreRidesResult.SessionChanged -> ExploreReduction(state.copy(isGuest = result.isGuest))

        is ExploreRidesResult.RecentSearchesChanged -> ExploreReduction(state.copy(recentSearches = result.texts))

        is ExploreRidesResult.PageLoaded -> onPageLoaded(state, result)

        is ExploreRidesResult.PageFailed -> onPageFailed(state, result)

        is ExploreRidesResult.CountLoaded -> {
            val sheet = state.sheet
            if (sheet == null || sheet.countGeneration != result.generation) ExploreReduction(state)
            else ExploreReduction(state.copy(sheet = sheet.copy(count = result.count)))
        }

        // The button just says "Show rides" when the count is unknown.
        is ExploreRidesResult.CountFailed -> ExploreReduction(state)

        is ExploreRidesResult.MyLocationResolved -> {
            val sheet = state.sheet ?: return ExploreReduction(state)
            val point = result.point
            if (point == null) {
                ExploreReduction(
                    state.copy(sheet = sheet.copy(locating = false)),
                    effects = listOf(ExploreRidesEffect.ShowMessage(R.string.explore_location_unavailable)),
                )
            } else {
                val radius = (sheet.draft.near as? NearFilter.Around)?.radiusKm
                    ?: NearFilter.DEFAULT_RADIUS_KM
                editDraft(state.copy(sheet = sheet.copy(locating = false))) {
                    it.copy(
                        near = NearFilter.Around(
                            label = "",
                            point = point,
                            radiusKm = radius,
                            isMyLocation = true
                        )
                    )
                }
            }
        }

        is ExploreRidesResult.PlaceSuggestionsLoaded -> {
            val sheet = state.sheet
            val picker = sheet?.placePicker
            if (sheet == null || picker == null || picker.query.trim() != result.query) ExploreReduction(
                state
            )
            else ExploreReduction(
                state.copy(
                    sheet = sheet.copy(
                        placePicker = picker.copy(
                            suggestions = result.suggestions,
                            isLoading = false
                        )
                    )
                )
            )
        }

        is ExploreRidesResult.PlaceResolved -> {
            val sheet = state.sheet ?: return ExploreReduction(state)
            val place = result.place
            if (place == null) {
                ExploreReduction(
                    state.copy(sheet = sheet.copy(placePicker = sheet.placePicker?.copy(isResolving = false))),
                    effects = listOf(ExploreRidesEffect.ShowMessage(R.string.explore_place_failed)),
                )
            } else {
                val radius = (sheet.draft.near as? NearFilter.Around)?.radiusKm
                    ?: NearFilter.DEFAULT_RADIUS_KM
                editDraft(state.copy(sheet = sheet.copy(placePicker = null))) {
                    it.copy(
                        near = NearFilter.Around(
                            label = place.name,
                            point = place.location,
                            radiusKm = radius
                        )
                    )
                }
            }
        }

        is ExploreRidesResult.BookmarkSaved ->
            ExploreReduction(state.copy(pendingBookmarks = state.pendingBookmarks - result.rideId))

        is ExploreRidesResult.BookmarkFailed -> ExploreReduction(
            state.copy(
                results = state.results.withBookmark(result.rideId, result.previousValue),
                pendingBookmarks = state.pendingBookmarks - result.rideId,
            ),
            effects = listOf(
                if (result.error == RemoteError.LoginRequired || result.error == RemoteError.SessionExpired) {
                    ExploreRidesEffect.OpenLogin
                } else ExploreRidesEffect.ShowError(result.error)
            ),
        )
    }

    // ---------------------------------------------------------------- helpers

    /** Applies [filters] (mode chip, sheet, clear all): saves them and searches again. */
    private fun applyFilters(
        state: ExploreRidesState,
        filters: RideSearchFilters
    ): ExploreReduction =
        newSearch(state.copy(filters = filters)).plusCommand(ExploreRidesCommand.SaveFilters(filters))

    private fun newSearch(
        state: ExploreRidesState,
        debounce: Boolean = false,
        pullToRefresh: Boolean = false,
    ): ExploreReduction {
        if (!state.filtersReady) return ExploreReduction(state)
        val generation = state.generation + 1
        val status = when {
            state.results.isEmpty() && !pullToRefresh -> SearchStatus.LoadingFirst
            else -> SearchStatus.Refreshing
        }
        return ExploreReduction(
            state.copy(generation = generation, status = status),
            commands = listOf(
                ExploreRidesCommand.Search(
                    generation = generation,
                    query = state.query,
                    filters = state.filters,
                    cursor = null,
                    replace = true,
                    debounce = debounce,
                )
            ),
        )
    }

    private fun loadNextPage(state: ExploreRidesState): ExploreReduction {
        val cursor = state.nextCursor
        if (state.status != SearchStatus.Idle || state.endReached || cursor == null) return ExploreReduction(
            state
        )
        return ExploreReduction(
            state.copy(status = SearchStatus.LoadingMore),
            commands = listOf(
                ExploreRidesCommand.Search(
                    state.generation,
                    state.query,
                    state.filters,
                    cursor,
                    replace = false
                )
            ),
        )
    }

    /** Changes the sheet's draft and asks for a fresh "Show N rides" count. */
    private inline fun editDraft(
        state: ExploreRidesState,
        change: (RideSearchFilters) -> RideSearchFilters,
    ): ExploreReduction {
        val sheet = state.sheet ?: return ExploreReduction(state)
        val draft = change(sheet.draft)
        if (draft == sheet.draft) return ExploreReduction(state)
        val generation = sheet.countGeneration + 1
        return ExploreReduction(
            state.copy(
                sheet = sheet.copy(
                    draft = draft,
                    count = null,
                    countGeneration = generation
                )
            ),
            commands = listOf(ExploreRidesCommand.Count(generation, state.query, draft)),
        )
    }

    private fun toggleBookmark(state: ExploreRidesState, rideId: String): ExploreReduction {
        if (state.isGuest) return ExploreReduction(
            state,
            effects = listOf(ExploreRidesEffect.OpenLogin)
        )
        val ride = state.results.firstOrNull { it.id == rideId }
        if (ride == null || rideId in state.pendingBookmarks) return ExploreReduction(state)
        val value = !ride.isBookmarked
        return ExploreReduction(
            state.copy(
                results = state.results.withBookmark(rideId, value),
                pendingBookmarks = state.pendingBookmarks + rideId,
            ),
            commands = listOf(ExploreRidesCommand.SetBookmark(rideId, value)),
        )
    }

    private fun onPageLoaded(
        state: ExploreRidesState,
        result: ExploreRidesResult.PageLoaded
    ): ExploreReduction {
        if (result.generation != state.generation) return ExploreReduction(state)
        val incoming = result.page.items.map { ride ->
            val local = state.results.firstOrNull { it.id == ride.id }
            if (ride.id in state.pendingBookmarks && local != null) ride.copy(isBookmarked = local.isBookmarked) else ride
        }
        val results = if (result.replace) incoming.distinctBy { it.id }
        else {
            val shown = state.results.mapTo(HashSet()) { it.id }
            state.results + incoming.filter { shown.add(it.id) }
        }
        return ExploreReduction(
            state.copy(
                results = results,
                nextCursor = result.page.nextCursor,
                endReached = result.page.isLastPage,
                status = SearchStatus.Idle,
            )
        )
    }

    private fun onPageFailed(
        state: ExploreRidesState,
        result: ExploreRidesResult.PageFailed
    ): ExploreReduction {
        if (result.generation != state.generation) return ExploreReduction(state)
        return ExploreReduction(
            state.copy(
                status = SearchStatus.Error(
                    result.error,
                    result.wasFirstPage
                )
            )
        )
    }

    private fun ExploreReduction.plusCommand(command: ExploreRidesCommand): ExploreReduction =
        copy(commands = commands + command)

    private fun List<RideSummary>.withBookmark(rideId: String, value: Boolean): List<RideSummary> =
        map { if (it.id == rideId) it.copy(isBookmarked = value) else it }

    private companion object {
        const val MIN_PLACE_QUERY = 2
    }
}
