package com.theriders.data.mapper.chat

import com.theriders.data.persistance.chatDataBase.entity.ChatConversationEntity
import com.theriders.data.persistance.chatDataBase.entity.ChatMemberEntity
import com.theriders.data.persistance.chatDataBase.entity.ChatMessageEntity
import com.theriders.data.persistance.chatDataBase.StoredImage
import com.theriders.data.remote.chat.ChatConversationDto
import com.theriders.data.remote.chat.ChatMemberDto
import com.theriders.data.remote.chat.ChatMessageDto
import com.theriders.data.remote.chat.ChatRideDto
import com.theriders.data.remote.chat.ConversationChangeDto
import com.theriders.domain.chat.model.ChatImage
import com.theriders.domain.chat.model.ChatMember
import com.theriders.domain.chat.model.ChatRide
import com.theriders.domain.chat.model.ChatRole
import com.theriders.domain.chat.model.ChatUserRef
import com.theriders.domain.chat.model.Conversation
import com.theriders.domain.chat.model.ConversationType
import com.theriders.domain.chat.model.Message
import com.theriders.domain.chat.model.MessageContent
import com.theriders.domain.chat.model.MessageStatus
import com.theriders.domain.model.ride.RideStatus
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.format.DateTimeParseException

internal object ChatTypes {
    const val TEXT = "PLAIN_TEXT"
    const val PHOTOS = "PLAIN_TEXT_WITH_IMAGES"
    const val RIDE = "RIDE"
    const val SYSTEM = "SYSTEM"
    const val STATUS_ACTIVE = "ACTIVE"
    const val STATUS_ARCHIVED = "ARCHIVED"
}

internal fun parseMillis(value: String?): Long? = try {
    value?.let { Instant.parse(it).toEpochMilli() }
} catch (e: DateTimeParseException) {
    null
}

/** DTO ↔ Room ↔ domain. Needs the app's [Json] for the JSON columns. */
internal class ChatMapper(private val json: Json) {

    private val imagesSerializer = ListSerializer(StoredImage.serializer())

    // ---------------------------------------------------------------- DTO → entity

    fun conversation(
        dto: ChatConversationDto,
        existing: ChatConversationEntity?
    ): ChatConversationEntity =
        ChatConversationEntity(
            id = dto.id,
            type = dto.type ?: "GROUP",
            title = dto.title.orEmpty(),
            description = dto.description,
            pictureUrl = dto.displayPictureUrl,
            status = dto.status ?: ChatTypes.STATUS_ACTIVE,
            memberCount = dto.memberCount,
            myRole = dto.myRole,
            unreadCount = dto.unreadCount,
            pinnedIds = dto.pinnedMessageIds.joinToString(","),
            lastMessageJson = dto.lastMessage?.let {
                json.encodeToString(
                    ChatMessageDto.serializer(),
                    it
                )
            },
            lastActivityAt = parseMillis(dto.lastActivityAt) ?: existing?.lastActivityAt ?: 0L,
            messagesInSync = existing?.messagesInSync ?: false,
            reachedStart = existing?.reachedStart ?: false,
            mutedUntil = parseMillis(dto.mutedUntil),
        )

    /** A realtime `conversation.updated` payload carries no viewer fields: keep role / unread / last message. */
    fun conversationChange(
        dto: ConversationChangeDto,
        existing: ChatConversationEntity?
    ): ChatConversationEntity =
        ChatConversationEntity(
            id = dto.id,
            type = dto.type ?: existing?.type ?: "GROUP",
            title = dto.title ?: existing?.title.orEmpty(),
            description = dto.description,
            pictureUrl = dto.displayPictureUrl,
            status = dto.status ?: existing?.status ?: ChatTypes.STATUS_ACTIVE,
            memberCount = dto.memberCount,
            myRole = existing?.myRole,
            unreadCount = existing?.unreadCount ?: 0,
            pinnedIds = dto.pinnedMessageIds.joinToString(","),
            lastMessageJson = existing?.lastMessageJson,
            lastActivityAt = parseMillis(dto.lastActivityAt) ?: existing?.lastActivityAt ?: 0L,
            messagesInSync = existing?.messagesInSync ?: false,
            reachedStart = existing?.reachedStart ?: false,
            mutedUntil = existing?.mutedUntil,
        )

    fun message(dto: ChatMessageDto): ChatMessageEntity = ChatMessageEntity(
        id = dto.id,
        conversationId = dto.conversationId,
        clientMessageId = dto.clientMessageId,
        senderId = dto.senderId ?: dto.sender?.userId,
        senderName = dto.sender?.displayName,
        type = dto.messageType,
        content = dto.content,
        imagesJson = dto.metadata?.images?.takeIf { it.isNotEmpty() }?.let { images ->
            json.encodeToString(
                imagesSerializer,
                images.map {
                    StoredImage(
                        mediaKey = it.mediaKey,
                        url = it.url,
                        width = it.width,
                        height = it.height
                    )
                },
            )
        },
        rideId = dto.metadata?.rideRefId ?: dto.ride?.id,
        rideJson = dto.ride?.let { json.encodeToString(ChatRideDto.serializer(), it) },
        systemEvent = dto.metadata?.event,
        actorId = dto.metadata?.actorId ?: dto.actor?.userId,
        actorName = dto.actor?.displayName,
        replyToId = dto.replyToMessageId,
        createdAt = parseMillis(dto.createdAt) ?: 0L,
        editedAt = parseMillis(dto.editedAt),
        isDeleted = dto.isDeleted,
        status = MessageStatus.SENT.name,
    )

    fun member(conversationId: String, dto: ChatMemberDto): ChatMemberEntity = ChatMemberEntity(
        conversationId = conversationId,
        userId = dto.userId,
        displayName = dto.displayName,
        role = dto.role ?: ChatRole.MEMBER.name,
        joinedAt = parseMillis(dto.joinedAt),
        lastReadMessageId = dto.lastReadMessageId,
    )

    fun encodeImages(images: List<StoredImage>): String =
        json.encodeToString(imagesSerializer, images)

    fun decodeImages(value: String?): List<StoredImage> =
        value?.let { runCatching { json.decodeFromString(imagesSerializer, it) }.getOrNull() }
            .orEmpty()

    // ---------------------------------------------------------------- entity → domain

    fun conversation(
        entity: ChatConversationEntity,
        myUserId: String?,
        localNewest: ChatMessageEntity?
    ): Conversation {
        val serverLast = entity.lastMessageJson
            ?.let {
                runCatching {
                    json.decodeFromString(
                        ChatMessageDto.serializer(),
                        it
                    )
                }.getOrNull()
            }
            ?.let { message(message(it), myUserId) }
        // An unsent message of mine is newer than the server's last message.
        val last = if (localNewest != null && localNewest.status != MessageStatus.SENT.name &&
            localNewest.createdAt >= (serverLast?.createdAt?.toEpochMilli() ?: 0L)
        ) message(localNewest, myUserId) else serverLast
        return Conversation(
            id = entity.id,
            type = if (entity.type == "DIRECT") ConversationType.DIRECT else ConversationType.GROUP,
            title = entity.title,
            description = entity.description,
            pictureUrl = entity.pictureUrl,
            isArchived = entity.status == ChatTypes.STATUS_ARCHIVED,
            memberCount = entity.memberCount,
            myRole = entity.myRole?.let { runCatching { ChatRole.valueOf(it) }.getOrNull() },
            unreadCount = entity.unreadCount,
            pinnedMessageIds = entity.pinnedIds.split(',').filter { it.isNotBlank() },
            lastMessage = last,
            lastActivityAt = Instant.ofEpochMilli(
                maxOf(
                    entity.lastActivityAt,
                    last?.createdAt?.toEpochMilli() ?: 0L
                )
            ),
            mutedUntil = entity.mutedUntil?.let(Instant::ofEpochMilli),
        )
    }

    fun message(entity: ChatMessageEntity, myUserId: String?): Message {
        val ride = entity.rideJson
            ?.let {
                runCatching {
                    json.decodeFromString(
                        ChatRideDto.serializer(),
                        it
                    )
                }.getOrNull()
            }
            ?.let(::ride)
        val content: MessageContent = when {
            entity.isDeleted -> MessageContent.Deleted
            entity.type == ChatTypes.PHOTOS -> MessageContent.Photos(
                images = decodeImages(entity.imagesJson).map {
                    ChatImage(it.mediaKey, it.url, it.localPath, it.width, it.height)
                },
                caption = entity.content,
            )

            entity.type == ChatTypes.RIDE -> MessageContent.Ride(
                rideId = entity.rideId.orEmpty(),
                ride = ride,
                comment = entity.content,
            )

            entity.type == ChatTypes.SYSTEM -> MessageContent.System(
                event = entity.systemEvent.orEmpty(),
                actor = entity.actorId?.let { ChatUserRef(it, entity.actorName) },
                ride = ride,
            )

            else -> MessageContent.Text(entity.content.orEmpty())
        }
        return Message(
            id = entity.id,
            clientMessageId = entity.clientMessageId,
            conversationId = entity.conversationId,
            sender = entity.senderId?.let { ChatUserRef(it, entity.senderName) },
            content = content,
            replyToMessageId = entity.replyToId,
            createdAt = Instant.ofEpochMilli(entity.createdAt),
            editedAt = entity.editedAt?.let(Instant::ofEpochMilli),
            status = runCatching { MessageStatus.valueOf(entity.status) }.getOrDefault(MessageStatus.SENT),
            isMine = myUserId != null && entity.senderId == myUserId,
        )
    }

    fun member(entity: ChatMemberEntity): ChatMember = ChatMember(
        userId = entity.userId,
        displayName = entity.displayName,
        role = runCatching { ChatRole.valueOf(entity.role) }.getOrDefault(ChatRole.MEMBER),
        joinedAt = entity.joinedAt?.let(Instant::ofEpochMilli),
        lastReadMessageId = entity.lastReadMessageId,
    )

    private fun ride(dto: ChatRideDto): ChatRide = ChatRide(
        id = dto.id,
        title = dto.title,
        startsAt = parseMillis(dto.startsAt)?.let(Instant::ofEpochMilli),
        status = runCatching { RideStatus.valueOf(dto.status.orEmpty()) }.getOrDefault(RideStatus.UNKNOWN),
        coverImageUrl = dto.coverImageUrl,
        participantCount = dto.participantCount,
        maxParticipants = dto.maxParticipants,
    )
}
