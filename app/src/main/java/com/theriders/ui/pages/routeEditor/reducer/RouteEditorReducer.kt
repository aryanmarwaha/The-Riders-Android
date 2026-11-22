package com.theriders.ui.pages.routeEditor.reducer

import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.Place
import com.theriders.domain.usecase.createride.SearchPlacesUseCase
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.createRide.contract.PlaceSearchState
import com.theriders.ui.pages.createRide.contract.RouteStatus
import com.theriders.ui.pages.createRide.contract.WaypointSlot
import com.theriders.ui.pages.routeEditor.contract.RouteEditorAction
import com.theriders.ui.pages.routeEditor.contract.RouteEditorCommand
import com.theriders.ui.pages.routeEditor.contract.RouteEditorEffect
import com.theriders.ui.pages.routeEditor.contract.RouteEditorIntent
import com.theriders.ui.pages.routeEditor.contract.RouteEditorResult
import com.theriders.ui.pages.routeEditor.contract.RouteEditorState
import javax.inject.Inject

typealias RouteEditorReduction = Reduction<RouteEditorState, RouteEditorCommand, RouteEditorEffect>

/**
 * Pure route-editing state machine (places, pins, stops, road route), embedded by screens that edit a route outside
 * the create flow. Any change to the points or vehicle drops the route and recomputes it; stale results are ignored.
 */
class RouteEditorReducer @Inject constructor() :
    Reducer<RouteEditorState, RouteEditorAction, RouteEditorCommand, RouteEditorEffect> {

    /** Opening: recompute when [state] has no route for its points (e.g. the vehicle changed). */
    fun open(state: RouteEditorState, forceRecompute: Boolean): RouteEditorReduction =
        if (forceRecompute || (state.route == null && state.start != null && state.end != null)) recompute(
            state
        )
        else RouteEditorReduction(state)

    override fun reduce(state: RouteEditorState, action: RouteEditorAction): RouteEditorReduction =
        when (action) {
            is RouteEditorIntent -> reduceIntent(state, action)
            is RouteEditorResult -> reduceResult(state, action)
        }

    private fun reduceIntent(
        state: RouteEditorState,
        intent: RouteEditorIntent
    ): RouteEditorReduction {
        return when (intent) {
            is RouteEditorIntent.SearchOpened ->
                RouteEditorReduction(state.copy(search = PlaceSearchState(intent.slot)))

            is RouteEditorIntent.SearchQueryChanged -> {
                val search = state.search ?: return RouteEditorReduction(state)
                val searchable = intent.query.trim().length >= SearchPlacesUseCase.MIN_QUERY_LENGTH
                RouteEditorReduction(
                    state.copy(
                        search = search.copy(
                            query = intent.query,
                            isSearching = searchable,
                            suggestions = if (searchable) search.suggestions else emptyList(),
                            error = null,
                        )
                    ),
                    commands = listOf(
                        RouteEditorCommand.SearchPlaces(
                            intent.query,
                            (state.start ?: state.end)?.location
                        )
                    ),
                )
            }

            is RouteEditorIntent.SuggestionPicked -> {
                val search = state.search ?: return RouteEditorReduction(state)
                RouteEditorReduction(
                    state.copy(search = search.copy(isResolving = true, error = null)),
                    commands = listOf(
                        RouteEditorCommand.ResolveSuggestion(
                            search.slot,
                            intent.suggestion
                        )
                    ),
                )
            }

            RouteEditorIntent.UseCurrentLocationClicked ->
                RouteEditorReduction(
                    state,
                    effects = listOf(RouteEditorEffect.RequestLocationPermission)
                )

            is RouteEditorIntent.LocationPermissionResult -> {
                val search = state.search
                when {
                    search == null -> RouteEditorReduction(state)
                    !intent.granted -> RouteEditorReduction(
                        state,
                        effects = listOf(RouteEditorEffect.ShowError(CreateRideError.LocationUnavailable)),
                    )

                    else -> RouteEditorReduction(
                        state.copy(isLocating = true),
                        commands = listOf(RouteEditorCommand.ResolveCurrentLocation(search.slot)),
                    )
                }
            }

            RouteEditorIntent.SearchClosed -> RouteEditorReduction(
                state.copy(
                    search = null,
                    isLocating = false
                )
            )

            is RouteEditorIntent.MapLongPressed -> {
                val slot = when {
                    state.start == null -> WaypointSlot.Start
                    state.end == null -> WaypointSlot.End
                    state.canAddStop -> WaypointSlot.NewStop
                    else -> null
                }
                if (slot == null) RouteEditorReduction(state)
                else RouteEditorReduction(
                    state,
                    commands = listOf(RouteEditorCommand.ResolvePin(slot, intent.point))
                )
            }

            is RouteEditorIntent.RemoveStopClicked ->
                changePoints(
                    state,
                    state.copy(stops = state.stops.filterIndexed { i, _ -> i != intent.index })
                )

            RouteEditorIntent.RetryRouteClicked ->
                if (state.status is RouteStatus.Failed) recompute(state) else RouteEditorReduction(
                    state
                )
        }
    }

    private fun reduceResult(
        state: RouteEditorState,
        result: RouteEditorResult
    ): RouteEditorReduction {
        return when (result) {
            is RouteEditorResult.SuggestionsLoaded -> {
                val search = state.search
                if (search == null || search.query != result.query) RouteEditorReduction(state)
                else RouteEditorReduction(
                    state.copy(
                        search = search.copy(
                            suggestions = result.suggestions,
                            isSearching = false,
                            error = null
                        )
                    )
                )
            }

            is RouteEditorResult.SuggestionsFailed -> {
                val search = state.search
                if (search == null || search.query != result.query) RouteEditorReduction(state)
                else RouteEditorReduction(
                    state.copy(
                        search = search.copy(
                            isSearching = false,
                            error = result.error
                        )
                    )
                )
            }

            is RouteEditorResult.PlaceResolved -> {
                val closed = state.copy(search = null, isLocating = false)
                changePoints(closed, applyPlace(closed, result.slot, result.place))
            }

            is RouteEditorResult.PlaceFailed -> RouteEditorReduction(
                state.copy(search = state.search?.copy(isResolving = false), isLocating = false),
                effects = listOf(RouteEditorEffect.ShowError(result.error)),
            )

            is RouteEditorResult.RouteComputed ->
                if (state.status != RouteStatus.Computing(result.key)) RouteEditorReduction(state)
                else RouteEditorReduction(
                    state.copy(
                        route = result.route,
                        status = RouteStatus.Idle
                    )
                )

            is RouteEditorResult.RouteFailed ->
                if (state.status != RouteStatus.Computing(result.key)) RouteEditorReduction(state)
                else RouteEditorReduction(
                    state.copy(
                        status = RouteStatus.Failed(
                            result.key,
                            result.error
                        )
                    )
                )
        }
    }

    /** [updated] has new points: drop the old route and compute one for them (when start and finish are set). */
    private fun changePoints(
        old: RouteEditorState,
        updated: RouteEditorState
    ): RouteEditorReduction =
        if (updated.key == old.key) RouteEditorReduction(updated) else recompute(updated)

    private fun recompute(state: RouteEditorState): RouteEditorReduction {
        val cleared = state.copy(route = null)
        if (cleared.start == null || cleared.end == null) {
            return RouteEditorReduction(cleared.copy(status = RouteStatus.Idle))
        }
        val key = cleared.key
        return RouteEditorReduction(
            cleared.copy(status = RouteStatus.Computing(key)),
            commands = listOf(
                RouteEditorCommand.ComputeRoute(
                    key,
                    cleared.waypoints,
                    cleared.vehicleType
                )
            ),
        )
    }

    private fun applyPlace(
        state: RouteEditorState,
        slot: WaypointSlot,
        place: Place
    ): RouteEditorState =
        when (slot) {
            WaypointSlot.Start -> state.copy(start = place)
            WaypointSlot.End -> state.copy(end = place)
            is WaypointSlot.Stop ->
                if (slot.index in state.stops.indices) state.copy(
                    stops = state.stops.toMutableList().also { it[slot.index] = place })
                else state

            WaypointSlot.NewStop -> if (state.canAddStop) state.copy(stops = state.stops + place) else state
        }
}
