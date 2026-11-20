package com.theriders.data.persistance.dataStore.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.core.net.toUri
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
 * Avatar / cover photos before upload: downscaled and re-encoded as JPEG in `cacheDir/profile_upload/` (EXIF, incl.
 * GPS, is dropped). The caller deletes the file after uploading.
 */
class ProfilePhotoStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val root: File get() = File(context.cacheDir, ROOT_DIR)

    /** Null when the picked file can't be read as an image. */
    suspend fun prepare(sourceUri: String, maxEdgePx: Int): File? = withContext(Dispatchers.IO) {
        try {
            val source = ImageDecoder.createSource(context.contentResolver, sourceUri.toUri())
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val (w, h) = info.size.width to info.size.height
                val scale = maxEdgePx.toFloat() / max(w, h)
                if (scale < 1f) decoder.setTargetSize(
                    (w * scale).roundToInt(),
                    (h * scale).roundToInt()
                )
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
            root.mkdirs()
            val file = File(root, "${UUID.randomUUID()}.jpg")
            try {
                file.outputStream()
                    .use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            } finally {
                bitmap.recycle()
            }
            file
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    /** Only ever deletes inside the upload folder. */
    suspend fun delete(file: File) {
        withContext(Dispatchers.IO) {
            if (file.canonicalPath.startsWith(root.canonicalPath + File.separator)) file.delete()
        }
    }

    companion object {
        const val AVATAR_MAX_EDGE_PX = 1024
        const val COVER_MAX_EDGE_PX = 2048
        const val CONTENT_TYPE = "image/jpeg"
        private const val ROOT_DIR = "profile_upload"
        private const val JPEG_QUALITY = 85
    }
}
