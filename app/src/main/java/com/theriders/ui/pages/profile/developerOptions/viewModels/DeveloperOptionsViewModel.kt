package com.theriders.ui.pages.profile.developerOptions.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.devoptions.usecase.GetAuthTokenInfoUseCase
import com.theriders.domain.devoptions.usecase.GetBuildInfoUseCase
import com.theriders.domain.devoptions.usecase.GetPushTokenInfoUseCase
import com.theriders.domain.devoptions.usecase.ObserveDeveloperOptionsUseCase
import com.theriders.domain.devoptions.usecase.ReRegisterPushUseCase
import com.theriders.domain.devoptions.usecase.TurnOffDeveloperOptionsUseCase
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsAction
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsCommand
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsEffect
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsIntent
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsResult
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsState
import com.theriders.ui.pages.profile.developerOptions.reducer.DeveloperOptionsReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface DeveloperOptionsViewModel {
    val uiState: StateFlow<DeveloperOptionsState>
    val effects: Flow<DeveloperOptionsEffect>
    fun handleIntent(intent: DeveloperOptionsIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: DeveloperOptionsReducer,
        private val observeDeveloperOptions: ObserveDeveloperOptionsUseCase,
        private val getAuthTokenInfo: GetAuthTokenInfoUseCase,
        private val getPushTokenInfo: GetPushTokenInfoUseCase,
        private val getBuildInfo: GetBuildInfoUseCase,
        private val reRegisterPush: ReRegisterPushUseCase,
        private val turnOffDeveloperOptions: TurnOffDeveloperOptionsUseCase,
    ) : ViewModel(), DeveloperOptionsViewModel {

        private val state =
            MutableStateFlow(DeveloperOptionsState(alwaysOn = observeDeveloperOptions.isAlwaysOn))
        override val uiState: StateFlow<DeveloperOptionsState> = state.asStateFlow()

        private val effectChannel = Channel<DeveloperOptionsEffect>(Channel.BUFFERED)
        override val effects: Flow<DeveloperOptionsEffect> = effectChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                observeDeveloperOptions().collect {
                    dispatch(
                        DeveloperOptionsResult.AvailabilityChanged(
                            it,
                            observeDeveloperOptions.isAlwaysOn
                        )
                    )
                }
            }
            execute(DeveloperOptionsCommand.Load)
        }

        override fun handleIntent(intent: DeveloperOptionsIntent) = dispatch(intent)

        private fun dispatch(action: DeveloperOptionsAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: DeveloperOptionsCommand) {
            when (command) {
                DeveloperOptionsCommand.Load -> viewModelScope.launch {
                    val auth = async { getAuthTokenInfo() }
                    val push = async { getPushTokenInfo() }
                    dispatch(
                        DeveloperOptionsResult.Loaded(
                            auth.await(),
                            push.await(),
                            getBuildInfo()
                        )
                    )
                }

                DeveloperOptionsCommand.ReRegister -> viewModelScope.launch {
                    reRegisterPush()
                    dispatch(DeveloperOptionsResult.ReRegistered)
                }

                // The availability observer then closes the screen.
                DeveloperOptionsCommand.TurnOff -> viewModelScope.launch { turnOffDeveloperOptions() }
            }
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }
    }
}
