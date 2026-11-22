package com.theriders.ui.pages.routeEditor.contract

import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.PlaceSuggestion
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.ride.RideRouteEdit
import com.theriders.domain.model.ride.VehicleType
import com.theriders.ui.pages.createRide.contract.PlaceSearchState
import com.theriders.ui.pages.createRide.contract.RouteStatus
import com.theriders.ui.pages.createRide.contract.WaypointSlot

/**
 * A route being edited outside the create flow (Edit ride → Edit route): start, stops, finish and the road route
 * computed for them with [vehicleType].
 *
 * @param route null while it has to be (re)computed for the current points.
 * @param initialKey what the editor opened with; differs from [key] once something changed.
 */
data class RouteEditorState(
    val start: Place?,
    val stops: List<Place>,
    val end: Place?,
    val route: ComputedRoute?,
    val vehicleType: VehicleType,
    val status: RouteStatus = RouteStatus.Idle,
    val search: PlaceSearchState? = null,
    val isLocating: Boolean = false,
    val initialKey: String = keyOf(start, stops, end, vehicleType),
) {
    val waypoints: List<Place> get() = listOfNotNull(start) + stops + listOfNotNull(end)
    val key: String get() = keyOf(start, stops, end, vehicleType)
    val isChanged: Boolean get() = key != initialKey
    val canAddStop: Boolean get() = stops.size < RideDraft.MAX_STOPS

    /** Start and finish set and the road route computed for exactly these points. */
    val isReady: Boolean get() = start != null && end != null && route != null && status == RouteStatus.Idle

    fun toRouteEdit(): RideRouteEdit? {
        val s = start ?: return null
        val e = end ?: return null
        val r = route ?: return null
        return RideRouteEdit(s, stops, e, r)
    }

    companion object {
        fun keyOf(
            start: Place?,
            stops: List<Place>,
            end: Place?,
            vehicleType: VehicleType
        ): String =
            vehicleType.name + "|" + (listOfNotNull(start) + stops + listOfNotNull(end))
                .joinToString(";") { "${it.location.lat},${it.location.lng}" }

        /**
         * Opens on [edit] for [vehicleType]. When [edit] was routed for another vehicle, the route is recomputed
         * right away ([RouteEditorReducer.open] starts that).
         */
        fun of(edit: RideRouteEdit, vehicleType: VehicleType): RouteEditorState = RouteEditorState(
            start = edit.start,
            stops = edit.stops,
            end = edit.end,
            route = edit.route,
            vehicleType = vehicleType,
        )
    }
}

sealed interface RouteEditorAction

sealed interface RouteEditorIntent : RouteEditorAction {
    data class SearchOpened(val slot: WaypointSlot) : RouteEditorIntent
    data class SearchQueryChanged(val query: String) : RouteEditorIntent
    data class SuggestionPicked(val suggestion: PlaceSuggestion) : RouteEditorIntent
    data object UseCurrentLocationClicked : RouteEditorIntent
    data class LocationPermissionResult(val granted: Boolean) : RouteEditorIntent
    data object SearchClosed : RouteEditorIntent
    data class MapLongPressed(val point: GeoPoint) : RouteEditorIntent
    data class RemoveStopClicked(val index: Int) : RouteEditorIntent
    data object RetryRouteClicked : RouteEditorIntent
}

sealed interface RouteEditorResult : RouteEditorAction {
    data class SuggestionsLoaded(val query: String, val suggestions: List<PlaceSuggestion>) :
        RouteEditorResult

    data class SuggestionsFailed(val query: String, val error: CreateRideError) : RouteEditorResult
    data class PlaceResolved(val slot: WaypointSlot, val place: Place) : RouteEditorResult
    data class PlaceFailed(val error: CreateRideError) : RouteEditorResult
    data class RouteComputed(val key: String, val route: ComputedRoute) : RouteEditorResult
    data class RouteFailed(val key: String, val error: CreateRideError) : RouteEditorResult
}

sealed interface RouteEditorCommand {
    /** Debounced by the runner. */
    data class SearchPlaces(val query: String, val near: GeoPoint?) : RouteEditorCommand
    data class ResolveSuggestion(val slot: WaypointSlot, val suggestion: PlaceSuggestion) :
        RouteEditorCommand

    data class ResolveCurrentLocation(val slot: WaypointSlot) : RouteEditorCommand
    data class ResolvePin(val slot: WaypointSlot, val point: GeoPoint) : RouteEditorCommand

    /** The latest one wins (the runner cancels older ones). */
    data class ComputeRoute(
        val key: String,
        val waypoints: List<Place>,
        val vehicleType: VehicleType
    ) :
        RouteEditorCommand
}

sealed interface RouteEditorEffect {
    data object RequestLocationPermission : RouteEditorEffect
    data class ShowError(val error: CreateRideError) : RouteEditorEffect
}
