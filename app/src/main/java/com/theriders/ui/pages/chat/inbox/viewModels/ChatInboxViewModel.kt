package com.theriders.ui.pages.chat.inbox.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.chat.usecase.ObserveChatConnectionUseCase
import com.theriders.domain.chat.usecase.ObserveInboxUseCase
import com.theriders.domain.chat.usecase.RefreshInboxUseCase
import com.theriders.domain.chat.usecase.MarkNotificationPermissionAskedUseCase
import com.theriders.domain.chat.usecase.ShouldAskNotificationPermissionUseCase
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.usecase.session.ObserveSessionStateUseCase
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxAction
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxCommand
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxEffect
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxIntent
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxResult
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxState
import com.theriders.ui.pages.chat.inbox.reducer.ChatInboxReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface ChatInboxViewModel {
    val uiState: StateFlow<ChatInboxState>
    val effects: Flow<ChatInboxEffect>
    fun handleIntent(intent: ChatInboxIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: ChatInboxReducer,
        private val observeInbox: ObserveInboxUseCase,
        private val refreshInbox: RefreshInboxUseCase,
        private val observeConnection: ObserveChatConnectionUseCase,
        private val observeSessionState: ObserveSessionStateUseCase,
        private val shouldAskNotificationPermission: ShouldAskNotificationPermissionUseCase,
        private val markNotificationPermissionAsked: MarkNotificationPermissionAskedUseCase,
    ) : ViewModel(), ChatInboxViewModel {

        private val state = MutableStateFlow(ChatInboxState())
        override val uiState: StateFlow<ChatInboxState> = state.asStateFlow()

        private val effectChannel = Channel<ChatInboxEffect>(Channel.BUFFERED)
        override val effects: Flow<ChatInboxEffect> = effectChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                observeSessionState().map { it !is SessionState.LoggedIn }.distinctUntilChanged()
                    .collect { dispatch(ChatInboxResult.SessionChanged(it)) }
            }
            viewModelScope.launch {
                observeInbox().collect {
                    dispatch(
                        ChatInboxResult.ConversationsChanged(
                            it
                        )
                    )
                }
            }
            viewModelScope.launch {
                observeConnection().collect {
                    dispatch(
                        ChatInboxResult.ConnectionChanged(
                            it
                        )
                    )
                }
            }
            viewModelScope.launch {
                dispatch(ChatInboxResult.NotificationPromptLoaded(shouldAskNotificationPermission()))
            }
            dispatch(ChatInboxIntent.Opened)
        }

        override fun handleIntent(intent: ChatInboxIntent) = dispatch(intent)

        private fun dispatch(action: ChatInboxAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: ChatInboxCommand) {
            when (command) {
                ChatInboxCommand.Refresh -> viewModelScope.launch {
                    val error = (refreshInbox() as? DomainResult.Failure)?.error
                    dispatch(ChatInboxResult.Refreshed(error))
                }

                ChatInboxCommand.MarkNotificationPromptShown -> viewModelScope.launch { markNotificationPermissionAsked() }
            }
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }
    }
}
