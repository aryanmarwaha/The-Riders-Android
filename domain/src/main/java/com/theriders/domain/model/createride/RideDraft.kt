package com.theriders.domain.model.createride

import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.VehicleType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

enum class RideVisibility { PUBLIC, PRIVATE }

enum class JoinPolicy { OPEN, APPROVAL_REQUIRED }

/** What happens with a crew chat when the ride is published. */
sealed interface ChatChoice {
    /** A new group chat named after the ride, the organizer as owner. */
    data object CreateNew : ChatChoice

    /** An existing group chat the organizer owns or admins. */
    data class Attach(val conversationId: String, val title: String) : ChatChoice

    data object None : ChatChoice
}

/** A photo already copied (and compressed) into app storage, so the draft survives the picker's URI going away. */
data class DraftPhoto(
    val localPath: String,
    val width: Int,
    val height: Int,
)

/**
 * A ride being created. Saved locally (Room) after every change; [id] doubles as the backend `Idempotency-Key`.
 *
 * @param stops in riding order, between [start] and [end].
 * @param route null until computed for the current waypoints.
 * @param photos first one is the cover.
 * @param date / [time] are wall-clock values in [timeZone] (the device's zone when the draft was created).
 * @param maxParticipants null = no limit.
 */
data class RideDraft(
    val id: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val start: Place? = null,
    val stops: List<Place> = emptyList(),
    val end: Place? = null,
    val route: ComputedRoute? = null,
    val photos: List<DraftPhoto> = emptyList(),
    val title: String = "",
    val description: String = "",
    val vehicleType: VehicleType = VehicleType.MOTORCYCLE,
    val difficulty: RideDifficulty = RideDifficulty.EASY,
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val timeZone: String,
    val estimatedDurationMinutes: Int? = null,
    val maxParticipants: Int? = DEFAULT_MAX_PARTICIPANTS,
    val visibility: RideVisibility = RideVisibility.PUBLIC,
    val joinPolicy: JoinPolicy = JoinPolicy.OPEN,
    val chat: ChatChoice = ChatChoice.CreateNew,
) {
    /** START, STOPs, END — only the ones that are set. */
    val waypoints: List<Place> get() = listOfNotNull(start) + stops + listOfNotNull(end)

    /** The meet-up moment, or null until both [date] and [time] are set. */
    val startsAt: Instant?
        get() {
            val d = date ?: return null
            val t = time ?: return null
            return ZonedDateTime.of(d, t, ZoneId.of(timeZone)).toInstant()
        }

    /** What the user picked, else the route's riding time rounded up to 15 minutes. */
    val effectiveDurationMinutes: Int?
        get() = estimatedDurationMinutes
            ?: route?.let { suggestedDurationMinutes(it.durationSeconds) }

    /** True once the user has entered anything worth keeping. */
    val hasContent: Boolean
        get() = start != null || end != null || stops.isNotEmpty() || photos.isNotEmpty() ||
                title.isNotBlank() || description.isNotBlank() || date != null || time != null

    companion object {
        const val MAX_STOPS = 23
        const val MAX_PHOTOS = 10
        const val TITLE_MIN = 3
        const val TITLE_MAX = 100
        const val DESCRIPTION_MAX = 2000
        const val MIN_PARTICIPANTS = 2
        const val MAX_PARTICIPANTS = 500
        const val DEFAULT_MAX_PARTICIPANTS = 12
        const val MIN_DURATION_MINUTES = 15
        const val MAX_DURATION_MINUTES = 10_080
        const val MIN_LEAD_MINUTES = 15L

        fun suggestedDurationMinutes(routeSeconds: Int): Int {
            val minutes = (routeSeconds + 59) / 60
            val rounded = ((minutes + 14) / 15) * 15
            return rounded.coerceIn(MIN_DURATION_MINUTES, MAX_DURATION_MINUTES)
        }
    }
}

/** A row in the "continue a draft" picker. */
data class RideDraftSummary(
    val id: String,
    val title: String,
    val startName: String?,
    val endName: String?,
    val updatedAt: Instant,
)
