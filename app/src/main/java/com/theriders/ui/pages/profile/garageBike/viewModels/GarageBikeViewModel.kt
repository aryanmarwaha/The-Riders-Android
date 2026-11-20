package com.theriders.ui.pages.profile.garageBike.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.profile.model.BikeDraft
import com.theriders.domain.profile.usecase.GetGarageUseCase
import com.theriders.domain.profile.usecase.RemoveBikeUseCase
import com.theriders.domain.profile.usecase.SaveBikeUseCase
import com.theriders.graph.Routes
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeAction
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeCommand
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeEffect
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeIntent
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeResult
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeState
import com.theriders.ui.pages.profile.garageBike.reducer.GarageBikeReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface GarageBikeViewModel {
    val uiState: StateFlow<GarageBikeState>
    val effects: Flow<GarageBikeEffect>
    fun handleIntent(intent: GarageBikeIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: GarageBikeReducer,
        savedStateHandle: SavedStateHandle,
        private val getGarage: GetGarageUseCase,
        private val saveBike: SaveBikeUseCase,
        private val removeBike: RemoveBikeUseCase,
    ) : ViewModel(), GarageBikeViewModel {

        private val bikeId = savedStateHandle.toRoute<Routes.GarageBike>().bikeId
        private val state = MutableStateFlow(GarageBikeState(bikeId = bikeId, isLoading = true))
        override val uiState: StateFlow<GarageBikeState> = state.asStateFlow()

        private val effectChannel = Channel<GarageBikeEffect>(Channel.BUFFERED)
        override val effects: Flow<GarageBikeEffect> = effectChannel.receiveAsFlow()

        init {
            // The garage list is small; it also tells whether a new bike will be the first (= primary).
            viewModelScope.launch {
                when (val result = getGarage()) {
                    is DomainResult.Success -> {
                        val bike = bikeId?.let { id -> result.data.firstOrNull { it.id == id } }
                        if (bikeId != null && bike == null) dispatch(
                            GarageBikeResult.LoadFailed(
                                RemoteError.NotFound
                            )
                        )
                        else dispatch(
                            GarageBikeResult.Loaded(
                                bike,
                                isFirst = result.data.isEmpty()
                            )
                        )
                    }

                    is DomainResult.Failure ->
                        if (bikeId == null) dispatch(GarageBikeResult.Loaded(null, isFirst = false))
                        else dispatch(GarageBikeResult.LoadFailed(result.error))
                }
            }
        }

        override fun handleIntent(intent: GarageBikeIntent) = dispatch(intent)

        private fun dispatch(action: GarageBikeAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: GarageBikeCommand) {
            when (command) {
                is GarageBikeCommand.Save -> viewModelScope.launch {
                    val s = command.state
                    val draft = BikeDraft(
                        s.type,
                        s.make,
                        s.model,
                        s.yearValue,
                        s.colour,
                        s.style,
                        s.primary
                    )
                    when (val result = saveBike(s.bikeId, draft)) {
                        is DomainResult.Success -> dispatch(GarageBikeResult.Saved)
                        is DomainResult.Failure -> dispatch(GarageBikeResult.SaveFailed(result.error))
                    }
                }

                is GarageBikeCommand.Remove -> viewModelScope.launch {
                    when (val result = removeBike(command.bikeId)) {
                        is DomainResult.Success -> dispatch(GarageBikeResult.Removed)
                        is DomainResult.Failure -> dispatch(GarageBikeResult.RemoveFailed(result.error))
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
