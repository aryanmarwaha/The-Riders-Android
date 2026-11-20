package com.theriders.data.persistance.dataStore.chat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.core.net.toUri
import com.theriders.domain.chat.model.OutgoingPhoto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Photos waiting to be sent live in `filesDir/chat_outbox/`: downscaled to [MAX_EDGE_PX] and re-encoded as JPEG
 * (well under the backend's size limit, and EXIF incl. GPS is dropped). Deleted once the message is sent.
 */
class ChatPhotoStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val root: File get() = File(context.filesDir, ROOT_DIR)

    suspend fun prepare(sourceUri: String): OutgoingPhoto? = withContext(Dispatchers.IO) {
        try {
            val source = ImageDecoder.createSource(context.contentResolver, sourceUri.toUri())
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val (w, h) = info.size.width to info.size.height
                val scale = MAX_EDGE_PX.toFloat() / max(w, h)
                if (scale < 1f) decoder.setTargetSize(
                    (w * scale).roundToInt(),
                    (h * scale).roundToInt()
                )
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
            root.mkdirs()
            val file = File(root, "${UUID.randomUUID()}.jpg")
            val photo = OutgoingPhoto(file.absolutePath, bitmap.width, bitmap.height)
            try {
                file.outputStream()
                    .use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            } finally {
                bitmap.recycle()
            }
            photo
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    /** Only ever deletes inside the outbox folder. */
    suspend fun delete(path: String) {
        withContext(Dispatchers.IO) {
            val file = File(path)
            if (file.canonicalPath.startsWith(root.canonicalPath + File.separator)) file.delete()
        }
    }

    private companion object {
        const val ROOT_DIR = "chat_outbox"
        const val MAX_EDGE_PX = 2048
        const val JPEG_QUALITY = 85
    }
}
