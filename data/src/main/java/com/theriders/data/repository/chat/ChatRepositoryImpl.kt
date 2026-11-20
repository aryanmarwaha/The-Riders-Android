package com.theriders.data.repository.chat

import com.theriders.data.persistance.chatDataBase.entity.ChatMessageEntity
import com.theriders.data.persistance.chatDataBase.StoredImage
import com.theriders.data.mapper.chat.ChatTypes
import com.theriders.data.persistance.dataStore.chat.ChatPhotoStore
import com.theriders.data.remote.chat.ChatApi
import com.theriders.data.remote.chat.ChatUploadUrlRequestDto
import com.theriders.data.remote.chat.EditMessageRequestDto
import com.theriders.data.remote.chat.MarkReadRequestDto
import com.theriders.data.remote.chat.UpdateConversationRequestDto
import com.theriders.data.worker.sendChatMessage.EnqueueSendChatMessage
import com.theriders.data.persistance.chatDataBase.manager.ChatRemoteSync
import com.theriders.data.persistance.chatDataBase.dao.ChatDaoWrapper
import com.theriders.data.mapper.rides.toDomain
import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.data.remote.imageUploader.PresignedUploader
import com.theriders.domain.chat.model.ChatEdit
import com.theriders.domain.chat.model.Conversation
import com.theriders.domain.chat.model.Message
import com.theriders.domain.chat.model.MessageStatus
import com.theriders.domain.chat.model.OutgoingPhoto
import com.theriders.domain.chat.model.ShareableRide
import com.theriders.domain.chat.repository.ChatRepository
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject

class ChatRepositoryImpl @Inject constructor(
    private val api: ChatApi,
    private val store: ChatDaoWrapper,
    private val remote: ChatRemoteSync,
    private val outbox: EnqueueSendChatMessage,
    private val photos: ChatPhotoStore,
    private val uploader: PresignedUploader,
    private val errors: MapToSafeApiCall,
) : ChatRepository {

    private val dao get() = store.dao
    private val mapper get() = store.mapper

    private fun myIdFlow(): Flow<String?> = flow { emit(store.myUserId()) }

    override fun observeInbox(): Flow<List<Conversation>> =
        combine(dao.observeConversations(), dao.observeUnsent(), myIdFlow()) { rows, unsent, me ->
            val newestUnsent = unsent.groupBy { it.conversationId }
                .mapValues { (_, list) -> list.maxBy { it.createdAt } }
            rows.map { mapper.conversation(it, me, newestUnsent[it.id]) }
                .sortedByDescending { it.lastActivityAt }
        }.flowOn(Dispatchers.Default)

    override fun observeConversation(conversationId: String): Flow<Conversation?> =
        combine(dao.observeConversation(conversationId), myIdFlow()) { row, me ->
            row?.let { mapper.conversation(it, me, null) }
        }.flowOn(Dispatchers.Default)

    override fun observeMessages(conversationId: String, limit: Int): Flow<List<Message>> =
        combine(dao.observeMessages(conversationId, limit), myIdFlow()) { rows, me ->
            rows.map { mapper.message(it, me) }
        }.flowOn(Dispatchers.Default)

    override suspend fun refreshInbox(): RemoteOutcome<Unit> = remote.refreshInbox()

    override suspend fun syncConversation(conversationId: String): RemoteOutcome<Unit> =
        remote.syncConversation(conversationId)

    override suspend fun loadOlder(conversationId: String): RemoteOutcome<Boolean> =
        remote.loadOlder(conversationId)

    // ---------------------------------------------------------------- sending (outbox)

    override suspend fun sendText(conversationId: String, text: String, replyToMessageId: String?) =
        queue(conversationId, ChatTypes.TEXT, content = text, replyTo = replyToMessageId)

    override suspend fun sendPhotos(
        conversationId: String,
        photos: List<OutgoingPhoto>,
        caption: String?
    ) =
        queue(
            conversationId, ChatTypes.PHOTOS, content = caption,
            images = photos.map {
                StoredImage(
                    localPath = it.localPath,
                    width = it.width,
                    height = it.height
                )
            },
        )

    override suspend fun shareRide(conversationId: String, rideId: String, comment: String?) =
        queue(conversationId, ChatTypes.RIDE, content = comment, rideId = rideId)

    private suspend fun queue(
        conversationId: String,
        type: String,
        content: String? = null,
        images: List<StoredImage>? = null,
        rideId: String? = null,
        replyTo: String? = null,
    ) {
        val clientId = UUID.randomUUID().toString()
        val me = store.myUserId()
        store.insertLocal(
            ChatMessageEntity(
                id = Message.localId(clientId),
                conversationId = conversationId,
                clientMessageId = clientId,
                senderId = me,
                senderName = null,
                type = type,
                content = content,
                imagesJson = images?.let(mapper::encodeImages),
                rideId = rideId,
                rideJson = null,
                systemEvent = null,
                actorId = null,
                actorName = null,
                replyToId = replyTo,
                createdAt = System.currentTimeMillis(),
                editedAt = null,
                isDeleted = false,
                status = MessageStatus.SENDING.name,
            )
        )
        outbox.enqueue(clientId)
    }

    override suspend fun retry(clientMessageId: String) {
        dao.setStatus(clientMessageId, MessageStatus.SENDING.name)
        outbox.enqueue(clientMessageId)
    }

    override suspend fun discard(clientMessageId: String) {
        val row = dao.messageByClientId(clientMessageId) ?: return
        if (row.status == MessageStatus.SENT.name) return
        mapper.decodeImages(row.imagesJson).mapNotNull { it.localPath }
            .forEach { photos.delete(it) }
        dao.deleteMessage(row.id)
    }

    // ---------------------------------------------------------------- direct calls

    override suspend fun edit(
        conversationId: String,
        messageId: String,
        text: String
    ): RemoteOutcome<Unit> = io {
        store.applyServerMessage(
            api.edit(conversationId, messageId, EditMessageRequestDto(text)),
            live = false
        )
    }

    override suspend fun delete(conversationId: String, messageId: String): RemoteOutcome<Unit> =
        io {
            api.delete(conversationId, messageId)
            dao.message(messageId)?.let { row ->
                dao.upsertMessages(
                    listOf(
                        row.copy(
                            isDeleted = true,
                            content = null,
                            imagesJson = null,
                            rideJson = null
                        )
                    )
                )
            }
        }

    override suspend fun setPinned(
        conversationId: String,
        messageId: String,
        pinned: Boolean
    ): RemoteOutcome<Unit> = io {
        val updated =
            if (pinned) api.pin(conversationId, messageId) else api.unpin(conversationId, messageId)
        store.saveConversation(updated)
    }

    override suspend fun markRead(conversationId: String, messageId: String) {
        dao.clearUnread(conversationId)
        store.myUserId()?.let { dao.setMemberRead(conversationId, it, messageId) }
        io { api.markRead(conversationId, MarkReadRequestDto(messageId)) }
    }

    override suspend fun shareableRides(): RemoteOutcome<List<ShareableRide>> = io {
        val organizing = api.myRides(
            role = "ORGANIZER",
            whenFilter = "UPCOMING",
            cursor = null,
            limit = RIDES_LIMIT
        )
            .items.map { it.toDomain() to true }
        val going =
            api.myRides(role = "RIDER", whenFilter = "UPCOMING", cursor = null, limit = RIDES_LIMIT)
                .items.map { it.toDomain() }
                .filter { it.myParticipationStatus == ParticipationStatus.JOINED }
                .map { it to false }
        (organizing + going).distinctBy { it.first.id }
            .sortedBy { it.first.startsAt }
            .map { (ride, isOrganizer) -> ride.toShareable(isOrganizer) }
    }

    override suspend fun ridesOfChat(conversationId: String): RemoteOutcome<List<RideSummary>> =
        io {
            api.ridesOfChat(conversationId, RIDES_LIMIT).items.map { it.toDomain() }
        }

    override suspend fun updateChat(conversationId: String, edit: ChatEdit): RemoteOutcome<Unit> =
        io {
            var pictureKey: String? = null
            edit.newPictureUri?.let { uri ->
                val photo = photos.prepare(uri) ?: throw IOException("Unreadable picture")
                try {
                    val file = File(photo.localPath)
                    val ticket = api.pictureUploadUrl(
                        conversationId,
                        ChatUploadUrlRequestDto(PICTURE_TYPE, file.length())
                    )
                    uploader.upload(
                        ticket.uploadUrl,
                        ticket.method,
                        ticket.headers,
                        file,
                        PICTURE_TYPE
                    )
                    pictureKey = ticket.mediaKey
                } finally {
                    photos.delete(photo.localPath)
                }
            }
            if (edit.removePicture && pictureKey == null) store.saveConversation(
                api.removePicture(
                    conversationId
                )
            )
            if (edit.title != null || edit.description != null || pictureKey != null) {
                store.saveConversation(
                    api.update(
                        conversationId,
                        UpdateConversationRequestDto(edit.title, edit.description, pictureKey)
                    )
                )
            }
        }

    override suspend fun preparePhoto(sourceUri: String): OutgoingPhoto? = photos.prepare(sourceUri)

    override suspend fun discardPhoto(photo: OutgoingPhoto) = photos.delete(photo.localPath)

    private suspend fun <T> io(block: suspend () -> T): DomainResult<T, RemoteError> =
        withContext(Dispatchers.IO) { errors.call { block() } }

    private fun RideSummary.toShareable(isOrganizer: Boolean) = ShareableRide(
        id = id,
        title = title,
        startsAt = startsAt,
        timeZone = timeZone,
        isOrganizer = isOrganizer,
        participantCount = participantCount,
        coverImageUrl = coverImage?.url,
    )

    private companion object {
        const val RIDES_LIMIT = 30
        const val PICTURE_TYPE = "image/jpeg"
    }
}
