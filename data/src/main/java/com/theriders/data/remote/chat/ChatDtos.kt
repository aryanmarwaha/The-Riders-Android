package com.theriders.data.remote.chat

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Backend `ConversationView` (API.md §5). Enums stay strings and are mapped leniently. */
@Serializable
data class ChatConversationDto(
    val id: String,
    val type: String? = null,
    val title: String? = null,
    val description: String? = null,
    val displayPictureUrl: String? = null,
    val status: String? = null,
    val memberCount: Int = 0,
    val myRole: String? = null,
    val unreadCount: Int = 0,
    val pinnedMessageIds: List<String> = emptyList(),
    val lastMessage: ChatMessageDto? = null,
    val lastActivityAt: String? = null,
    val createdAt: String? = null,
    val mutedUntil: String? = null,
)

/** `PATCH /conversations/{id}/me`: the viewer's own settings. Null [mutedUntil] unmutes. */
@Serializable
data class MyMembershipSettingsDto(val mutedUntil: String? = null)

@Serializable
data class ChatUserDto(
    val userId: String,
    val displayName: String? = null,
)

@Serializable
data class ChatImageDto(
    val mediaKey: String,
    val url: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val contentType: String? = null,
)

@Serializable
data class ChatMetadataDto(
    val images: List<ChatImageDto>? = null,
    val rideRefId: String? = null,
    val event: String? = null,
    val actorId: String? = null,
)

/** Live ride details on RIDE / SYSTEM messages. */
@Serializable
data class ChatRideDto(
    val id: String,
    val title: String,
    val startsAt: String? = null,
    val status: String? = null,
    val vehicleType: String? = null,
    val coverImageUrl: String? = null,
    val participantCount: Int = 0,
    val maxParticipants: Int? = null,
)

/** Backend `MessageView`. */
@Serializable
data class ChatMessageDto(
    val id: String,
    val conversationId: String,
    val senderId: String? = null,
    val sender: ChatUserDto? = null,
    val messageType: String,
    val content: String? = null,
    val metadata: ChatMetadataDto? = null,
    val ride: ChatRideDto? = null,
    val replyToMessageId: String? = null,
    val clientMessageId: String? = null,
    val createdAt: String,
    val editedAt: String? = null,
    val isDeleted: Boolean = false,
    val actor: ChatUserDto? = null,
)

@Serializable
data class ChatMemberDto(
    val userId: String,
    val displayName: String? = null,
    val role: String? = null,
    val joinedAt: String? = null,
    val lastReadMessageId: String? = null,
)

@Serializable
data class ChatPageDto<T>(
    val items: List<T> = emptyList(),
    val nextCursor: String? = null,
)

@Serializable
data class SendImageDto(val mediaKey: String, val width: Int?, val height: Int?)

@Serializable
data class SendMetadataDto(
    val images: List<SendImageDto>? = null,
    val rideRefId: String? = null,
)

@Serializable
data class SendMessageRequestDto(
    val clientMessageId: String,
    val messageType: String,
    val content: String? = null,
    val metadata: SendMetadataDto? = null,
    val replyToMessageId: String? = null,
)

@Serializable
data class EditMessageRequestDto(val content: String)

@Serializable
data class MarkReadRequestDto(val lastReadMessageId: String)

@Serializable
data class AddMembersRequestDto(val userIds: List<String>)

@Serializable
data class ChangeRoleRequestDto(val role: String)

/** Only non-null fields are sent (the app's Json has `explicitNulls = false`). */
@Serializable
data class UpdateConversationRequestDto(
    val title: String? = null,
    val description: String? = null,
    val displayPictureKey: String? = null,
)

@Serializable
data class ChatUploadUrlRequestDto(val contentType: String, val sizeBytes: Long)

@Serializable
data class ChatUploadTicketDto(
    val mediaKey: String,
    val uploadUrl: String,
    val method: String? = null,
    val headers: Map<String, String> = emptyMap(),
)

/** `GET /api/v1/users/search` item. */
@Serializable
data class PublicUserDto(
    val id: String,
    val displayName: String? = null,
)

/** `GET /api/v1/rides/co-riders` item. */
@Serializable
data class CoRiderDto(
    val userId: String,
    val displayName: String? = null,
    val ride: CoRiderRideDto? = null,
)

@Serializable
data class CoRiderRideDto(
    val id: String,
    val title: String,
    val startsAt: String? = null,
    val status: String? = null,
)

@Serializable
data class RegisterDeviceRequestDto(
    val token: String,
    val platform: String,
    val appVersion: String?,
)

/** Envelope of every realtime event on `/user/queue/chat` (API.md §5.13). */
@Serializable
data class ChatSocketEventDto(
    val type: String,
    val conversationId: String? = null,
    val at: String? = null,
    val payload: JsonElement? = null,
)

/** `conversation.updated|added|removed` payload. */
@Serializable
data class ConversationChangeDto(
    val id: String,
    val type: String? = null,
    val title: String? = null,
    val description: String? = null,
    val displayPictureUrl: String? = null,
    val status: String? = null,
    val memberCount: Int = 0,
    val pinnedMessageIds: List<String> = emptyList(),
    val lastActivityAt: String? = null,
)

@Serializable
data class MemberChangeDto(
    val upserted: List<ChatMemberDto> = emptyList(),
    val removed: List<String> = emptyList(),
    val memberCount: Int = 0,
)

@Serializable
data class ReadMarkerDto(val userId: String, val lastReadMessageId: String? = null)

@Serializable
data class TypingDto(val userId: String, val until: String? = null)
