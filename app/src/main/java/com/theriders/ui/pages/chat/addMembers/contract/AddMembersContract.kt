package com.theriders.ui.pages.chat.addMembers.contract

import com.theriders.domain.chat.model.ChatCandidate
import com.theriders.domain.chat.usecase.SearchRidersUseCase
import com.theriders.domain.model.common.RemoteError

/**
 * @param results null until a search with enough characters has answered.
 * @param selected picked riders in pick order.
 * @param memberIds current members (hidden from search results).
 */
data class AddMembersState(
    val conversationId: String = "",
    val chatTitle: String = "",
    val query: String = "",
    val suggestions: List<ChatCandidate> = emptyList(),
    val suggestionsLoaded: Boolean = false,
    val results: List<ChatCandidate>? = null,
    val isSearching: Boolean = false,
    val selected: List<ChatCandidate> = emptyList(),
    val memberIds: Set<String> = emptySet(),
    val isAdding: Boolean = false,
) {
    val isSearchMode: Boolean get() = query.trim().length >= SearchRidersUseCase.MIN_QUERY

    val visible: List<ChatCandidate>
        get() = (if (isSearchMode) results.orEmpty() else suggestions).filter { it.userId !in memberIds }

    fun isSelected(userId: String) = selected.any { it.userId == userId }
}

sealed interface AddMembersAction

sealed interface AddMembersIntent : AddMembersAction {
    data class Opened(val conversationId: String) : AddMembersIntent
    data object CloseClicked : AddMembersIntent
    data class QueryChanged(val query: String) : AddMembersIntent
    data class Toggled(val candidate: ChatCandidate) : AddMembersIntent
    data object AddClicked : AddMembersIntent
}

sealed interface AddMembersResult : AddMembersAction {
    data class ChatLoaded(val title: String, val memberIds: Set<String>) : AddMembersResult
    data class SuggestionsLoaded(val suggestions: List<ChatCandidate>) : AddMembersResult
    data class SearchDone(
        val query: String,
        val results: List<ChatCandidate>?,
        val error: RemoteError?
    ) : AddMembersResult

    data class Added(val count: Int?, val error: RemoteError?) : AddMembersResult
}

sealed interface AddMembersCommand {
    data class LoadSuggestions(val conversationId: String) : AddMembersCommand
    data class Search(val query: String) : AddMembersCommand
    data object CancelSearch : AddMembersCommand
    data class Add(val conversationId: String, val userIds: List<String>) : AddMembersCommand
}

sealed interface AddMembersEffect {
    data object Close : AddMembersEffect
    data class Done(val count: Int) : AddMembersEffect
    data class ShowError(val error: RemoteError) : AddMembersEffect
}
