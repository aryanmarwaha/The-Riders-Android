package com.theriders.ui.pages.profile.notifications.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.profile.usecase.GetNotificationSettingsUseCase
import com.theriders.domain.profile.usecase.UpdateNotificationSettingsUseCase
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsAction
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsCommand
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsEffect
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsIntent
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsResult
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsState
import com.theriders.ui.pages.profile.notifications.reducer.NotificationSettingsReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface NotificationSettingsViewModel {
    val uiState: StateFlow<NotificationSettingsState>
    val effects: Flow<NotificationSettingsEffect>
    fun handleIntent(intent: NotificationSettingsIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: NotificationSettingsReducer,
        private val getSettings: GetNotificationSettingsUseCase,
        private val updateSettings: UpdateNotificationSettingsUseCase,
    ) : ViewModel(), NotificationSettingsViewModel {

        private val state = MutableStateFlow(NotificationSettingsState())
        override val uiState: StateFlow<NotificationSettingsState> = state.asStateFlow()

        private val effectChannel = Channel<NotificationSettingsEffect>(Channel.BUFFERED)
        override val effects: Flow<NotificationSettingsEffect> = effectChannel.receiveAsFlow()

        /** The last toggle wins: an older save still in flight is cancelled. */
        private var saveJob: Job? = null

        init {
            execute(NotificationSettingsCommand.Load)
        }

        override fun handleIntent(intent: NotificationSettingsIntent) = dispatch(intent)

        private fun dispatch(action: NotificationSettingsAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: NotificationSettingsCommand) {
            when (command) {
                NotificationSettingsCommand.Load -> viewModelScope.launch {
                    when (val result = getSettings()) {
                        is DomainResult.Success -> dispatch(NotificationSettingsResult.Loaded(result.data))
                        is DomainResult.Failure -> dispatch(
                            NotificationSettingsResult.LoadFailed(
                                result.error
                            )
                        )
                    }
                }

                is NotificationSettingsCommand.Save -> {
                    saveJob?.cancel()
                    saveJob = viewModelScope.launch {
                        when (val result = updateSettings(command.settings)) {
                            is DomainResult.Success -> Unit
                            is DomainResult.Failure -> dispatch(
                                NotificationSettingsResult.SaveFailed(
                                    command.previous,
                                    result.error
                                )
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
