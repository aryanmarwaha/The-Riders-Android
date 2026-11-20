package com.theriders.ui.pages.chat.inbox.contract

import com.theriders.domain.chat.model.ConnectionState
import com.theriders.domain.chat.model.Conversation
import com.theriders.domain.model.common.RemoteError

/**
 * Chats tab. [conversations] come from the cache, so they show instantly and offline.
 *
 * @param hasLoaded the cache has been read at least once (avoids flashing the empty state).
 */
data class ChatInboxState(
    val conversations: List<Conversation> = emptyList(),
    val hasLoaded: Boolean = false,
    val query: String = "",
    val connection: ConnectionState = ConnectionState.OFFLINE,
    /** True until the session is known, and for guests: nothing is fetched. */
    val isGuest: Boolean = true,
    val sessionKnown: Boolean = false,
    val isRefreshing: Boolean = false,
    /** The notification permission was never asked for on this phone (stored, so it is asked only once). */
    val notificationPromptPending: Boolean = false,
) {
    val visible: List<Conversation>
        get() = query.trim().let { q ->
            if (q.isEmpty()) conversations else conversations.filter {
                it.title.contains(
                    q,
                    ignoreCase = true
                )
            }
        }
}

sealed interface ChatInboxAction

sealed interface ChatInboxIntent : ChatInboxAction {
    data object Opened : ChatInboxIntent
    data object Refresh : ChatInboxIntent
    data class QueryChanged(val query: String) : ChatInboxIntent
    data class ConversationClicked(val conversationId: String) : ChatInboxIntent
    data object LoginClicked : ChatInboxIntent

    /** The host is showing the system permission prompt now: remember it. */
    data object NotificationPromptShown : ChatInboxIntent
}

sealed interface ChatInboxResult : ChatInboxAction {
    data class ConversationsChanged(val conversations: List<Conversation>) : ChatInboxResult
    data class ConnectionChanged(val connection: ConnectionState) : ChatInboxResult
    data class SessionChanged(val isGuest: Boolean) : ChatInboxResult
    data class Refreshed(val error: RemoteError?) : ChatInboxResult
    data class NotificationPromptLoaded(val pending: Boolean) : ChatInboxResult
}

sealed interface ChatInboxCommand {
    data object Refresh : ChatInboxCommand
    data object MarkNotificationPromptShown : ChatInboxCommand
}

sealed interface ChatInboxEffect {
    data class OpenConversation(val conversationId: String) : ChatInboxEffect
    data object OpenLogin : ChatInboxEffect
    data class ShowError(val error: RemoteError) : ChatInboxEffect
}
