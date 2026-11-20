package com.theriders.data.persistance.chatDataBase.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.theriders.data.persistance.chatDataBase.entity.ChatConversationEntity
import com.theriders.data.persistance.chatDataBase.entity.ChatMemberEntity
import com.theriders.data.persistance.chatDataBase.entity.ChatMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ChatDao {

    // ---------------------------------------------------------------- conversations

    @Query("SELECT * FROM chat_conversations ORDER BY last_activity_at DESC")
    abstract fun observeConversations(): Flow<List<ChatConversationEntity>>

    @Query("SELECT * FROM chat_conversations WHERE id = :id")
    abstract fun observeConversation(id: String): Flow<ChatConversationEntity?>

    @Query("SELECT * FROM chat_conversations WHERE id = :id")
    abstract suspend fun conversation(id: String): ChatConversationEntity?

    @Query("SELECT COALESCE(SUM(unread_count), 0) FROM chat_conversations WHERE status = 'ACTIVE'")
    abstract fun observeUnreadTotal(): Flow<Int>

    @Upsert
    abstract suspend fun upsertConversations(conversations: List<ChatConversationEntity>)

    @Query("DELETE FROM chat_conversations WHERE id NOT IN (:keep)")
    abstract suspend fun deleteConversationsExcept(keep: List<String>)

    @Query("UPDATE chat_conversations SET messages_in_sync = 0")
    abstract suspend fun markAllOutOfSync()

    @Query("UPDATE chat_conversations SET messages_in_sync = :inSync WHERE id = :id")
    abstract suspend fun setInSync(id: String, inSync: Boolean)

    @Query("UPDATE chat_conversations SET reached_start = :reached WHERE id = :id")
    abstract suspend fun setReachedStart(id: String, reached: Boolean)

    @Query("UPDATE chat_conversations SET muted_until = :mutedUntil WHERE id = :id")
    abstract suspend fun setMutedUntil(id: String, mutedUntil: Long?)

    @Query("UPDATE chat_conversations SET unread_count = 0 WHERE id = :id")
    abstract suspend fun clearUnread(id: String)

    @Transaction
    open suspend fun deleteConversation(id: String) {
        deleteMessagesOf(id)
        deleteMembersOf(id)
        deleteConversationRow(id)
    }

    @Query("DELETE FROM chat_conversations WHERE id = :id")
    abstract suspend fun deleteConversationRow(id: String)

    // ---------------------------------------------------------------- messages

    /** The newest [limit] messages, oldest first. */
    @Query(
        """
        SELECT * FROM (
            SELECT * FROM chat_messages WHERE conversation_id = :conversationId
            ORDER BY created_at DESC, id DESC LIMIT :limit
        ) ORDER BY created_at ASC, id ASC
        """
    )
    abstract fun observeMessages(conversationId: String, limit: Int): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE id = :id")
    abstract suspend fun message(id: String): ChatMessageEntity?

    @Query("SELECT * FROM chat_messages WHERE client_message_id = :clientMessageId")
    abstract suspend fun messageByClientId(clientMessageId: String): ChatMessageEntity?

    /** Newest message that came from the server. */
    @Query("SELECT id FROM chat_messages WHERE conversation_id = :conversationId AND id NOT LIKE 'local:%' ORDER BY id DESC LIMIT 1")
    abstract suspend fun newestServerId(conversationId: String): String?

    @Query("SELECT id FROM chat_messages WHERE conversation_id = :conversationId AND id NOT LIKE 'local:%' ORDER BY id ASC LIMIT 1")
    abstract suspend fun oldestServerId(conversationId: String): String?

    /** Newest message of the chat, local ones included (inbox preview of an unsent message). */
    @Query("SELECT * FROM chat_messages WHERE conversation_id = :conversationId ORDER BY created_at DESC, id DESC LIMIT 1")
    abstract suspend fun newestMessage(conversationId: String): ChatMessageEntity?

    /** Messages not yet on the server (inbox previews of unsent messages). */
    @Query("SELECT * FROM chat_messages WHERE status != 'SENT'")
    abstract fun observeUnsent(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE status = 'SENDING'")
    abstract suspend fun sendingMessages(): List<ChatMessageEntity>

    @Upsert
    abstract suspend fun upsertMessages(messages: List<ChatMessageEntity>)

    @Query("UPDATE chat_messages SET status = :status WHERE client_message_id = :clientMessageId")
    abstract suspend fun setStatus(clientMessageId: String, status: String)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    abstract suspend fun deleteMessage(id: String)

    @Query("DELETE FROM chat_messages WHERE conversation_id = :conversationId AND id NOT LIKE 'local:%'")
    abstract suspend fun deleteServerMessagesOf(conversationId: String)

    @Query("DELETE FROM chat_messages WHERE conversation_id = :conversationId")
    abstract suspend fun deleteMessagesOf(conversationId: String)

    /** Replaces the local row of a sent message with the server row. */
    @Transaction
    open suspend fun replaceLocal(serverRow: ChatMessageEntity) {
        serverRow.clientMessageId?.let { clientId ->
            messageByClientId(clientId)?.takeIf { it.id != serverRow.id }
                ?.let { deleteMessage(it.id) }
        }
        upsertMessages(listOf(serverRow))
    }

    // ---------------------------------------------------------------- members

    @Query(
        """
        SELECT * FROM chat_members WHERE conversation_id = :conversationId
        ORDER BY CASE role WHEN 'OWNER' THEN 0 WHEN 'ADMIN' THEN 1 ELSE 2 END, display_name COLLATE NOCASE
        """
    )
    abstract fun observeMembers(conversationId: String): Flow<List<ChatMemberEntity>>

    @Query("SELECT display_name FROM chat_members WHERE conversation_id = :conversationId AND user_id = :userId")
    abstract suspend fun memberName(conversationId: String, userId: String): String?

    @Upsert
    abstract suspend fun upsertMembers(members: List<ChatMemberEntity>)

    @Query("DELETE FROM chat_members WHERE conversation_id = :conversationId AND user_id IN (:userIds)")
    abstract suspend fun deleteMembers(conversationId: String, userIds: List<String>)

    @Query("DELETE FROM chat_members WHERE conversation_id = :conversationId")
    abstract suspend fun deleteMembersOf(conversationId: String)

    @Query("UPDATE chat_members SET last_read_message_id = :messageId WHERE conversation_id = :conversationId AND user_id = :userId")
    abstract suspend fun setMemberRead(conversationId: String, userId: String, messageId: String)

    @Transaction
    open suspend fun replaceMembers(conversationId: String, members: List<ChatMemberEntity>) {
        deleteMembersOf(conversationId)
        upsertMembers(members)
    }

    // ---------------------------------------------------------------- all

    @Query("DELETE FROM chat_conversations")
    abstract suspend fun deleteAllConversations()

    @Query("DELETE FROM chat_messages")
    abstract suspend fun deleteAllMessages()

    @Query("DELETE FROM chat_members")
    abstract suspend fun deleteAllMembers()

    @Transaction
    open suspend fun clearAll() {
        deleteAllMessages()
        deleteAllMembers()
        deleteAllConversations()
    }
}
