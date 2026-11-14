package com.theriders.domain.usecase.createride

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.AdminConversation
import com.theriders.domain.model.createride.DraftPhoto
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.repository.ConversationRepository
import com.theriders.domain.repository.DraftPhotoStore
import com.theriders.domain.repository.RemoteOutcome
import com.theriders.domain.repository.RideCreationRepository
import com.theriders.domain.repository.RideDraftRepository
import com.theriders.domain.repository.UserSessionRepository
import javax.inject.Inject

/** Copies picked images into the draft. Stops at [RideDraft.MAX_PHOTOS] in total; unreadable images are skipped. */
class ImportDraftPhotosUseCase @Inject constructor(
    private val photos: DraftPhotoStore,
) {
    suspend operator fun invoke(
        draftId: String,
        uris: List<String>,
        alreadyAttached: Int
    ): ImportedPhotos {
        val room = (RideDraft.MAX_PHOTOS - alreadyAttached).coerceAtLeast(0)
        val imported = mutableListOf<DraftPhoto>()
        var failed = 0
        for (uri in uris.take(room)) {
            when (val result = photos.import(draftId, uri)) {
                is DomainResult.Success -> imported += result.data
                is DomainResult.Failure -> failed++
            }
        }
        return ImportedPhotos(
            imported,
            failed = failed,
            skippedOverLimit = (uris.size - room).coerceAtLeast(0)
        )
    }
}

data class ImportedPhotos(val photos: List<DraftPhoto>, val failed: Int, val skippedOverLimit: Int)

class RemoveDraftPhotoUseCase @Inject constructor(
    private val photos: DraftPhotoStore,
) {
    suspend operator fun invoke(photo: DraftPhoto) = photos.delete(photo)
}

/**
 * Creates the ride (idempotent per draft). On success the draft row is removed so it no longer shows up as a draft;
 * its photo files stay until [FinishPublishedDraftUseCase] runs after the uploads.
 */
class CreateRideFromDraftUseCase @Inject constructor(
    private val creation: RideCreationRepository,
    private val drafts: RideDraftRepository,
    private val session: UserSessionRepository,
) {
    suspend operator fun invoke(draft: RideDraft): RemoteOutcome<String> {
        if (session.currentSession() == null) return DomainResult.Failure(RemoteError.LoginRequired)
        val result = creation.createRide(draft)
        if (result is DomainResult.Success) drafts.delete(draft.id)
        return result
    }
}

class UploadRidePhotoUseCase @Inject constructor(
    private val creation: RideCreationRepository,
) {
    suspend operator fun invoke(rideId: String, photo: DraftPhoto): RemoteOutcome<Unit> =
        creation.uploadPhoto(rideId, photo)
}

/** Deletes the local photo files of a published draft. */
class FinishPublishedDraftUseCase @Inject constructor(
    private val photos: DraftPhotoStore,
) {
    suspend operator fun invoke(draftId: String) = photos.deleteAll(draftId)
}

class GetAdminConversationsUseCase @Inject constructor(
    private val conversations: ConversationRepository,
) {
    suspend operator fun invoke(
        cursor: String? = null,
        limit: Int = PAGE_SIZE
    ): RemoteOutcome<Page<AdminConversation>> =
        conversations.getAdminConversations(cursor, limit)

    companion object {
        const val PAGE_SIZE = 30
    }
}

