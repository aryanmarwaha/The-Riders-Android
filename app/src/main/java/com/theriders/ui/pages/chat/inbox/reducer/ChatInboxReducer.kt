package com.theriders.ui.pages.chat.inbox.reducer

import com.theriders.domain.model.common.RemoteError
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxAction
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxCommand
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxEffect
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxIntent
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxResult
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxState
import javax.inject.Inject

private typealias InboxReduction = Reduction<ChatInboxState, ChatInboxCommand, ChatInboxEffect>

class ChatInboxReducer @Inject constructor() :
    Reducer<ChatInboxState, ChatInboxAction, ChatInboxCommand, ChatInboxEffect> {

    override fun reduce(state: ChatInboxState, action: ChatInboxAction): InboxReduction =
        when (action) {
            ChatInboxIntent.Opened, ChatInboxIntent.Refresh ->
                if (state.isGuest || state.isRefreshing) InboxReduction(state)
                else InboxReduction(
                    state.copy(isRefreshing = true),
                    commands = listOf(ChatInboxCommand.Refresh)
                )

            is ChatInboxIntent.QueryChanged -> InboxReduction(state.copy(query = action.query))

            is ChatInboxIntent.ConversationClicked ->
                InboxReduction(
                    state,
                    effects = listOf(ChatInboxEffect.OpenConversation(action.conversationId))
                )

            ChatInboxIntent.LoginClicked -> InboxReduction(
                state,
                effects = listOf(ChatInboxEffect.OpenLogin)
            )

            is ChatInboxResult.ConversationsChanged ->
                InboxReduction(state.copy(conversations = action.conversations, hasLoaded = true))

            is ChatInboxResult.ConnectionChanged -> InboxReduction(state.copy(connection = action.connection))

            is ChatInboxResult.SessionChanged -> {
                val next = state.copy(isGuest = action.isGuest, sessionKnown = true)
                if (!action.isGuest && (state.isGuest || !state.sessionKnown)) reduce(
                    next,
                    ChatInboxIntent.Refresh
                )
                else InboxReduction(next)
            }

            ChatInboxIntent.NotificationPromptShown ->
                if (!state.notificationPromptPending) InboxReduction(state)
                else InboxReduction(
                    state.copy(notificationPromptPending = false),
                    commands = listOf(ChatInboxCommand.MarkNotificationPromptShown),
                )

            is ChatInboxResult.NotificationPromptLoaded ->
                InboxReduction(state.copy(notificationPromptPending = action.pending))

            is ChatInboxResult.Refreshed -> InboxReduction(
                state.copy(isRefreshing = false),
                // Offline is already shown by the connection pill; only surface other failures.
                effects = listOfNotNull(action.error?.takeIf { it != RemoteError.Network }
                    ?.let(ChatInboxEffect::ShowError)),
            )
        }
}
