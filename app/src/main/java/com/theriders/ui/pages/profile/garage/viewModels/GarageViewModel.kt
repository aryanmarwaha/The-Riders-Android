package com.theriders.ui.pages.profile.garage.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.profile.usecase.GetGarageUseCase
import com.theriders.ui.pages.profile.garage.contract.GarageAction
import com.theriders.ui.pages.profile.garage.contract.GarageCommand
import com.theriders.ui.pages.profile.garage.contract.GarageEffect
import com.theriders.ui.pages.profile.garage.contract.GarageIntent
import com.theriders.ui.pages.profile.garage.contract.GarageResult
import com.theriders.ui.pages.profile.garage.contract.GarageState
import com.theriders.ui.pages.profile.garage.reducer.GarageReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface GarageViewModel {
    val uiState: StateFlow<GarageState>
    val effects: Flow<GarageEffect>
    fun handleIntent(intent: GarageIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: GarageReducer,
        private val getGarage: GetGarageUseCase,
    ) : ViewModel(), GarageViewModel {

        private val state = MutableStateFlow(GarageState())
        override val uiState: StateFlow<GarageState> = state.asStateFlow()

        private val effectChannel = Channel<GarageEffect>(Channel.BUFFERED)
        override val effects: Flow<GarageEffect> = effectChannel.receiveAsFlow()

        override fun handleIntent(intent: GarageIntent) = dispatch(intent)

        private fun dispatch(action: GarageAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: GarageCommand) {
            when (command) {
                GarageCommand.Load -> viewModelScope.launch {
                    when (val result = getGarage()) {
                        is DomainResult.Success -> dispatch(GarageResult.Loaded(result.data))
                        is DomainResult.Failure -> dispatch(GarageResult.Failed(result.error))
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
