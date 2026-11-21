package com.theriders.ui.pages.chat.inbox.contract

import com.theriders.domain.chat.model.ConnectionState
import com.theriders.domain.chat.model.Conversation
import com.theriders.domain.chat.model.ConversationType
import com.theriders.domain.model.common.RemoteError

/**
 * Chats tab. [conversations] come from the cache, so they show instantly and offline.
 *
 * @param hasLoaded the cache has been read at least once (avoids flashing the empty state).
 * @param filter the selected chip; filtering is local, on top of the cache.
 * @param stickyUnreadIds chats that were unread when [InboxFilter.UNREAD] was picked: they stay listed after being
 * read, so rows don't vanish under the thumb, until another chip is picked.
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
    val filter: InboxFilter = InboxFilter.ALL,
    val stickyUnreadIds: Set<String> = emptySet(),
) {
    /** Number of (not ended) chats with unread messages: the Unread chip's count. */
    val unreadChats: Int
        get() = conversations.count { !it.isArchived && it.unreadCount > 0 }

    /** The "Ended rides" chip only exists when there is something under it. */
    val hasEnded: Boolean
        get() = conversations.any { it.isArchived }

    /** The chats under [filter] (no search applied). */
    val filtered: List<Conversation>
        get() = conversations.filter { matches(it, filter, stickyUnreadIds) }

    val visible: List<Conversation>
        get() = query.trim().let { q ->
            if (q.isEmpty()) filtered else filtered.filter {
                it.title.contains(
                    q,
                    ignoreCase = true
                )
            }
        }

    companion object {
        fun matches(
            conversation: Conversation,
            filter: InboxFilter,
            sticky: Set<String> = emptySet()
        ): Boolean =
            when (filter) {
                InboxFilter.ALL -> !conversation.isArchived
                InboxFilter.UNREAD -> !conversation.isArchived &&
                        (conversation.unreadCount > 0 || conversation.id in sticky)

                InboxFilter.CREWS -> !conversation.isArchived && conversation.type == ConversationType.GROUP
                InboxFilter.DIRECT -> !conversation.isArchived && conversation.type == ConversationType.DIRECT
                InboxFilter.ENDED -> conversation.isArchived
            }
    }
}

/** Inbox chips, in display order. ENDED holds chats of rides that ended (archived). */
enum class InboxFilter { ALL, UNREAD, CREWS, DIRECT, ENDED }

sealed interface ChatInboxAction

sealed interface ChatInboxIntent : ChatInboxAction {
    data object Opened : ChatInboxIntent
    data object Refresh : ChatInboxIntent
    data class QueryChanged(val query: String) : ChatInboxIntent
    data class FilterSelected(val filter: InboxFilter) : ChatInboxIntent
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
