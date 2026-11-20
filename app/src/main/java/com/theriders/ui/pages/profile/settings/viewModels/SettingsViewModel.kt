package com.theriders.ui.pages.profile.settings.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.profile.usecase.DeleteAccountUseCase
import com.theriders.domain.profile.usecase.GetPasswordStatusUseCase
import com.theriders.domain.profile.usecase.ObserveMyProfileUseCase
import com.theriders.domain.profile.usecase.SetPasswordUseCase
import com.theriders.domain.usecase.session.LogoutUseCase
import com.theriders.ui.pages.profile.settings.contract.SettingsAction
import com.theriders.ui.pages.profile.settings.contract.SettingsCommand
import com.theriders.ui.pages.profile.settings.contract.SettingsEffect
import com.theriders.ui.pages.profile.settings.contract.SettingsIntent
import com.theriders.ui.pages.profile.settings.contract.SettingsResult
import com.theriders.ui.pages.profile.settings.contract.SettingsState
import com.theriders.ui.pages.profile.settings.reducer.SettingsReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface SettingsViewModel {
    val uiState: StateFlow<SettingsState>
    val effects: Flow<SettingsEffect>
    fun handleIntent(intent: SettingsIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: SettingsReducer,
        private val observeMyProfile: ObserveMyProfileUseCase,
        private val getPasswordStatus: GetPasswordStatusUseCase,
        private val setPassword: SetPasswordUseCase,
        private val logout: LogoutUseCase,
        private val deleteAccount: DeleteAccountUseCase,
    ) : ViewModel(), SettingsViewModel {

        private val state = MutableStateFlow(SettingsState())
        override val uiState: StateFlow<SettingsState> = state.asStateFlow()

        private val effectChannel = Channel<SettingsEffect>(Channel.BUFFERED)
        override val effects: Flow<SettingsEffect> = effectChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                observeMyProfile().collect {
                    dispatch(
                        SettingsResult.ProfileChanged(
                            it
                        )
                    )
                }
            }
            viewModelScope.launch {
                (getPasswordStatus() as? DomainResult.Success)?.let {
                    dispatch(
                        SettingsResult.PasswordStatusLoaded(
                            it.data
                        )
                    )
                }
            }
        }

        override fun handleIntent(intent: SettingsIntent) = dispatch(intent)

        private fun dispatch(action: SettingsAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: SettingsCommand) {
            when (command) {
                is SettingsCommand.SavePassword -> viewModelScope.launch {
                    when (val result = setPassword(command.current, command.new)) {
                        is DomainResult.Success -> dispatch(SettingsResult.PasswordSaved)
                        is DomainResult.Failure -> dispatch(SettingsResult.PasswordFailed(result.error))
                    }
                }

                SettingsCommand.Logout -> viewModelScope.launch {
                    logout()
                    dispatch(SettingsResult.LoggedOut)
                }

                SettingsCommand.DeleteAccount -> viewModelScope.launch {
                    when (val result = deleteAccount()) {
                        is DomainResult.Success -> dispatch(SettingsResult.Deleted)
                        is DomainResult.Failure -> dispatch(SettingsResult.DeleteFailed(result.error))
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
