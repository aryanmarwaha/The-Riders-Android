package com.theriders.ui.pages.profile.rider.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.theriders.domain.common.DomainResult
import com.theriders.domain.profile.usecase.GetRiderProfileUseCase
import com.theriders.domain.profile.usecase.GetRiderStatsUseCase
import com.theriders.domain.profile.usecase.GetRiderUpcomingRidesUseCase
import com.theriders.graph.Routes
import com.theriders.ui.pages.profile.rider.contract.RiderProfileAction
import com.theriders.ui.pages.profile.rider.contract.RiderProfileCommand
import com.theriders.ui.pages.profile.rider.contract.RiderProfileEffect
import com.theriders.ui.pages.profile.rider.contract.RiderProfileIntent
import com.theriders.ui.pages.profile.rider.contract.RiderProfileResult
import com.theriders.ui.pages.profile.rider.contract.RiderProfileState
import com.theriders.ui.pages.profile.rider.reducer.RiderProfileReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface RiderProfileViewModel {
    val uiState: StateFlow<RiderProfileState>
    val effects: Flow<RiderProfileEffect>
    fun handleIntent(intent: RiderProfileIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: RiderProfileReducer,
        savedStateHandle: SavedStateHandle,
        private val getProfile: GetRiderProfileUseCase,
        private val getStats: GetRiderStatsUseCase,
        private val getUpcomingRides: GetRiderUpcomingRidesUseCase,
    ) : ViewModel(), RiderProfileViewModel {

        private val state = MutableStateFlow(RiderProfileState())
        override val uiState: StateFlow<RiderProfileState> = state.asStateFlow()

        private val effectChannel = Channel<RiderProfileEffect>(Channel.BUFFERED)
        override val effects: Flow<RiderProfileEffect> = effectChannel.receiveAsFlow()

        init {
            dispatch(RiderProfileIntent.Opened(savedStateHandle.toRoute<Routes.RiderProfile>().userId))
        }

        override fun handleIntent(intent: RiderProfileIntent) = dispatch(intent)

        private fun dispatch(action: RiderProfileAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: RiderProfileCommand) {
            when (command) {
                // Stats and rides are extras: their failures leave those sections out.
                is RiderProfileCommand.Load -> {
                    viewModelScope.launch {
                        when (val result = getProfile(command.userId)) {
                            is DomainResult.Success -> dispatch(
                                RiderProfileResult.ProfileLoaded(
                                    result.data
                                )
                            )

                            is DomainResult.Failure -> dispatch(
                                RiderProfileResult.ProfileFailed(
                                    result.error
                                )
                            )
                        }
                    }
                    viewModelScope.launch {
                        (getStats(command.userId) as? DomainResult.Success)?.let {
                            dispatch(
                                RiderProfileResult.StatsLoaded(it.data)
                            )
                        }
                    }
                    viewModelScope.launch {
                        (getUpcomingRides(command.userId) as? DomainResult.Success)?.let {
                            dispatch(
                                RiderProfileResult.RidesLoaded(it.data)
                            )
                        }
                    }
                }
            }
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }
    }
}
