package com.theriders.ui.pages.rides.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.profile.usecase.ObserveViewerUseCase
import com.theriders.domain.profile.usecase.RefreshMyProfileUseCase
import com.theriders.domain.usecase.home.GetGreetingPeriodUseCase
import com.theriders.domain.model.common.Page
import com.theriders.domain.usecase.ride.GetActiveRidesUseCase
import com.theriders.domain.usecase.ride.GetMyUpcomingRidesPageUseCase
import com.theriders.domain.usecase.ride.SetRideBookmarkUseCase
import com.theriders.domain.usecase.session.LogoutUseCase
import com.theriders.domain.usecase.session.ObserveSessionStateUseCase
import com.theriders.ui.pages.rides.contract.RidesAction
import com.theriders.ui.pages.rides.contract.RidesCommand
import com.theriders.ui.pages.rides.contract.RidesEffect
import com.theriders.ui.pages.rides.contract.RidesIntent
import com.theriders.ui.pages.rides.contract.RidesResult
import com.theriders.ui.pages.rides.contract.RidesState
import com.theriders.ui.pages.rides.reducer.RidesReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface RidesViewModel {
    val uiState: StateFlow<RidesState>
    val effects: Flow<RidesEffect>
    fun handleIntent(intent: RidesIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: RidesReducer,
        private val getGreetingPeriod: GetGreetingPeriodUseCase,
        private val observeViewer: ObserveViewerUseCase,
        private val refreshMyProfile: RefreshMyProfileUseCase,
        private val getMyUpcomingRidesPage: GetMyUpcomingRidesPageUseCase,
        private val getActiveRides: GetActiveRidesUseCase,
        private val setRideBookmark: SetRideBookmarkUseCase,
        private val logout: LogoutUseCase,
        private val observeSessionState: ObserveSessionStateUseCase,
    ) : ViewModel(), RidesViewModel {

        private val state = MutableStateFlow(RidesState())
        override val uiState: StateFlow<RidesState> = state.asStateFlow()

        private val effectChannel = Channel<RidesEffect>(Channel.BUFFERED)
        override val effects: Flow<RidesEffect> = effectChannel.receiveAsFlow()

        init {
            dispatch(RidesIntent.ScreenOpened)
            // The greeting follows the local profile snapshot (edits, refreshes) — no network round trip here.
            viewModelScope.launch {
                observeViewer().collect { dispatch(RidesResult.ViewerChanged(it)) }
            }
            // Logging in from a guest prompt (or being logged out) returns to this same screen: reload for the new viewer.
            viewModelScope.launch {
                observeSessionState()
                    .map { it.viewerKey() }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect { dispatch(RidesIntent.Refresh) }
            }
        }

        override fun handleIntent(intent: RidesIntent) = dispatch(intent)

        /**
         * One step of the MVI loop: reducer → new state, one-shot effects, then side-effect commands (whose results
         * come back here as actions). Called on the main thread only (Compose callbacks, viewModelScope), so
         * reductions run strictly one after another.
         */
        private fun dispatch(action: RidesAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        /** Runs a side effect; its outcome is reported by calling [dispatch] with a result action. */
        private fun execute(command: RidesCommand) {
            when (command) {
                RidesCommand.LoadGreeting -> {
                    // Refresh only writes the snapshot; the observer above updates the greeting.
                    viewModelScope.launch { refreshMyProfile() }
                    launchAndDispatch {
                        RidesResult.GreetingLoaded(
                            period = getGreetingPeriod(),
                            viewer = observeViewer().first()
                        )
                    }
                }

                // Guests have no rides of their own: an empty last page (the screen shows the login card).
                is RidesCommand.LoadFeedPage -> launchAndDispatch {
                    if (!isLoggedIn()) {
                        return@launchAndDispatch RidesResult.FeedPageLoaded(
                            command.generation,
                            Page(emptyList(), nextCursor = null),
                            command.replace,
                        )
                    }
                    when (val result = getMyUpcomingRidesPage(command.cursor)) {
                        is DomainResult.Success ->
                            RidesResult.FeedPageLoaded(
                                command.generation,
                                result.data,
                                command.replace
                            )

                        is DomainResult.Failure ->
                            RidesResult.FeedPageFailed(
                                command.generation,
                                result.error,
                                wasFirstPage = command.cursor == null
                            )
                    }
                }

                is RidesCommand.LoadActive -> launchAndDispatch {
                    if (!isLoggedIn()) return@launchAndDispatch RidesResult.ActiveLoaded(
                        command.generation,
                        emptyList()
                    )
                    when (val result = getActiveRides()) {
                        is DomainResult.Success -> RidesResult.ActiveLoaded(
                            command.generation,
                            result.data.items
                        )

                        is DomainResult.Failure -> RidesResult.ActiveFailed(
                            command.generation,
                            result.error
                        )
                    }
                }

                is RidesCommand.SetBookmark -> launchAndDispatch {
                    when (val result = setRideBookmark(command.rideId, command.bookmarked)) {
                        is DomainResult.Success -> RidesResult.BookmarkSaved(command.rideId)
                        is DomainResult.Failure ->
                            RidesResult.BookmarkFailed(
                                command.rideId,
                                previousValue = !command.bookmarked,
                                error = result.error
                            )
                    }
                }

                RidesCommand.ClearSession -> viewModelScope.launch { logout() }
            }
        }

        /** viewModelScope runs on the main thread, so [dispatch] stays sequential; use cases switch to IO themselves. */
        private inline fun launchAndDispatch(crossinline block: suspend () -> RidesResult) {
            viewModelScope.launch { dispatch(block()) }
        }

        private suspend fun isLoggedIn(): Boolean =
            observeSessionState().first() is SessionState.LoggedIn

        private fun SessionState.viewerKey(): String = when (this) {
            is SessionState.LoggedIn -> session.userId
            SessionState.Guest, SessionState.LoggedOut -> GUEST_KEY
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }

        private companion object {
            const val GUEST_KEY = "guest"
        }
    }
}
