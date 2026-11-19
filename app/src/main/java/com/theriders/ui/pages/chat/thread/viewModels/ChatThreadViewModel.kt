package com.theriders.ui.pages.chat.thread.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.theriders.domain.chat.usecase.DeleteMessageUseCase
import com.theriders.domain.chat.usecase.DiscardMessageUseCase
import com.theriders.domain.chat.usecase.DiscardPhotoUseCase
import com.theriders.domain.chat.usecase.EditMessageUseCase
import com.theriders.domain.chat.usecase.GetShareableRidesUseCase
import com.theriders.domain.chat.usecase.LoadOlderMessagesUseCase
import com.theriders.domain.chat.usecase.MarkChatReadUseCase
import com.theriders.domain.chat.usecase.ObserveChatConnectionUseCase
import com.theriders.domain.chat.usecase.ObserveChatMembersUseCase
import com.theriders.domain.chat.usecase.ObserveConversationUseCase
import com.theriders.domain.chat.usecase.ObserveMessagesUseCase
import com.theriders.domain.chat.usecase.ObserveTypingUseCase
import com.theriders.domain.chat.usecase.PreparePhotoUseCase
import com.theriders.domain.chat.usecase.RefreshChatMembersUseCase
import com.theriders.domain.chat.usecase.RetryMessageUseCase
import com.theriders.domain.chat.usecase.SendPhotosUseCase
import com.theriders.domain.chat.usecase.SendTextMessageUseCase
import com.theriders.domain.chat.usecase.SendTypingUseCase
import com.theriders.domain.chat.usecase.SetMessagePinnedUseCase
import com.theriders.domain.chat.usecase.SetOpenConversationUseCase
import com.theriders.domain.chat.usecase.ShareRideUseCase
import com.theriders.domain.chat.usecase.SyncConversationUseCase
import com.theriders.domain.common.DomainResult
import com.theriders.graph.Routes
import com.theriders.ui.pages.chat.thread.contract.ChatThreadAction
import com.theriders.ui.pages.chat.thread.contract.ChatThreadCommand
import com.theriders.ui.pages.chat.thread.contract.ChatThreadEffect
import com.theriders.ui.pages.chat.thread.contract.ChatThreadIntent
import com.theriders.ui.pages.chat.thread.contract.ChatThreadResult
import com.theriders.ui.pages.chat.thread.contract.ChatThreadState
import com.theriders.ui.pages.chat.thread.reducer.ChatThreadReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface ChatThreadViewModel {
    val uiState: StateFlow<ChatThreadState>
    val effects: Flow<ChatThreadEffect>
    fun handleIntent(intent: ChatThreadIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: ChatThreadReducer,
        savedStateHandle: SavedStateHandle,
        private val observeConversation: ObserveConversationUseCase,
        private val observeMessages: ObserveMessagesUseCase,
        private val observeMembers: ObserveChatMembersUseCase,
        private val refreshMembers: RefreshChatMembersUseCase,
        private val observeTyping: ObserveTypingUseCase,
        private val observeConnection: ObserveChatConnectionUseCase,
        private val syncConversation: SyncConversationUseCase,
        private val loadOlder: LoadOlderMessagesUseCase,
        private val sendText: SendTextMessageUseCase,
        private val editMessage: EditMessageUseCase,
        private val deleteMessage: DeleteMessageUseCase,
        private val setPinned: SetMessagePinnedUseCase,
        private val retryMessage: RetryMessageUseCase,
        private val discardMessage: DiscardMessageUseCase,
        private val markRead: MarkChatReadUseCase,
        private val sendTyping: SendTypingUseCase,
        private val preparePhoto: PreparePhotoUseCase,
        private val discardPhoto: DiscardPhotoUseCase,
        private val sendPhotos: SendPhotosUseCase,
        private val getShareableRides: GetShareableRidesUseCase,
        private val shareRide: ShareRideUseCase,
        private val setOpenConversation: SetOpenConversationUseCase,
    ) : ViewModel(), ChatThreadViewModel {

        private val state = MutableStateFlow(ChatThreadState())
        override val uiState: StateFlow<ChatThreadState> = state.asStateFlow()

        private val effectChannel = Channel<ChatThreadEffect>(Channel.BUFFERED)
        override val effects: Flow<ChatThreadEffect> = effectChannel.receiveAsFlow()

        private var messagesJob: Job? = null

        init {
            val conversationId = savedStateHandle.toRoute<Routes.ChatThread>().conversationId
            setOpenConversation(conversationId)
            viewModelScope.launch {
                observeConversation(conversationId).collect {
                    dispatch(
                        ChatThreadResult.ConversationChanged(
                            it
                        )
                    )
                }
            }
            viewModelScope.launch {
                observeMembers(conversationId).collect { dispatch(ChatThreadResult.MembersChanged(it)) }
            }
            viewModelScope.launch {
                observeTyping(conversationId).collect {
                    dispatch(
                        ChatThreadResult.TypingChanged(it)
                    )
                }
            }
            viewModelScope.launch {
                observeConnection().collect {
                    dispatch(
                        ChatThreadResult.ConnectionChanged(
                            it
                        )
                    )
                }
            }
            // Names and read markers for "Seen by"; failures are silent (the chat still works without them).
            viewModelScope.launch { refreshMembers(conversationId) }
            dispatch(ChatThreadIntent.Opened(conversationId))
        }

        override fun handleIntent(intent: ChatThreadIntent) = dispatch(intent)

        private fun dispatch(action: ChatThreadAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: ChatThreadCommand) {
            when (command) {
                is ChatThreadCommand.Observe -> {
                    messagesJob?.cancel()
                    messagesJob = viewModelScope.launch {
                        observeMessages(command.conversationId, command.windowSize)
                            .collect { dispatch(ChatThreadResult.MessagesChanged(it)) }
                    }
                }

                is ChatThreadCommand.Sync -> viewModelScope.launch {
                    dispatch(ChatThreadResult.Synced((syncConversation(command.conversationId) as? DomainResult.Failure)?.error))
                }

                is ChatThreadCommand.LoadOlder -> viewModelScope.launch {
                    when (val result = loadOlder(command.conversationId)) {
                        is DomainResult.Success -> dispatch(
                            ChatThreadResult.OlderLoaded(
                                result.data,
                                null
                            )
                        )

                        is DomainResult.Failure -> dispatch(
                            ChatThreadResult.OlderLoaded(
                                null,
                                result.error
                            )
                        )
                    }
                }

                is ChatThreadCommand.SendText -> viewModelScope.launch {
                    sendText(command.conversationId, command.text, command.replyToMessageId)
                }

                is ChatThreadCommand.Edit -> viewModelScope.launch {
                    (editMessage(
                        command.conversationId,
                        command.messageId,
                        command.text
                    ) as? DomainResult.Failure)
                        ?.let { dispatch(ChatThreadResult.ActionFailed(it.error)) }
                }

                is ChatThreadCommand.Delete -> viewModelScope.launch {
                    (deleteMessage(
                        command.conversationId,
                        command.messageId
                    ) as? DomainResult.Failure)
                        ?.let { dispatch(ChatThreadResult.ActionFailed(it.error)) }
                }

                is ChatThreadCommand.SetPinned -> viewModelScope.launch {
                    (setPinned(
                        command.conversationId,
                        command.messageId,
                        command.pinned
                    ) as? DomainResult.Failure)
                        ?.let { dispatch(ChatThreadResult.ActionFailed(it.error)) }
                }

                is ChatThreadCommand.Retry -> viewModelScope.launch { retryMessage(command.clientMessageId) }
                is ChatThreadCommand.Discard -> viewModelScope.launch { discardMessage(command.clientMessageId) }
                is ChatThreadCommand.MarkRead -> viewModelScope.launch {
                    markRead(
                        command.conversationId,
                        command.messageId
                    )
                }

                is ChatThreadCommand.SendTyping -> sendTyping(command.conversationId)

                is ChatThreadCommand.PreparePhotos -> command.uris.forEach { uri ->
                    viewModelScope.launch { dispatch(ChatThreadResult.PhotoPrepared(preparePhoto(uri))) }
                }

                is ChatThreadCommand.DiscardPhotos -> viewModelScope.launch {
                    command.photos.forEach {
                        discardPhoto(
                            it
                        )
                    }
                }

                is ChatThreadCommand.SendPhotos -> viewModelScope.launch {
                    sendPhotos(command.conversationId, command.photos, command.caption)
                }

                ChatThreadCommand.LoadShareableRides -> viewModelScope.launch {
                    when (val result = getShareableRides()) {
                        is DomainResult.Success -> dispatch(
                            ChatThreadResult.RidesLoaded(
                                result.data,
                                null
                            )
                        )

                        is DomainResult.Failure -> dispatch(
                            ChatThreadResult.RidesLoaded(
                                null,
                                result.error
                            )
                        )
                    }
                }

                is ChatThreadCommand.ShareRide -> viewModelScope.launch {
                    shareRide(command.conversationId, command.rideId, null)
                }
            }
        }

        override fun onCleared() {
            setOpenConversation.close(state.value.conversationId)
            // Photos picked but never sent (viewModelScope is already cancelled here).
            val unsent = state.value.attach.photos
            if (unsent.isNotEmpty()) {
                CoroutineScope(Dispatchers.IO).launch { unsent.forEach { discardPhoto(it) } }
            }
            effectChannel.close()
            super.onCleared()
        }
    }
}
