package com.theriders.ui.pages.chat.addMembers.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.theriders.domain.chat.usecase.AddChatMembersUseCase
import com.theriders.domain.chat.usecase.GetMemberSuggestionsUseCase
import com.theriders.domain.chat.usecase.ObserveChatMembersUseCase
import com.theriders.domain.chat.usecase.ObserveConversationUseCase
import com.theriders.domain.chat.usecase.SearchRidersUseCase
import com.theriders.domain.common.DomainResult
import com.theriders.graph.Routes
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersAction
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersCommand
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersEffect
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersIntent
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersResult
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersState
import com.theriders.ui.pages.chat.addMembers.reducer.AddMembersReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface AddMembersViewModel {
    val uiState: StateFlow<AddMembersState>
    val effects: Flow<AddMembersEffect>
    fun handleIntent(intent: AddMembersIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: AddMembersReducer,
        savedStateHandle: SavedStateHandle,
        private val observeConversation: ObserveConversationUseCase,
        private val observeMembers: ObserveChatMembersUseCase,
        private val getSuggestions: GetMemberSuggestionsUseCase,
        private val searchRiders: SearchRidersUseCase,
        private val addMembers: AddChatMembersUseCase,
    ) : ViewModel(), AddMembersViewModel {

        private val state = MutableStateFlow(AddMembersState())
        override val uiState: StateFlow<AddMembersState> = state.asStateFlow()

        private val effectChannel = Channel<AddMembersEffect>(Channel.BUFFERED)
        override val effects: Flow<AddMembersEffect> = effectChannel.receiveAsFlow()

        private var searchJob: Job? = null

        init {
            val conversationId = savedStateHandle.toRoute<Routes.ChatAddMembers>().conversationId
            viewModelScope.launch {
                combine(
                    observeConversation(conversationId),
                    observeMembers(conversationId)
                ) { conversation, members ->
                    AddMembersResult.ChatLoaded(
                        conversation?.title.orEmpty(),
                        members.map { it.userId }.toSet()
                    )
                }.collect(::dispatch)
            }
            dispatch(AddMembersIntent.Opened(conversationId))
        }

        override fun handleIntent(intent: AddMembersIntent) = dispatch(intent)

        private fun dispatch(action: AddMembersAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: AddMembersCommand) {
            when (command) {
                is AddMembersCommand.LoadSuggestions -> viewModelScope.launch {
                    val suggestions =
                        (getSuggestions(command.conversationId) as? DomainResult.Success)?.data.orEmpty()
                    dispatch(AddMembersResult.SuggestionsLoaded(suggestions))
                }

                is AddMembersCommand.Search -> {
                    searchJob?.cancel()
                    searchJob = viewModelScope.launch {
                        delay(SEARCH_DEBOUNCE_MS)
                        when (val result = searchRiders(command.query)) {
                            is DomainResult.Success -> dispatch(
                                AddMembersResult.SearchDone(
                                    command.query,
                                    result.data,
                                    null
                                )
                            )

                            is DomainResult.Failure -> dispatch(
                                AddMembersResult.SearchDone(
                                    command.query,
                                    null,
                                    result.error
                                )
                            )
                        }
                    }
                }

                AddMembersCommand.CancelSearch -> searchJob?.cancel()

                is AddMembersCommand.Add -> viewModelScope.launch {
                    when (val result = addMembers(command.conversationId, command.userIds)) {
                        is DomainResult.Success -> dispatch(
                            AddMembersResult.Added(
                                result.data,
                                null
                            )
                        )

                        is DomainResult.Failure -> dispatch(
                            AddMembersResult.Added(
                                null,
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

        private companion object {
            const val SEARCH_DEBOUNCE_MS = 300L
        }
    }
}
