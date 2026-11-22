package com.theriders.ui.pages.routeEditor.reducer

import com.theriders.domain.common.DomainResult
import com.theriders.domain.usecase.createride.ComputeRouteUseCase
import com.theriders.domain.usecase.createride.GetCurrentLocationPlaceUseCase
import com.theriders.domain.usecase.createride.GetPlaceAtUseCase
import com.theriders.domain.usecase.createride.ResolvePlaceUseCase
import com.theriders.domain.usecase.createride.SearchPlacesUseCase
import com.theriders.ui.pages.routeEditor.contract.RouteEditorCommand
import com.theriders.ui.pages.routeEditor.contract.RouteEditorResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Runs [RouteEditorCommand]s for the ViewModel that embeds the route editor: debounces place search and keeps only
 * the latest route computation. One instance per ViewModel (it holds the running jobs).
 */
class RouteEditorCommandRunner @Inject constructor(
    private val searchPlaces: SearchPlacesUseCase,
    private val resolvePlace: ResolvePlaceUseCase,
    private val getCurrentLocationPlace: GetCurrentLocationPlaceUseCase,
    private val getPlaceAt: GetPlaceAtUseCase,
    private val computeRoute: ComputeRouteUseCase,
) {
    private var searchJob: Job? = null
    private var routeJob: Job? = null

    /** [dispatch] is called on [scope]'s dispatcher (main for viewModelScope). */
    fun run(
        scope: CoroutineScope,
        command: RouteEditorCommand,
        dispatch: (RouteEditorResult) -> Unit
    ) {
        when (command) {
            is RouteEditorCommand.SearchPlaces -> {
                searchJob?.cancel()
                searchJob = scope.launch {
                    delay(SEARCH_DEBOUNCE_MS)
                    dispatch(
                        when (val result = searchPlaces(command.query, command.near)) {
                            is DomainResult.Success -> RouteEditorResult.SuggestionsLoaded(
                                command.query,
                                result.data
                            )

                            is DomainResult.Failure -> RouteEditorResult.SuggestionsFailed(
                                command.query,
                                result.error
                            )
                        }
                    )
                }
            }

            is RouteEditorCommand.ResolveSuggestion -> scope.launch {
                dispatch(
                    when (val result = resolvePlace(command.suggestion)) {
                        is DomainResult.Success -> RouteEditorResult.PlaceResolved(
                            command.slot,
                            result.data
                        )

                        is DomainResult.Failure -> RouteEditorResult.PlaceFailed(result.error)
                    }
                )
            }

            is RouteEditorCommand.ResolveCurrentLocation -> scope.launch {
                dispatch(
                    when (val result = getCurrentLocationPlace()) {
                        is DomainResult.Success -> RouteEditorResult.PlaceResolved(
                            command.slot,
                            result.data
                        )

                        is DomainResult.Failure -> RouteEditorResult.PlaceFailed(result.error)
                    }
                )
            }

            is RouteEditorCommand.ResolvePin -> scope.launch {
                dispatch(
                    when (val result = getPlaceAt(command.point)) {
                        is DomainResult.Success -> RouteEditorResult.PlaceResolved(
                            command.slot,
                            result.data
                        )

                        is DomainResult.Failure -> RouteEditorResult.PlaceFailed(result.error)
                    }
                )
            }

            is RouteEditorCommand.ComputeRoute -> {
                routeJob?.cancel()
                routeJob = scope.launch {
                    dispatch(
                        when (val result = computeRoute(command.waypoints, command.vehicleType)) {
                            is DomainResult.Success -> RouteEditorResult.RouteComputed(
                                command.key,
                                result.data
                            )

                            is DomainResult.Failure -> RouteEditorResult.RouteFailed(
                                command.key,
                                result.error
                            )
                        }
                    )
                }
            }
        }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}
