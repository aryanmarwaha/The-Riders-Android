package com.theriders.ui.pages.chat.addMembers.reducer

import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersAction
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersCommand
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersEffect
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersIntent
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersResult
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersState
import javax.inject.Inject

private typealias AddReduction = Reduction<AddMembersState, AddMembersCommand, AddMembersEffect>

class AddMembersReducer @Inject constructor() :
    Reducer<AddMembersState, AddMembersAction, AddMembersCommand, AddMembersEffect> {

    override fun reduce(state: AddMembersState, action: AddMembersAction): AddReduction =
        when (action) {
            is AddMembersIntent.Opened -> AddReduction(
                state.copy(conversationId = action.conversationId),
                commands = listOf(AddMembersCommand.LoadSuggestions(action.conversationId)),
            )

            AddMembersIntent.CloseClicked -> AddReduction(
                state,
                effects = listOf(AddMembersEffect.Close)
            )

            is AddMembersIntent.QueryChanged -> {
                val next = state.copy(query = action.query)
                if (next.isSearchMode) AddReduction(
                    next.copy(isSearching = true),
                    commands = listOf(AddMembersCommand.Search(action.query.trim()))
                )
                else AddReduction(
                    next.copy(results = null, isSearching = false),
                    commands = listOf(AddMembersCommand.CancelSearch)
                )
            }

            is AddMembersIntent.Toggled -> AddReduction(
                state.copy(
                    selected = if (state.isSelected(action.candidate.userId)) state.selected.filter { it.userId != action.candidate.userId }
                    else state.selected + action.candidate,
                )
            )

            AddMembersIntent.AddClicked ->
                if (state.selected.isEmpty() || state.isAdding) AddReduction(state)
                else AddReduction(
                    state.copy(isAdding = true),
                    commands = listOf(
                        AddMembersCommand.Add(
                            state.conversationId,
                            state.selected.map { it.userId })
                    ),
                )

            is AddMembersResult.ChatLoaded -> AddReduction(
                state.copy(
                    chatTitle = action.title,
                    memberIds = action.memberIds
                )
            )

            is AddMembersResult.SuggestionsLoaded -> AddReduction(
                state.copy(
                    suggestions = action.suggestions,
                    suggestionsLoaded = true
                )
            )

            // Ignore answers for a query the user has already changed.
            is AddMembersResult.SearchDone -> if (action.query != state.query.trim()) AddReduction(
                state
            ) else AddReduction(
                state.copy(results = action.results ?: state.results, isSearching = false),
                effects = listOfNotNull(action.error?.let(AddMembersEffect::ShowError)),
            )

            is AddMembersResult.Added -> if (action.error != null) {
                AddReduction(
                    state.copy(isAdding = false),
                    effects = listOf(AddMembersEffect.ShowError(action.error))
                )
            } else {
                AddReduction(
                    state.copy(isAdding = false, selected = emptyList()),
                    effects = listOf(AddMembersEffect.Done(action.count ?: 0))
                )
            }
        }
}
