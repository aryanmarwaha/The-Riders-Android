package com.theriders.domain.usecase.createride

import com.theriders.domain.model.createride.CreateRideStep
import com.theriders.domain.model.createride.DraftIssue
import com.theriders.domain.model.createride.RideDraft
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/** Pure checks that mirror the backend's rules. Returns issues in step order; empty = ready to publish. */
class ValidateRideDraftUseCase @Inject constructor() {

    operator fun invoke(draft: RideDraft, now: Instant = Instant.now()): List<DraftIssue> =
        buildList {
            if (draft.start == null) add(DraftIssue.START_MISSING)
            if (draft.end == null) add(DraftIssue.END_MISSING)
            if (draft.start != null && draft.end != null && draft.route == null) add(DraftIssue.ROUTE_MISSING)

            val title = draft.title.trim()
            if (title.length < RideDraft.TITLE_MIN) add(DraftIssue.TITLE_TOO_SHORT)
            if (title.length > RideDraft.TITLE_MAX) add(DraftIssue.TITLE_TOO_LONG)
            if (draft.description.trim().length > RideDraft.DESCRIPTION_MAX) add(DraftIssue.DESCRIPTION_TOO_LONG)

            if (draft.date == null) add(DraftIssue.DATE_MISSING)
            if (draft.time == null) add(DraftIssue.TIME_MISSING)
            val startsAt = draft.startsAt
            if (startsAt != null && startsAt.isBefore(now.plus(Duration.ofMinutes(RideDraft.MIN_LEAD_MINUTES)))) {
                add(DraftIssue.START_TOO_SOON)
            }
            val duration = draft.estimatedDurationMinutes
            if (duration != null && duration !in RideDraft.MIN_DURATION_MINUTES..RideDraft.MAX_DURATION_MINUTES) {
                add(DraftIssue.DURATION_INVALID)
            }
            val max = draft.maxParticipants
            if (max != null && max !in RideDraft.MIN_PARTICIPANTS..RideDraft.MAX_PARTICIPANTS) {
                add(DraftIssue.GROUP_SIZE_INVALID)
            }
        }

    fun forStep(
        draft: RideDraft,
        step: CreateRideStep,
        now: Instant = Instant.now()
    ): List<DraftIssue> =
        invoke(draft, now).filter { it.step == step }
}
