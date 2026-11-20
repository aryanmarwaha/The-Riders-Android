package com.theriders.ui.pages.profile.myRides.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.profile.model.MyRidesTab
import com.theriders.domain.profile.usecase.GetMyRidesPageUseCase
import com.theriders.domain.usecase.session.ObserveSessionStateUseCase
import com.theriders.graph.Routes
import com.theriders.ui.pages.profile.myRides.contract.MyRidesAction
import com.theriders.ui.pages.profile.myRides.contract.MyRidesCommand
import com.theriders.ui.pages.profile.myRides.contract.MyRidesEffect
import com.theriders.ui.pages.profile.myRides.contract.MyRidesIntent
import com.theriders.ui.pages.profile.myRides.contract.MyRidesResult
import com.theriders.ui.pages.profile.myRides.contract.MyRidesState
import com.theriders.ui.pages.profile.myRides.reducer.MyRidesReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface MyRidesViewModel {
    val uiState: StateFlow<MyRidesState>
    val effects: Flow<MyRidesEffect>
    fun handleIntent(intent: MyRidesIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: MyRidesReducer,
        savedStateHandle: SavedStateHandle,
        private val observeSession: ObserveSessionStateUseCase,
        private val getPage: GetMyRidesPageUseCase,
    ) : ViewModel(), MyRidesViewModel {

        private val state = MutableStateFlow(MyRidesState())
        override val uiState: StateFlow<MyRidesState> = state.asStateFlow()

        private val effectChannel = Channel<MyRidesEffect>(Channel.BUFFERED)
        override val effects: Flow<MyRidesEffect> = effectChannel.receiveAsFlow()

        init {
            val tab =
                runCatching { MyRidesTab.valueOf(savedStateHandle.toRoute<Routes.MyRides>().tab) }
                    .getOrDefault(MyRidesTab.UPCOMING)
            viewModelScope.launch {
                val viewerId = (observeSession().first() as? SessionState.LoggedIn)?.session?.userId
                dispatch(MyRidesIntent.Opened(tab, viewerId))
            }
        }

        override fun handleIntent(intent: MyRidesIntent) = dispatch(intent)

        private fun dispatch(action: MyRidesAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: MyRidesCommand) {
            when (command) {
                is MyRidesCommand.LoadPage -> viewModelScope.launch {
                    when (val result = getPage(command.tab, command.role, command.cursor)) {
                        is DomainResult.Success -> dispatch(
                            MyRidesResult.PageLoaded(
                                command.generation,
                                result.data.items,
                                result.data.nextCursor,
                                append = command.cursor != null
                            )
                        )

                        is DomainResult.Failure -> dispatch(
                            MyRidesResult.PageFailed(
                                command.generation,
                                result.error
                            )
                        )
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
