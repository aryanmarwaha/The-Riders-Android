package com.theriders.domain.model.ride

import java.time.Instant

/**
 * A ride as shown on cards and lists (backend `RideSummaryView`).
 *
 * @param timeZone IANA zone of the meeting point; show [startsAt] in it.
 * @param spotsLeft null = unlimited, 0 = full.
 * @param ridersPreview first JOINED riders (organizer usually first), at most 3.
 * @param isBookmarked always false for guests.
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
)
