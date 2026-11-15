package com.theriders.domain.model.ride

import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.createride.RideVisibility
import java.time.Duration
import java.time.Instant

enum class ParticipantRole { ORGANIZER, RIDER }

enum class WaypointKind { START, STOP, END }

data class RideWaypoint(
    val kind: WaypointKind,
    val lat: Double,
    val lng: Double,
    val name: String?,
)

/** @param encodedPolyline Google encoded polyline, precision 5. */
data class RideRoute(
    val encodedPolyline: String,
    val distanceMeters: Int?,
    val durationSeconds: Int?,
    val waypoints: List<RideWaypoint>,
) {
    val start: RideWaypoint? get() = waypoints.firstOrNull { it.kind == WaypointKind.START }
    val end: RideWaypoint? get() = waypoints.lastOrNull { it.kind == WaypointKind.END }
}

/**
 * The full ride (backend `RideView`) as seen by the current viewer.
 *
 * @param conversationId only set for the organizer and JOINED riders.
 * @param myRole / [myStatus] the viewer's own participation; null for guests and riders who never joined.
 */
data class RideDetails(
    val id: String,
    val title: String,
    val description: String?,
    val status: RideStatus,
    val vehicleType: VehicleType,
    val difficulty: RideDifficulty?,
    val visibility: RideVisibility,
    val joinPolicy: JoinPolicy,
    val startsAt: Instant,
    val timeZone: String,
    val estimatedDurationMinutes: Int?,
    val startedAt: Instant?,
    val organizer: Rider,
    val maxParticipants: Int?,
    val participantCount: Int,
    val spotsLeft: Int?,
    val ridersPreview: List<Rider>,
    val isBookmarked: Boolean,
    val route: RideRoute?,
    val images: List<RideImage>,
    val conversationId: String?,
    val myRole: ParticipantRole?,
    val myStatus: ParticipationStatus?,
) {
    val isOrganizer: Boolean get() = myRole == ParticipantRole.ORGANIZER
    val isFull: Boolean get() = spotsLeft != null && spotsLeft <= 0

    /** The backend lets the organizer start a ride from [START_WINDOW] before the meet-up. */
    fun canStartAt(now: Instant): Boolean =
        status == RideStatus.SCHEDULED && !now.isBefore(startsAt.minus(START_WINDOW))

    companion object {
        val START_WINDOW: Duration = Duration.ofMinutes(60)
    }
}

/** A rider in the participants / join-requests lists (backend `ParticipantView`). */
data class Participant(
    val userId: String,
    val displayName: String?,
    val role: ParticipantRole,
    val status: ParticipationStatus,
    val requestedAt: Instant?,
)
