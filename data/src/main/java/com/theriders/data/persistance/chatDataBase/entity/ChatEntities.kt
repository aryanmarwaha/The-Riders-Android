package com.theriders.data.persistance.chatDataBase.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A cached chat. [lastMessageJson] holds the server's last message (a [com.theriders.data.remote.chat.ChatMessageDto])
 * separately from `chat_messages`, so the inbox preview never punches a gap into a thread's cached history.
 *
 * @param messagesInSync the cached messages run without gaps up to "now" — live events may then be appended
 *   directly. Cleared whenever the socket drops; set again after a full `after=` sync.
 * @param reachedStart the oldest message of the chat is cached (no more `before=` pages).
 */
@Entity(tableName = "chat_conversations")
data class ChatConversationEntity(
    @PrimaryKey val id: String,
    val type: String,
    val title: String,
    val description: String?,
    @ColumnInfo(name = "picture_url") val pictureUrl: String?,
    val status: String,
    @ColumnInfo(name = "member_count") val memberCount: Int,
    @ColumnInfo(name = "my_role") val myRole: String?,
    @ColumnInfo(name = "unread_count") val unreadCount: Int,
    /** Comma-separated ids. */
    @ColumnInfo(name = "pinned_ids") val pinnedIds: String,
    @ColumnInfo(name = "last_message_json") val lastMessageJson: String?,
    @ColumnInfo(name = "last_activity_at") val lastActivityAt: Long,
    @ColumnInfo(name = "messages_in_sync") val messagesInSync: Boolean = false,
    @ColumnInfo(name = "reached_start") val reachedStart: Boolean = false,
    @ColumnInfo(name = "muted_until") val mutedUntil: Long? = null,
)

/**
 * One message. Server rows use the server id; messages still on this phone use `local:<clientMessageId>` and are
 * replaced by the server row (same [clientMessageId]) once sent.
 */
@Entity(
    tableName = "chat_messages",
    indices = [
        Index(value = ["conversation_id", "created_at"]),
        Index(value = ["client_message_id"], unique = true),
    ],
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "conversation_id") val conversationId: String,
    @ColumnInfo(name = "client_message_id") val clientMessageId: String?,
    @ColumnInfo(name = "sender_id") val senderId: String?,
    @ColumnInfo(name = "sender_name") val senderName: String?,
    /** PLAIN_TEXT, PLAIN_TEXT_WITH_IMAGES, RIDE, SYSTEM. */
    val type: String,
    val content: String?,
    /** List of [com.theriders.data.persistance.chatDataBase.StoredImage] as JSON. */
    @ColumnInfo(name = "images_json") val imagesJson: String?,
    @ColumnInfo(name = "ride_id") val rideId: String?,
    /** [com.theriders.data.remote.chat.ChatRideDto] as JSON, null when the ride can't be shown. */
    @ColumnInfo(name = "ride_json") val rideJson: String?,
    @ColumnInfo(name = "system_event") val systemEvent: String?,
    @ColumnInfo(name = "actor_id") val actorId: String?,
    @ColumnInfo(name = "actor_name") val actorName: String?,
    @ColumnInfo(name = "reply_to_id") val replyToId: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "edited_at") val editedAt: Long?,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
    /** SENDING, SENT, FAILED. */
    val status: String,
)

@Entity(tableName = "chat_members", primaryKeys = ["conversation_id", "user_id"])
data class ChatMemberEntity(
    @ColumnInfo(name = "conversation_id") val conversationId: String,
    @ColumnInfo(name = "user_id") val userId: String,
    @ColumnInfo(name = "display_name") val displayName: String?,
    val role: String,
    @ColumnInfo(name = "joined_at") val joinedAt: Long?,
    @ColumnInfo(name = "last_read_message_id") val lastReadMessageId: String?,
)
