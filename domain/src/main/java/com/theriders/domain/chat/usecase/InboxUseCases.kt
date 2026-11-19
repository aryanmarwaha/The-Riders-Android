package com.theriders.domain.chat.usecase

import com.theriders.domain.chat.model.ConnectionState
import com.theriders.domain.chat.model.Conversation
import com.theriders.domain.chat.repository.ChatRealtime
import com.theriders.domain.chat.repository.ChatRepository
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** Cached chats, most recent activity first. Archived chats stay listed (read-only). */
class ObserveInboxUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    operator fun invoke(): Flow<List<Conversation>> = chats.observeInbox()
}

class RefreshInboxUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(): RemoteOutcome<Unit> = chats.refreshInbox()
}

class ObserveChatConnectionUseCase @Inject constructor(
    private val realtime: ChatRealtime,
) {
    operator fun invoke(): StateFlow<ConnectionState> = realtime.connection
}

/** Total unread across chats, for the Chats tab badge. */
class ObserveUnreadChatsUseCase @Inject constructor(
    private val realtime: ChatRealtime,
) {
    operator fun invoke(): Flow<Int> = realtime.observeUnreadTotal()
}

/** Local search over cached chats: title words or the last message text, case-insensitive. */
class FilterInboxUseCase @Inject constructor() {
    operator fun invoke(conversations: List<Conversation>, query: String): List<Conversation> {
        val needle = query.trim()
        if (needle.isEmpty()) return conversations
        return conversations.filter { it.title.contains(needle, ignoreCase = true) }
    }
}
