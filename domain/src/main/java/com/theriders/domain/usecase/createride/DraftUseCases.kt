package com.theriders.domain.usecase.createride

import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideDraftSummary
import com.theriders.domain.repository.DraftPhotoStore
import com.theriders.domain.repository.RideDraftRepository
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** A blank draft in the device's time zone. Not saved until it has content. */
class NewRideDraftUseCase @Inject constructor() {
    operator fun invoke(
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): RideDraft =
        RideDraft(
            id = UUID.randomUUID().toString(),
            createdAt = now,
            updatedAt = now,
            timeZone = zone.id
        )
}

class ObserveRideDraftsUseCase @Inject constructor(
    private val drafts: RideDraftRepository,
) {
    operator fun invoke(): Flow<List<RideDraftSummary>> = drafts.observeDrafts()
}

class GetRideDraftUseCase @Inject constructor(
    private val drafts: RideDraftRepository,
) {
    suspend operator fun invoke(id: String): RideDraft? = drafts.get(id)
}

/** Saves (insert or replace) a draft that has content, stamping [RideDraft.updatedAt]. Empty drafts are not kept. */
class SaveRideDraftUseCase @Inject constructor(
    private val drafts: RideDraftRepository,
) {
    suspend operator fun invoke(draft: RideDraft, now: Instant = Instant.now()) {
        if (draft.hasContent) drafts.save(draft.copy(updatedAt = now)) else drafts.delete(draft.id)
    }
}

/** Deletes the draft and its photo files. */
class DeleteRideDraftUseCase @Inject constructor(
    private val drafts: RideDraftRepository,
    private val photos: DraftPhotoStore,
) {
    suspend operator fun invoke(id: String) {
        drafts.delete(id)
        photos.deleteAll(id)
    }
}

/**
 * Removes photo folders left behind (e.g. app killed mid-upload). [keepDraftId] is the draft on screen, which may
 * not be saved yet.
 */
class CleanUpDraftPhotosUseCase @Inject constructor(
    private val drafts: RideDraftRepository,
    private val photos: DraftPhotoStore,
) {
    suspend operator fun invoke(keepDraftId: String?) {
        photos.deleteAllExcept(drafts.draftIds() + listOfNotNull(keepDraftId))
    }
}
