package com.theriders.data.worker.sendChatMessage

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.theriders.data.persistance.chatDataBase.dao.ChatDaoWrapper
import com.theriders.data.persistance.chatDataBase.entity.ChatMessageEntity
import com.theriders.data.mapper.chat.ChatTypes
import com.theriders.data.persistance.dataStore.chat.ChatPhotoStore
import com.theriders.data.remote.chat.ChatApi
import com.theriders.data.remote.chat.ChatUploadUrlRequestDto
import com.theriders.data.remote.chat.SendImageDto
import com.theriders.data.remote.chat.SendMessageRequestDto
import com.theriders.data.remote.chat.SendMetadataDto
import com.theriders.data.remote.imageUploader.PresignedUploader
import com.theriders.data.remote.imageUploader.UploadRejectedException
import com.theriders.domain.chat.model.MessageStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.File
import java.io.IOException

/**
 * Delivers one local message: uploads its photos (presigned PUT, progress saved per photo), then POSTs it with its
 * clientMessageId — the backend answers a retry with the stored message, so nothing is ever sent twice. Transient
 * failures retry with backoff; client errors or too many attempts mark the message FAILED (Retry in the UI).
 */
@HiltWorker
class SendMessageWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val api: ChatApi,
    private val chatDaoWrapper: ChatDaoWrapper,
    private val uploader: PresignedUploader,
    private val photos: ChatPhotoStore,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val clientId = inputData.getString(KEY_CLIENT_MESSAGE_ID) ?: return Result.success()
        val row = chatDaoWrapper.dao.messageByClientId(clientId) ?: return Result.success()
        if (row.status != MessageStatus.SENDING.name) return Result.success()
        return try {
            val withKeys = uploadPhotos(row)
            val sent = api.send(row.conversationId, request(withKeys))
            chatDaoWrapper.applyServerMessage(sent, live = false)
            chatDaoWrapper.mapper.decodeImages(row.imagesJson).mapNotNull { it.localPath }
                .forEach { photos.delete(it) }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() in 400..499 && e.code() != 408 && e.code() != 429) fail(clientId) else retryOrFail(
                clientId
            )
        } catch (e: PhotoMissingException) {
            // The JPEG was cleared from app storage: this message can never be sent.
            fail(clientId)
        } catch (e: UploadRejectedException) {
            // Expired presigned URL etc.: a fresh attempt asks for a new one.
            retryOrFail(clientId)
        } catch (e: IOException) {
            retryOrFail(clientId)
        }
    }

    /** Uploads photos that have no mediaKey yet and saves each key as it lands. */
    private suspend fun uploadPhotos(row: ChatMessageEntity): ChatMessageEntity {
        if (row.type != ChatTypes.PHOTOS) return row
        var current = row
        val images = chatDaoWrapper.mapper.decodeImages(row.imagesJson).toMutableList()
        images.forEachIndexed { index, image ->
            if (image.mediaKey != null) return@forEachIndexed
            val file = image.localPath?.let(::File)?.takeIf { it.exists() }
                ?: throw PhotoMissingException()
            val ticket = api.imageUploadUrl(
                row.conversationId,
                ChatUploadUrlRequestDto(CONTENT_TYPE, file.length())
            )
            uploader.upload(ticket.uploadUrl, ticket.method, ticket.headers, file, CONTENT_TYPE)
            images[index] = image.copy(mediaKey = ticket.mediaKey)
            current = current.copy(imagesJson = chatDaoWrapper.mapper.encodeImages(images))
            chatDaoWrapper.insertLocal(current)
        }
        return current
    }

    private fun request(row: ChatMessageEntity) = SendMessageRequestDto(
        clientMessageId = row.clientMessageId ?: row.id.removePrefix("local:"),
        messageType = row.type,
        content = row.content,
        metadata = when (row.type) {
            ChatTypes.PHOTOS -> SendMetadataDto(
                images = chatDaoWrapper.mapper.decodeImages(row.imagesJson)
                    .map { SendImageDto(it.mediaKey!!, it.width, it.height) },
            )

            ChatTypes.RIDE -> SendMetadataDto(rideRefId = row.rideId)
            else -> null
        },
        replyToMessageId = row.replyToId,
    )

    private suspend fun retryOrFail(clientId: String): Result =
        if (runAttemptCount + 1 >= MAX_ATTEMPTS) fail(clientId) else Result.retry()

    private suspend fun fail(clientId: String): Result {
        chatDaoWrapper.dao.setStatus(clientId, MessageStatus.FAILED.name)
        return Result.success() // keep the outbox chain moving
    }

    companion object {
        const val KEY_CLIENT_MESSAGE_ID = "clientMessageId"
        private const val CONTENT_TYPE = "image/jpeg"
        private const val MAX_ATTEMPTS = 6
    }
}

private class PhotoMissingException : Exception()
