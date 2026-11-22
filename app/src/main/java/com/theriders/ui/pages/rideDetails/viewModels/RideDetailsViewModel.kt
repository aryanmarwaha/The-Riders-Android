package com.theriders.ui.pages.rideDetails.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.usecase.createride.GetAdminConversationsUseCase
import com.theriders.domain.usecase.ride.SetRideBookmarkUseCase
import com.theriders.domain.usecase.ridedetails.ChangeParticipationUseCase
import com.theriders.domain.usecase.ridedetails.ChangeRideLifecycleUseCase
import com.theriders.domain.usecase.ridedetails.GetJoinRequestsUseCase
import com.theriders.domain.usecase.ridedetails.GetRideDetailsUseCase
import com.theriders.domain.usecase.ridedetails.GetRideRidersUseCase
import com.theriders.domain.usecase.ridedetails.ParticipationAction
import com.theriders.domain.usecase.ridedetails.RespondToJoinRequestUseCase
import com.theriders.domain.usecase.ridedetails.RideLifecycleAction
import com.theriders.domain.usecase.ridedetails.SetRideChatUseCase
import com.theriders.domain.usecase.session.ObserveSessionStateUseCase
import com.theriders.graph.Routes
import com.theriders.ui.pages.rideDetails.contract.RideAction
import com.theriders.ui.pages.rideDetails.contract.RideDetailsAction
import com.theriders.ui.pages.rideDetails.contract.RideDetailsCommand
import com.theriders.ui.pages.rideDetails.contract.RideDetailsEffect
import com.theriders.ui.pages.rideDetails.contract.RideDetailsIntent
import com.theriders.ui.pages.rideDetails.contract.RideDetailsResult
import com.theriders.ui.pages.rideDetails.contract.RideDetailsState
import com.theriders.ui.pages.rideDetails.reducer.RideDetailsReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

interface RideDetailsViewModel {
    val uiState: StateFlow<RideDetailsState>
    val effects: Flow<RideDetailsEffect>
    fun handleIntent(intent: RideDetailsIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: RideDetailsReducer,
        savedStateHandle: SavedStateHandle,
        private val getRideDetails: GetRideDetailsUseCase,
        private val getRideRiders: GetRideRidersUseCase,
        private val getJoinRequests: GetJoinRequestsUseCase,
        private val changeParticipation: ChangeParticipationUseCase,
        private val changeRideLifecycle: ChangeRideLifecycleUseCase,
        private val respondToJoinRequest: RespondToJoinRequestUseCase,
        private val setRideBookmark: SetRideBookmarkUseCase,
        private val observeSessionState: ObserveSessionStateUseCase,
        private val getAdminConversations: GetAdminConversationsUseCase,
        private val setRideChat: SetRideChatUseCase,
    ) : ViewModel(), RideDetailsViewModel {

        private val state = MutableStateFlow(RideDetailsState(now = Instant.now()))
        override val uiState: StateFlow<RideDetailsState> = state.asStateFlow()

        private val effectChannel = Channel<RideDetailsEffect>(Channel.BUFFERED)
        override val effects: Flow<RideDetailsEffect> = effectChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                observeSessionState()
                    .map { it !is SessionState.LoggedIn }
                    .distinctUntilChanged()
                    .collect { dispatch(RideDetailsResult.SessionChanged(isGuest = it)) }
            }
            // Keeps "Start ride" in sync with the start window while the screen is open.
            viewModelScope.launch {
                while (isActive) {
                    delay(TICK_MS)
                    dispatch(RideDetailsResult.Ticked(Instant.now()))
                }
            }
            dispatch(RideDetailsIntent.Opened(savedStateHandle.toRoute<Routes.RideDetails>().rideId))
        }

        override fun handleIntent(intent: RideDetailsIntent) = dispatch(intent)

        /**
         * One step of the MVI loop: reducer → new state, one-shot effects, then side-effect commands (whose results
         * come back here as actions). Called on the main thread only, so reductions run strictly one after another.
         */
        private fun dispatch(action: RideDetailsAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        /** Runs a side effect; its outcome is reported by calling [dispatch] with a result action. */
        private fun execute(command: RideDetailsCommand) {
            when (command) {
                is RideDetailsCommand.LoadRide -> launchAndDispatch {
                    when (val result = getRideDetails(command.rideId)) {
                        is DomainResult.Success -> RideDetailsResult.RideLoaded(result.data)
                        is DomainResult.Failure -> RideDetailsResult.RideLoadFailed(result.error)
                    }
                }

                // List failures are silent: the summary card (counts, avatars) is still on screen.
                is RideDetailsCommand.LoadRiders -> viewModelScope.launch {
                    (getRideRiders(command.rideId) as? DomainResult.Success)?.let {
                        dispatch(RideDetailsResult.RidersLoaded(it.data.items))
                    }
                }

                is RideDetailsCommand.LoadRequests -> viewModelScope.launch {
                    (getJoinRequests(command.rideId) as? DomainResult.Success)?.let {
                        dispatch(RideDetailsResult.RequestsLoaded(it.data.items))
                    }
                }

                is RideDetailsCommand.RunAction -> launchAndDispatch {
                    val result = when (command.action) {
                        RideAction.JOIN -> changeParticipation(
                            command.rideId,
                            ParticipationAction.JOIN
                        )

                        RideAction.LEAVE -> changeParticipation(
                            command.rideId,
                            ParticipationAction.LEAVE
                        )

                        RideAction.START -> changeRideLifecycle(
                            command.rideId,
                            RideLifecycleAction.START
                        )

                        RideAction.COMPLETE -> changeRideLifecycle(
                            command.rideId,
                            RideLifecycleAction.COMPLETE
                        )

                        RideAction.CANCEL -> changeRideLifecycle(
                            command.rideId,
                            RideLifecycleAction.CANCEL
                        )
                    }
                    when (result) {
                        is DomainResult.Success -> RideDetailsResult.ActionSucceeded(
                            command.action,
                            result.data
                        )

                        is DomainResult.Failure -> RideDetailsResult.ActionFailed(
                            command.action,
                            result.error
                        )
                    }
                }

                is RideDetailsCommand.SetBookmark -> launchAndDispatch {
                    when (val result = setRideBookmark(command.rideId, command.bookmarked)) {
                        is DomainResult.Success -> RideDetailsResult.BookmarkSaved
                        is DomainResult.Failure -> RideDetailsResult.BookmarkFailed(
                            previous = !command.bookmarked,
                            error = result.error
                        )
                    }
                }

                is RideDetailsCommand.AnswerRequest -> launchAndDispatch {
                    when (val result =
                        respondToJoinRequest(command.rideId, command.userId, command.approve)) {
                        is DomainResult.Success -> RideDetailsResult.RequestAnswered(
                            command.userId,
                            command.approve
                        )

                        is DomainResult.Failure -> RideDetailsResult.RequestAnswerFailed(
                            command.userId,
                            result.error
                        )
                    }
                }

                is RideDetailsCommand.LoadAdminChats -> launchAndDispatch {
                    when (val result = getAdminConversations()) {
                        is DomainResult.Success -> RideDetailsResult.AdminChatsLoaded(result.data.items)
                        is DomainResult.Failure -> RideDetailsResult.AdminChatsFailed(result.error)
                    }
                }

                is RideDetailsCommand.SetChat -> launchAndDispatch {
                    when (val result = setRideChat(command.rideId, command.choice)) {
                        is DomainResult.Success -> RideDetailsResult.ChatLinked(result.data)
                        is DomainResult.Failure -> RideDetailsResult.ChatLinkFailed(result.error)
                    }
                }
            }
        }

        /** viewModelScope runs on the main thread, so [dispatch] stays sequential; use cases switch threads themselves. */
        private inline fun launchAndDispatch(crossinline block: suspend () -> RideDetailsResult) {
            viewModelScope.launch { dispatch(block()) }
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }

        private companion object {
            const val TICK_MS = 60_000L
        }
    }
}
