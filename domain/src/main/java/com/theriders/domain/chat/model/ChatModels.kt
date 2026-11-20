package com.theriders.domain.chat.model

import com.theriders.domain.model.ride.RideStatus
import java.time.Instant

/** The viewer's role in a chat. Owners and admins manage the chat; only the owner archives it. */
enum class ChatRole {
    OWNER, ADMIN, MEMBER;

    val isAdmin: Boolean get() = this != MEMBER

    /** True when this role may remove / change the role of someone with [other]. */
    fun outranks(other: ChatRole): Boolean = ordinal < other.ordinal && isAdmin
}

enum class ConversationType { GROUP, DIRECT }

/**
 * One chat as cached on the phone (Room is the source of truth).
 *
 * @param myRole null when the viewer is no longer a member.
 * @param unreadCount others' messages after the viewer's read marker.
 */
data class Conversation(
    val id: String,
    val type: ConversationType,
    val title: String,
    val description: String?,
    val pictureUrl: String?,
    val isArchived: Boolean,
    val memberCount: Int,
    val myRole: ChatRole?,
    val unreadCount: Int,
    val pinnedMessageIds: List<String>,
    val lastMessage: Message?,
    val lastActivityAt: Instant,
    /** The viewer silenced pushes for this chat until then; null = not muted. */
    val mutedUntil: Instant? = null,
) {
    fun isMuted(now: Instant): Boolean = mutedUntil?.isAfter(now) == true
}

/** A rider as shown in chat (sender, actor, member). */
data class ChatUserRef(
    val userId: String,
    val displayName: String?,
)

/** Delivery state of a message (only the viewer's own messages are ever [SENDING] or [FAILED]). */
enum class MessageStatus { SENDING, SENT, FAILED }

data class ChatImage(
    /** Null while the photo is still only on this phone. */
    val mediaKey: String?,
    val url: String?,
    /** Local JPEG while sending. */
    val localPath: String?,
    val width: Int?,
    val height: Int?,
)

/** Live ride details behind a ride card / system line. */
data class ChatRide(
    val id: String,
    val title: String,
    val startsAt: Instant?,
    val status: RideStatus,
    val coverImageUrl: String?,
    val participantCount: Int,
    val maxParticipants: Int?,
)

sealed interface MessageContent {
    data class Text(val text: String) : MessageContent

    data class Photos(val images: List<ChatImage>, val caption: String?) : MessageContent

    /** [ride] is null when the ride can't be shown ("Ride unavailable"). */
    data class Ride(val rideId: String, val ride: ChatRide?, val comment: String?) : MessageContent

    /** Server-posted line, e.g. RIDE_LINKED: "Aryan added the ride Coffee run". */
    data class System(val event: String, val actor: ChatUserRef?, val ride: ChatRide?) :
        MessageContent

    data object Deleted : MessageContent
}

/**
 * @param id server id, or `local:<clientMessageId>` while the message only exists on this phone.
 * @param isMine sent by the viewer.
 */
data class Message(
    val id: String,
    val clientMessageId: String?,
    val conversationId: String,
    val sender: ChatUserRef?,
    val content: MessageContent,
    val replyToMessageId: String?,
    val createdAt: Instant,
    val editedAt: Instant?,
    val status: MessageStatus,
    val isMine: Boolean,
) {
    val isLocal: Boolean get() = id.startsWith(LOCAL_ID_PREFIX)
    val isDeleted: Boolean get() = content is MessageContent.Deleted

    /** Only text (or a caption) can be edited, and only on the viewer's own sent messages. */
    val isEditable: Boolean
        get() = isMine && status == MessageStatus.SENT &&
                (content is MessageContent.Text || content is MessageContent.Photos || content is MessageContent.Ride)

    /** Text a "Copy" action puts on the clipboard. */
    val copyableText: String?
        get() = when (content) {
            is MessageContent.Text -> content.text
            is MessageContent.Photos -> content.caption
            is MessageContent.Ride -> content.comment
            else -> null
        }?.takeIf { it.isNotBlank() }

    companion object {
        const val LOCAL_ID_PREFIX = "local:"
        fun localId(clientMessageId: String): String = LOCAL_ID_PREFIX + clientMessageId
    }
}

data class ChatMember(
    val userId: String,
    val displayName: String?,
    val role: ChatRole,
    val joinedAt: Instant?,
    val lastReadMessageId: String?,
)

/** Live link state shown in the inbox / thread header. */
enum class ConnectionState { LIVE, CONNECTING, OFFLINE }

/** Someone is typing in a chat until [until]. */
data class TypingUser(
    val userId: String,
    val displayName: String?,
    val until: Instant,
)

/** A rider who can be added to a chat (search result or "from your rides" suggestion). */
data class ChatCandidate(
    val userId: String,
    val displayName: String,
    /** Most recent ride shared with the viewer (suggestions only). */
    val sharedRide: SharedRide?,
)

data class SharedRide(
    val id: String,
    val title: String,
    val startsAt: Instant?,
    val isCompleted: Boolean,
)

/** One of the viewer's upcoming rides, for "Share a ride". */
data class ShareableRide(
    val id: String,
    val title: String,
    val startsAt: Instant,
    val timeZone: String,
    val isOrganizer: Boolean,
    val participantCount: Int,
    val coverImageUrl: String?,
)

/** A photo picked to send: already downscaled to a JPEG on this phone. */
data class OutgoingPhoto(
    val localPath: String,
    val width: Int,
    val height: Int,
)

/** Editable chat fields (owner / admin). Null = unchanged; an empty description clears it. */
data class ChatEdit(
    val title: String? = null,
    val description: String? = null,
    /** A picked image (content URI); uploaded first. */
    val newPictureUri: String? = null,
    val removePicture: Boolean = false,
)
