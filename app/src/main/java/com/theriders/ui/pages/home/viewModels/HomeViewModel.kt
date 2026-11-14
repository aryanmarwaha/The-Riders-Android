package com.theriders.ui.pages.home.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.usecase.home.GetGreetingPeriodUseCase
import com.theriders.domain.usecase.profile.GetViewerUseCase
import com.theriders.domain.usecase.ride.GetUpcomingRidesPageUseCase
import com.theriders.domain.usecase.ride.SetRideBookmarkUseCase
import com.theriders.domain.usecase.session.LogoutUseCase
import com.theriders.domain.usecase.session.ObserveSessionStateUseCase
import com.theriders.ui.pages.home.contract.HomeAction
import com.theriders.ui.pages.home.contract.HomeCommand
import com.theriders.ui.pages.home.contract.HomeEffect
import com.theriders.ui.pages.home.contract.HomeIntent
import com.theriders.ui.pages.home.contract.HomeResult
import com.theriders.ui.pages.home.contract.HomeState
import com.theriders.ui.pages.home.reducer.HomeReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface HomeViewModel {
    val uiState: StateFlow<HomeState>
    val effects: Flow<HomeEffect>
    fun handleIntent(intent: HomeIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: HomeReducer,
        private val getGreetingPeriod: GetGreetingPeriodUseCase,
        private val getViewer: GetViewerUseCase,
        private val getUpcomingRidesPage: GetUpcomingRidesPageUseCase,
        private val setRideBookmark: SetRideBookmarkUseCase,
        private val logout: LogoutUseCase,
        private val observeSessionState: ObserveSessionStateUseCase,
    ) : ViewModel(), HomeViewModel {

        private val state = MutableStateFlow(HomeState())
        override val uiState: StateFlow<HomeState> = state.asStateFlow()

        private val effectChannel = Channel<HomeEffect>(Channel.BUFFERED)
        override val effects: Flow<HomeEffect> = effectChannel.receiveAsFlow()

        init {
            dispatch(HomeIntent.ScreenOpened)
            // Logging in from a guest prompt (or being logged out) returns to this same screen: reload for the new viewer.
            viewModelScope.launch {
                observeSessionState()
                    .map { it.viewerKey() }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect { dispatch(HomeIntent.Refresh) }
            }
        }

        override fun handleIntent(intent: HomeIntent) = dispatch(intent)

        /**
         * One step of the MVI loop: reducer → new state, one-shot effects, then side-effect commands (whose results
         * come back here as actions). Called on the main thread only (Compose callbacks, viewModelScope), so
         * reductions run strictly one after another.
         */
        private fun dispatch(action: HomeAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        /** Runs a side effect; its outcome is reported by calling [dispatch] with a result action. */
        private fun execute(command: HomeCommand) {
            when (command) {
                HomeCommand.LoadGreeting -> launchAndDispatch {
                    HomeResult.GreetingLoaded(period = getGreetingPeriod(), viewer = getViewer())
                }

                is HomeCommand.LoadFeedPage -> launchAndDispatch {
                    when (val result = getUpcomingRidesPage(command.cursor)) {
                        is DomainResult.Success ->
                            HomeResult.FeedPageLoaded(
                                command.generation,
                                result.data,
                                command.replace
                            )

                        is DomainResult.Failure ->
                            HomeResult.FeedPageFailed(
                                command.generation,
                                result.error,
                                wasFirstPage = command.cursor == null
                            )
                    }
                }

                is HomeCommand.SetBookmark -> launchAndDispatch {
                    when (val result = setRideBookmark(command.rideId, command.bookmarked)) {
                        is DomainResult.Success -> HomeResult.BookmarkSaved(command.rideId)
                        is DomainResult.Failure ->
                            HomeResult.BookmarkFailed(
                                command.rideId,
                                previousValue = !command.bookmarked,
                                error = result.error
                            )
                    }
                }

                HomeCommand.ClearSession -> viewModelScope.launch { logout() }
            }
        }

        /** viewModelScope runs on the main thread, so [dispatch] stays sequential; use cases switch to IO themselves. */
        private inline fun launchAndDispatch(crossinline block: suspend () -> HomeResult) {
            viewModelScope.launch { dispatch(block()) }
        }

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
