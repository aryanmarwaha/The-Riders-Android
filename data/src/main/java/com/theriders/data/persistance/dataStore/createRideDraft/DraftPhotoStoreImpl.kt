package com.theriders.data.persistance.dataStore.createRideDraft

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.core.net.toUri
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.DraftPhoto
import com.theriders.domain.repository.CreateRideOutcome
import com.theriders.domain.repository.DraftPhotoStore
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
 * Draft photos live in `filesDir/ride_drafts/{draftId}/`. Each picked image is decoded, downscaled to at most
 * [MAX_EDGE_PX] on its long edge and re-encoded as JPEG, which keeps uploads well under the backend's 10 MB limit
 * and drops EXIF (incl. GPS) from what we send.
 */
class DraftPhotoStoreImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : DraftPhotoStore {

    private val root: File get() = File(context.filesDir, ROOT_DIR)

    override suspend fun import(draftId: String, sourceUri: String): CreateRideOutcome<DraftPhoto> =
        withContext(Dispatchers.IO) {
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
                val dir = File(root, safeName(draftId)).apply { mkdirs() }
                val file = File(dir, "${UUID.randomUUID()}.jpg")
                val width = bitmap.width
                val height = bitmap.height
                try {
                    file.outputStream().use { out ->
                        bitmap.compress(
                            Bitmap.CompressFormat.JPEG,
                            JPEG_QUALITY,
                            out
                        )
                    }
                } finally {
                    bitmap.recycle()
                }
                DomainResult.Success(DraftPhoto(file.absolutePath, width, height))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DomainResult.Failure(CreateRideError.PhotoUnreadable)
            }
        }

    override suspend fun delete(photo: DraftPhoto) {
        withContext(Dispatchers.IO) {
            val file = File(photo.localPath)
            // Only ever delete inside our own folder.
            if (file.canonicalPath.startsWith(root.canonicalPath + File.separator)) file.delete()
        }
    }

    override suspend fun deleteAll(draftId: String) {
        withContext(Dispatchers.IO) { File(root, safeName(draftId)).deleteRecursively() }
    }

    override suspend fun deleteAllExcept(draftIds: Set<String>) {
        withContext(Dispatchers.IO) {
            val keep = draftIds.map(::safeName).toSet()
            root.listFiles()?.filter { it.isDirectory && it.name !in keep }
                ?.forEach { it.deleteRecursively() }
        }
    }

    private fun safeName(draftId: String) = draftId.filter { it.isLetterOrDigit() || it == '-' }

    companion object {
        private const val ROOT_DIR = "ride_drafts"
        const val MAX_EDGE_PX = 2048
        private const val JPEG_QUALITY = 85
    }
}
