package com.theriders.domain.usecase.ridedetails

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.createride.ChatChoice
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideEditForm
import com.theriders.domain.model.ride.RideEditIssue
import com.theriders.domain.model.ride.RideEditSaveResult
import com.theriders.domain.model.ride.RideRouteEdit
import com.theriders.domain.model.ride.RideUpdate
import com.theriders.domain.repository.RemoteOutcome
import com.theriders.domain.repository.RideDetailsRepository
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/** Pure checks for an edited ride; empty = can be saved. The start time is only checked when it changed. */
class ValidateRideEditUseCase @Inject constructor() {

    operator fun invoke(
        original: RideEditForm,
        edited: RideEditForm,
        participantCount: Int,
        now: Instant = Instant.now(),
    ): List<RideEditIssue> = buildList {
        val title = edited.title.trim()
        if (title.length < RideEditForm.TITLE_MIN) add(RideEditIssue.TITLE_TOO_SHORT)
        if (title.length > RideEditForm.TITLE_MAX) add(RideEditIssue.TITLE_TOO_LONG)
        if (edited.description.trim().length > RideEditForm.DESCRIPTION_MAX) add(RideEditIssue.DESCRIPTION_TOO_LONG)

        val startsAt = edited.startsAt
        if (startsAt != original.startsAt &&
            startsAt.isBefore(now.plus(Duration.ofMinutes(RideDraft.MIN_LEAD_MINUTES)))
        ) add(RideEditIssue.START_TOO_SOON)

        val duration = edited.durationMinutes
        if (duration != null && duration !in RideDraft.MIN_DURATION_MINUTES..RideDraft.MAX_DURATION_MINUTES) {
            add(RideEditIssue.DURATION_INVALID)
        }
        val max = edited.maxParticipants
        if (max != null) {
            if (max !in RideDraft.MIN_PARTICIPANTS..RideDraft.MAX_PARTICIPANTS) add(RideEditIssue.GROUP_SIZE_INVALID)
            else if (max < participantCount) add(RideEditIssue.GROUP_BELOW_RIDERS)
        }
    }
}

/**
 * Saves an edit: the new [route] first (if any), then the changed fields (`PATCH`). Nothing changed → the ride is
 * reloaded instead.
 */
class UpdateRideUseCase @Inject constructor(
    private val rides: RideDetailsRepository,
) {
    suspend operator fun invoke(
        rideId: String,
        original: RideEditForm,
        edited: RideEditForm,
        route: RideRouteEdit? = null,
    ): RideEditSaveResult {
        val update = RideUpdate.between(original, edited)
        var routed: RideDetails? = null
        if (route != null) {
            when (val result = rides.replaceRoute(rideId, route)) {
                is DomainResult.Success -> routed = result.data
                is DomainResult.Failure -> return RideEditSaveResult.Failed(result.error)
            }
        }
        if (update.isEmpty) {
            if (routed != null) return RideEditSaveResult.Saved(routed)
            return when (val result = rides.getRide(rideId)) {
                is DomainResult.Success -> RideEditSaveResult.Saved(result.data)
                is DomainResult.Failure -> RideEditSaveResult.Failed(result.error)
            }
        }
        return when (val result = rides.update(rideId, update)) {
            is DomainResult.Success -> RideEditSaveResult.Saved(result.data)
            is DomainResult.Failure ->
                if (routed != null) RideEditSaveResult.RouteOnly(routed, result.error)
                else RideEditSaveResult.Failed(result.error)
        }
    }
}

/** Photos of a published ride (organizer, SCHEDULED): each change is applied right away. */
class RemoveRideImageUseCase @Inject constructor(
    private val rides: RideDetailsRepository,
) {
    suspend operator fun invoke(rideId: String, imageId: String): RemoteOutcome<RideDetails> =
        rides.removeImage(rideId, imageId)
}

/** Moves [imageId] to the front (the cover), keeping the others in order. */
class SetRideCoverUseCase @Inject constructor(
    private val rides: RideDetailsRepository,
) {
    suspend operator fun invoke(
        rideId: String,
        imageIds: List<String>,
        imageId: String
    ): RemoteOutcome<RideDetails> =
        rides.reorderImages(rideId, listOf(imageId) + imageIds.filter { it != imageId })
}

/**
 * Links a crew chat to a ride after publishing (organizer): a new chat named after the ride, or one of their chats.
 * [ChatChoice.None] unlinks the current chat.
 */
class SetRideChatUseCase @Inject constructor(
    private val rides: RideDetailsRepository,
) {
    suspend operator fun invoke(rideId: String, chat: ChatChoice): RemoteOutcome<RideDetails> =
        rides.setChat(rideId, chat)
}
