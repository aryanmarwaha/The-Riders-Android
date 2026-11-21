package com.theriders.domain.model.ride

import java.time.Instant

/**
 * A ride as shown on cards and lists (backend `RideSummaryView`).
 *
 * @param timeZone IANA zone of the meeting point; show [startsAt] in it.
 * @param spotsLeft null = unlimited, 0 = full.
 * @param ridersPreview first JOINED riders (organizer usually first), at most 3.
 * @param isBookmarked always false for guests.
 * @param distanceKm from the search's "near" point, else null.
 * @param startedAt when the organizer started it (ongoing / completed rides), else null.
 * @param conversationId the ride's crew chat; only filled when the viewer has joined or organizes the ride.
 */
data class RideSummary(
    val id: String,
    val title: String,
    val status: RideStatus,
    val vehicleType: VehicleType,
    val difficulty: RideDifficulty?,
    val startsAt: Instant,
    val timeZone: String,
    val startName: String?,
    val endName: String?,
    val distanceMeters: Int?,
    val durationMinutes: Int?,
    val coverImage: RideImage?,
    val organizer: Rider,
    val participantCount: Int,
    val maxParticipants: Int?,
    val spotsLeft: Int?,
    val ridersPreview: List<Rider>,
    val isBookmarked: Boolean,
    val myParticipationStatus: ParticipationStatus?,
    val distanceKm: Double? = null,
    val startedAt: Instant? = null,
    val conversationId: String? = null,
)
