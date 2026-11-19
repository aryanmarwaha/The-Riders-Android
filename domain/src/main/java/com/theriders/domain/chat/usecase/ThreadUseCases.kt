package com.theriders.domain.chat.usecase

import com.theriders.domain.chat.model.Conversation
import com.theriders.domain.chat.model.Message
import com.theriders.domain.chat.model.OutgoingPhoto
import com.theriders.domain.chat.model.ShareableRide
import com.theriders.domain.chat.model.TypingUser
import com.theriders.domain.chat.repository.ChatRealtime
import com.theriders.domain.chat.repository.ChatRepository
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveConversationUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    operator fun invoke(conversationId: String): Flow<Conversation?> =
        chats.observeConversation(conversationId)
}

class ObserveMessagesUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    operator fun invoke(conversationId: String, limit: Int): Flow<List<Message>> =
        chats.observeMessages(conversationId, limit)
}

class SyncConversationUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(conversationId: String): RemoteOutcome<Unit> =
        chats.syncConversation(conversationId)
}

class LoadOlderMessagesUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    /** @return true when the start of the chat was reached. */
    suspend operator fun invoke(conversationId: String): RemoteOutcome<Boolean> =
        chats.loadOlder(conversationId)
}

/** Text rules shared by send and edit: trimmed, 1–[MAX_TEXT_LENGTH] characters. */
object MessageText {
    const val MAX_TEXT_LENGTH = 4000

    fun normalize(raw: String): String? =
        raw.trim().takeIf { it.isNotEmpty() && it.length <= MAX_TEXT_LENGTH }
}

/** @return false when there is nothing valid to send. */
class SendTextMessageUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(
        conversationId: String,
        text: String,
        replyToMessageId: String?
    ): Boolean {
        val body = MessageText.normalize(text) ?: return false
        chats.sendText(conversationId, body, replyToMessageId)
        return true
    }
}

class SendPhotosUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(
        conversationId: String,
        photos: List<OutgoingPhoto>,
        caption: String?
    ): Boolean {
        if (photos.isEmpty() || photos.size > MAX_PHOTOS) return false
        chats.sendPhotos(
            conversationId,
            photos,
            caption?.trim()?.takeIf { it.isNotEmpty() }?.take(MessageText.MAX_TEXT_LENGTH)
        )
        return true
    }

    companion object {
        const val MAX_PHOTOS = 10
    }
}

class PreparePhotoUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(sourceUri: String): OutgoingPhoto? = chats.preparePhoto(sourceUri)
}

class DiscardPhotoUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(photo: OutgoingPhoto) = chats.discardPhoto(photo)
}

class ShareRideUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(conversationId: String, rideId: String, comment: String?) =
        chats.shareRide(conversationId, rideId, comment?.trim()?.takeIf { it.isNotEmpty() })
}

class GetShareableRidesUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(): RemoteOutcome<List<ShareableRide>> = chats.shareableRides()
}

class RetryMessageUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(clientMessageId: String) = chats.retry(clientMessageId)
}

class DiscardMessageUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(clientMessageId: String) = chats.discard(clientMessageId)
}

class EditMessageUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    /** @return null when the text is empty / too long (nothing is sent). */
    suspend operator fun invoke(
        conversationId: String,
        messageId: String,
        text: String
    ): RemoteOutcome<Unit>? {
        val body = MessageText.normalize(text) ?: return null
        return chats.edit(conversationId, messageId, body)
    }
}

class DeleteMessageUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(conversationId: String, messageId: String): RemoteOutcome<Unit> =
        chats.delete(conversationId, messageId)
}

class SetMessagePinnedUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(
        conversationId: String,
        messageId: String,
        pinned: Boolean
    ): RemoteOutcome<Unit> =
        chats.setPinned(conversationId, messageId, pinned)
}

class MarkChatReadUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(conversationId: String, messageId: String) {
        if (messageId.startsWith(Message.LOCAL_ID_PREFIX)) return
        chats.markRead(conversationId, messageId)
    }
}

class ObserveTypingUseCase @Inject constructor(
    private val realtime: ChatRealtime,
) {
    operator fun invoke(conversationId: String): Flow<List<TypingUser>> =
        realtime.observeTyping(conversationId)
}

class SendTypingUseCase @Inject constructor(
    private val realtime: ChatRealtime,
) {
    operator fun invoke(conversationId: String) = realtime.sendTyping(conversationId)
}

/** Tells the sync engine which chat is on screen. */
class SetOpenConversationUseCase @Inject constructor(
    private val realtime: ChatRealtime,
) {
    operator fun invoke(conversationId: String) = realtime.setOpenConversation(conversationId)

    fun close(conversationId: String) = realtime.closeConversation(conversationId)
}
