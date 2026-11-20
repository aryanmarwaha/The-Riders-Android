package com.theriders.data.persistance.chatDataBase.dao

import com.theriders.data.mapper.chat.ChatMapper
import com.theriders.data.mapper.chat.ChatTypes
import com.theriders.data.persistance.chatDataBase.entity.ChatConversationEntity
import com.theriders.data.persistance.chatDataBase.entity.ChatMessageEntity
import com.theriders.data.remote.chat.ChatConversationDto
import com.theriders.data.remote.chat.ChatMemberDto
import com.theriders.data.remote.chat.ChatMessageDto
import com.theriders.data.remote.chat.ConversationChangeDto
import com.theriders.data.repository.user.UserSessionRepositoryImpl
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The only writer of the chat cache. REST results, realtime events and the outbox all go through here, so the
 * rules (local → server row replacement, gap-free history, unread counts) live in one place.
 */
@Singleton
class ChatDaoWrapper @Inject constructor(
    val dao: ChatDao,
    private val json: Json,
    private val session: UserSessionRepositoryImpl,
) {
    internal val mapper = ChatMapper(json)

    suspend fun myUserId(): String? = session.currentSession()?.userId

    // ---------------------------------------------------------------- conversations

    /** Inbox page. With [replaceAll] (first page, nothing more), chats the viewer left are dropped. */
    suspend fun saveConversations(dtos: List<ChatConversationDto>, replaceAll: Boolean) {
        val rows = dtos.map { mapper.conversation(it, dao.conversation(it.id)) }
        dao.upsertConversations(rows)
        if (replaceAll) dao.deleteConversationsExcept(dtos.map { it.id })
    }

    suspend fun saveConversation(dto: ChatConversationDto) =
        saveConversations(listOf(dto), replaceAll = false)

    suspend fun applyConversationChange(dto: ConversationChangeDto) {
        val existing =
            dao.conversation(dto.id) ?: return // not cached yet: the next inbox refresh brings it
        dao.upsertConversations(listOf(mapper.conversationChange(dto, existing)))
    }

    suspend fun removeConversation(conversationId: String) = dao.deleteConversation(conversationId)

    // ---------------------------------------------------------------- messages

    /**
     * A message from the server (send response, realtime event, page). Replaces the local row with the same
     * clientMessageId and moves the chat's preview forward.
     *
     * @param live from a realtime event: only stored in the thread history when that history is gap-free.
     * @param countUnread a new message from someone else bumps the unread count.
     */
    suspend fun applyServerMessage(
        dto: ChatMessageDto,
        live: Boolean,
        countUnread: Boolean = false
    ) {
        val row = mapper.message(dto)
        val conversation = dao.conversation(dto.conversationId)
        val hasLocal = row.clientMessageId?.let { dao.messageByClientId(it) } != null
        val existing = dao.message(row.id)
        if (!live || hasLocal || existing != null || conversation?.messagesInSync == true) {
            dao.replaceLocal(row)
        }
        if (conversation == null) return
        val isNewer =
            conversation.lastActivityAt <= row.createdAt || conversation.lastMessageJson == null
        val lastIsThis = conversation.lastMessageJson?.contains("\"id\":\"${row.id}\"") == true
        if (isNewer || lastIsThis) {
            val me = myUserId()
            val bump =
                countUnread && existing == null && !hasLocal && row.senderId != me && row.type != ChatTypes.SYSTEM
            dao.upsertConversations(
                listOf(
                    conversation.copy(
                        lastMessageJson = json.encodeToString(ChatMessageDto.serializer(), dto),
                        lastActivityAt = maxOf(conversation.lastActivityAt, row.createdAt),
                        unreadCount = conversation.unreadCount + if (bump) 1 else 0,
                    )
                )
            )
        }
    }

    /** A page from `GET …/messages` (always contiguous with what was asked for). */
    suspend fun saveMessagePage(dtos: List<ChatMessageDto>) {
        if (dtos.isEmpty()) return
        dtos.forEach { dao.replaceLocal(mapper.message(it)) }
    }

    suspend fun insertLocal(row: ChatMessageEntity) = dao.upsertMessages(listOf(row))

    // ---------------------------------------------------------------- members

    suspend fun saveMembers(
        conversationId: String,
        dtos: List<ChatMemberDto>,
        replaceAll: Boolean
    ) {
        val rows = dtos.map { mapper.member(conversationId, it) }
        if (replaceAll) dao.replaceMembers(conversationId, rows) else dao.upsertMembers(rows)
    }

    suspend fun removeMembers(conversationId: String, userIds: List<String>) {
        if (userIds.isNotEmpty()) dao.deleteMembers(conversationId, userIds)
    }

    suspend fun updateMemberCount(conversationId: String, count: Int) {
        val existing: ChatConversationEntity = dao.conversation(conversationId) ?: return
        if (existing.memberCount != count) dao.upsertConversations(listOf(existing.copy(memberCount = count)))
    }

    suspend fun setMyRole(conversationId: String, role: String) {
        val existing = dao.conversation(conversationId) ?: return
        if (existing.myRole != role) dao.upsertConversations(listOf(existing.copy(myRole = role)))
    }

    suspend fun clearAll() = dao.clearAll()
}
