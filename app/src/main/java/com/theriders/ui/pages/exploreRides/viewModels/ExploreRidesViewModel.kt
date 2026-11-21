package com.theriders.ui.pages.exploreRides.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.explore.model.toParams
import com.theriders.domain.explore.usecase.AddRecentRideSearchUseCase
import com.theriders.domain.explore.usecase.ClearRecentRideSearchesUseCase
import com.theriders.domain.explore.usecase.CountRidesUseCase
import com.theriders.domain.explore.usecase.GetInitialRideSearchFiltersUseCase
import com.theriders.domain.explore.usecase.GetMyLocationUseCase
import com.theriders.domain.explore.usecase.ObserveRecentRideSearchesUseCase
import com.theriders.domain.explore.usecase.ResolvePlaceForRidesUseCase
import com.theriders.domain.explore.usecase.SaveRideSearchFiltersUseCase
import com.theriders.domain.explore.usecase.SearchPlacesForRidesUseCase
import com.theriders.domain.explore.usecase.SearchRidesUseCase
import com.theriders.domain.model.profile.Viewer
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.profile.usecase.ObserveViewerUseCase
import com.theriders.domain.usecase.ride.SetRideBookmarkUseCase
import com.theriders.domain.usecase.session.ObserveSessionStateUseCase
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesAction
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesCommand
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesEffect
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesIntent
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesResult
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesState
import com.theriders.ui.pages.exploreRides.reducer.ExploreRidesReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

interface ExploreRidesViewModel {
    val uiState: StateFlow<ExploreRidesState>
    val effects: Flow<ExploreRidesEffect>
    fun handleIntent(intent: ExploreRidesIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: ExploreRidesReducer,
        private val searchRides: SearchRidesUseCase,
        private val countRides: CountRidesUseCase,
        private val getInitialFilters: GetInitialRideSearchFiltersUseCase,
        private val saveFilters: SaveRideSearchFiltersUseCase,
        private val observeRecentSearches: ObserveRecentRideSearchesUseCase,
        private val addRecentSearch: AddRecentRideSearchUseCase,
        private val clearRecentSearches: ClearRecentRideSearchesUseCase,
        private val searchPlaces: SearchPlacesForRidesUseCase,
        private val resolvePlace: ResolvePlaceForRidesUseCase,
        private val getMyLocation: GetMyLocationUseCase,
        private val setRideBookmark: SetRideBookmarkUseCase,
        private val observeSessionState: ObserveSessionStateUseCase,
        private val observeViewer: ObserveViewerUseCase,
    ) : ViewModel(), ExploreRidesViewModel {

        private val state = MutableStateFlow(ExploreRidesState())
        override val uiState: StateFlow<ExploreRidesState> = state.asStateFlow()

        private val effectChannel = Channel<ExploreRidesEffect>(Channel.BUFFERED)
        override val effects: Flow<ExploreRidesEffect> = effectChannel.receiveAsFlow()

        /** The first-page search in flight: a newer one cancels it (typing fast never stacks requests). */
        private var searchJob: Job? = null
        private var countJob: Job? = null
        private var placesJob: Job? = null

        init {
            viewModelScope.launch {
                observeSessionState().collect {
                    dispatch(ExploreRidesResult.SessionChanged(isGuest = it !is SessionState.LoggedIn))
                }
            }
            viewModelScope.launch {
                observeRecentSearches().collect {
                    dispatch(
                        ExploreRidesResult.RecentSearchesChanged(
                            it
                        )
                    )
                }
            }
            execute(ExploreRidesCommand.LoadInitialFilters)
        }

        override fun handleIntent(intent: ExploreRidesIntent) = dispatch(intent)

        private fun dispatch(action: ExploreRidesAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: ExploreRidesCommand) {
            when (command) {
                ExploreRidesCommand.LoadInitialFilters -> viewModelScope.launch {
                    val homeCity = (observeViewer().first() as? Viewer.Member)?.profile?.homeCity
                    dispatch(ExploreRidesResult.InitialFiltersLoaded(getInitialFilters(homeCity)))
                }

                is ExploreRidesCommand.Search -> {
                    val job = viewModelScope.launch {
                        if (command.debounce) delay(TYPING_DEBOUNCE_MS)
                        val params = command.filters.toParams(
                            command.query,
                            Instant.now(),
                            ZoneId.systemDefault()
                        )
                        val result = when (val outcome = searchRides(params, command.cursor)) {
                            is DomainResult.Success ->
                                ExploreRidesResult.PageLoaded(
                                    command.generation,
                                    outcome.data,
                                    command.replace
                                )

                            is DomainResult.Failure ->
                                ExploreRidesResult.PageFailed(
                                    command.generation,
                                    outcome.error,
                                    command.cursor == null
                                )
                        }
                        dispatch(result)
                    }
                    if (command.replace) {
                        searchJob?.cancel()
                        searchJob = job
                    }
                }

                is ExploreRidesCommand.Count -> {
                    countJob?.cancel()
                    countJob = viewModelScope.launch {
                        delay(COUNT_DEBOUNCE_MS)
                        val params = command.filters.toParams(
                            command.query,
                            Instant.now(),
                            ZoneId.systemDefault()
                        )
                        dispatch(
                            when (val outcome = countRides(params)) {
                                is DomainResult.Success -> ExploreRidesResult.CountLoaded(
                                    command.generation,
                                    outcome.data
                                )

                                is DomainResult.Failure -> ExploreRidesResult.CountFailed(command.generation)
                            }
                        )
                    }
                }

                is ExploreRidesCommand.SaveFilters -> viewModelScope.launch { saveFilters(command.filters) }

                is ExploreRidesCommand.AddRecentSearch -> viewModelScope.launch {
                    addRecentSearch(
                        command.text
                    )
                }

                ExploreRidesCommand.ClearRecentSearches -> viewModelScope.launch { clearRecentSearches() }

                ExploreRidesCommand.ResolveMyLocation -> viewModelScope.launch {
                    val point = (getMyLocation() as? DomainResult.Success)?.data
                    dispatch(ExploreRidesResult.MyLocationResolved(point))
                }

                is ExploreRidesCommand.AutocompletePlaces -> {
                    placesJob?.cancel()
                    placesJob = viewModelScope.launch {
                        delay(PLACES_DEBOUNCE_MS)
                        val suggestions = (searchPlaces(
                            command.query,
                            command.near
                        ) as? DomainResult.Success)?.data
                            .orEmpty()
                        dispatch(
                            ExploreRidesResult.PlaceSuggestionsLoaded(
                                command.query,
                                suggestions
                            )
                        )
                    }
                }

                is ExploreRidesCommand.ResolvePlace -> viewModelScope.launch {
                    val place = (resolvePlace(command.suggestion) as? DomainResult.Success)?.data
                    dispatch(ExploreRidesResult.PlaceResolved(place))
                }

                is ExploreRidesCommand.SetBookmark -> viewModelScope.launch {
                    dispatch(
                        when (val outcome = setRideBookmark(command.rideId, command.bookmarked)) {
                            is DomainResult.Success -> ExploreRidesResult.BookmarkSaved(command.rideId)
                            is DomainResult.Failure ->
                                ExploreRidesResult.BookmarkFailed(
                                    command.rideId,
                                    !command.bookmarked,
                                    outcome.error
                                )
                        }
                    )
                }
            }
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }

        private companion object {
            const val TYPING_DEBOUNCE_MS = 350L
            const val COUNT_DEBOUNCE_MS = 300L
            const val PLACES_DEBOUNCE_MS = 250L
        }
    }
}
