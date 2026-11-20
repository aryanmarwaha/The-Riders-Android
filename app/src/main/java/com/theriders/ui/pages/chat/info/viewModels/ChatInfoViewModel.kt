package com.theriders.ui.pages.chat.info.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.theriders.domain.chat.model.ChatEdit
import com.theriders.domain.chat.usecase.ArchiveChatUseCase
import com.theriders.domain.chat.usecase.SetChatMutedUseCase
import com.theriders.domain.chat.usecase.GetChatRidesUseCase
import com.theriders.domain.chat.usecase.LeaveChatUseCase
import com.theriders.domain.chat.usecase.ManageMemberUseCase
import com.theriders.domain.chat.usecase.ObserveChatMembersUseCase
import com.theriders.domain.chat.usecase.ObserveConversationUseCase
import com.theriders.domain.chat.usecase.RefreshChatMembersUseCase
import com.theriders.domain.chat.usecase.SyncConversationUseCase
import com.theriders.domain.chat.usecase.UpdateChatUseCase
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.usecase.session.ObserveSessionStateUseCase
import com.theriders.graph.Routes
import com.theriders.ui.pages.chat.info.contract.ChatInfoAction
import com.theriders.ui.pages.chat.info.contract.ChatInfoCommand
import com.theriders.ui.pages.chat.info.contract.ChatInfoEffect
import com.theriders.ui.pages.chat.info.contract.ChatInfoIntent
import com.theriders.ui.pages.chat.info.contract.ChatInfoResult
import com.theriders.ui.pages.chat.info.contract.ChatInfoState
import com.theriders.ui.pages.chat.info.reducer.ChatInfoReducer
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

interface ChatInfoViewModel {
    val uiState: StateFlow<ChatInfoState>
    val effects: Flow<ChatInfoEffect>
    fun handleIntent(intent: ChatInfoIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: ChatInfoReducer,
        savedStateHandle: SavedStateHandle,
        private val observeConversation: ObserveConversationUseCase,
        private val observeMembers: ObserveChatMembersUseCase,
        private val refreshMembers: RefreshChatMembersUseCase,
        private val syncConversation: SyncConversationUseCase,
        private val getChatRides: GetChatRidesUseCase,
        private val updateChat: UpdateChatUseCase,
        private val manageMember: ManageMemberUseCase,
        private val leaveChat: LeaveChatUseCase,
        private val archiveChat: ArchiveChatUseCase,
        private val setChatMuted: SetChatMutedUseCase,
        private val observeSessionState: ObserveSessionStateUseCase,
    ) : ViewModel(), ChatInfoViewModel {

        private val state = MutableStateFlow(ChatInfoState())
        override val uiState: StateFlow<ChatInfoState> = state.asStateFlow()

        private val effectChannel = Channel<ChatInfoEffect>(Channel.BUFFERED)
        override val effects: Flow<ChatInfoEffect> = effectChannel.receiveAsFlow()

        init {
            val conversationId = savedStateHandle.toRoute<Routes.ChatInfo>().conversationId
            viewModelScope.launch {
                observeConversation(conversationId).collect {
                    dispatch(
                        ChatInfoResult.ConversationChanged(it)
                    )
                }
            }
            viewModelScope.launch {
                observeMembers(conversationId).collect {
                    dispatch(
                        ChatInfoResult.MembersChanged(
                            it
                        )
                    )
                }
            }
            viewModelScope.launch {
                observeSessionState().map { (it as? SessionState.LoggedIn)?.session?.userId }
                    .distinctUntilChanged()
                    .collect { dispatch(ChatInfoResult.ViewerChanged(it)) }
            }
            dispatch(ChatInfoIntent.Opened(conversationId))
        }

        override fun handleIntent(intent: ChatInfoIntent) = dispatch(intent)

        private fun dispatch(action: ChatInfoAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: ChatInfoCommand) {
            when (command) {
                is ChatInfoCommand.Refresh -> {
                    viewModelScope.launch { refreshMembers(command.conversationId) }
                    viewModelScope.launch { syncConversation(command.conversationId) }
                    viewModelScope.launch {
                        (getChatRides(command.conversationId) as? DomainResult.Success)?.let {
                            dispatch(
                                ChatInfoResult.RidesLoaded(it.data)
                            )
                        }
                    }
                }

                is ChatInfoCommand.Save -> viewModelScope.launch {
                    val conversation = state.value.conversation
                    val edit = command.edit
                    val result = updateChat(
                        command.conversationId,
                        ChatEdit(
                            title = edit.title.takeIf { it.trim() != conversation?.title },
                            description = edit.description.takeIf { it.trim() != conversation?.description.orEmpty() },
                            newPictureUri = edit.pictureUri,
                            removePicture = edit.removePicture,
                        ),
                    )
                    val error = when (result) {
                        null -> RemoteError.Unknown("VALIDATION_FAILED", null)
                        is DomainResult.Failure -> result.error
                        is DomainResult.Success -> null
                    }
                    dispatch(ChatInfoResult.EditSaved(error))
                }

                is ChatInfoCommand.ManageMember -> viewModelScope.launch {
                    val result =
                        manageMember(command.conversationId, command.userId, command.action)
                    dispatch(ChatInfoResult.MemberActionDone((result as? DomainResult.Failure)?.error))
                }

                is ChatInfoCommand.SetMuted -> viewModelScope.launch {
                    dispatch(
                        ChatInfoResult.MuteDone(
                            (setChatMuted(
                                command.conversationId,
                                command.muted
                            ) as? DomainResult.Failure)?.error
                        )
                    )
                }

                is ChatInfoCommand.Leave -> viewModelScope.launch {
                    dispatch(
                        ChatInfoResult.LeftOrArchived(
                            left = true,
                            error = (leaveChat(command.conversationId) as? DomainResult.Failure)?.error
                        )
                    )
                }

                is ChatInfoCommand.Archive -> viewModelScope.launch {
                    dispatch(
                        ChatInfoResult.LeftOrArchived(
                            left = false,
                            error = (archiveChat(command.conversationId) as? DomainResult.Failure)?.error
                        )
                    )
                }
            }
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }
    }
}
