package com.theriders.data.remote.rides

import kotlinx.serialization.Serializable

/** Backend `CursorPage<T>`. */
@Serializable
data class PageDto<T>(
    val items: List<T> = emptyList(),
    val nextCursor: String? = null,
)

/** Backend `RideSummaryView`. Enums stay strings here and are mapped leniently. */
@Serializable
data class RideSummaryDto(
    val id: String,
    val title: String,
    val status: String? = null,
    val vehicleType: String? = null,
    val difficulty: String? = null,
    val startsAt: String,
    val timeZone: String? = null,
    val startName: String? = null,
    val endName: String? = null,
    val distanceMeters: Int? = null,
    val durationMinutes: Int? = null,
    val coverImage: CoverImageDto? = null,
    val organizer: RiderDto? = null,
    val participantCount: Int = 0,
    val maxParticipants: Int? = null,
    val spotsLeft: Int? = null,
    val ridersPreview: List<RiderDto> = emptyList(),
    val isBookmarked: Boolean = false,
    val myParticipationStatus: String? = null,
    val distanceKm: Double? = null,
    val startedAt: String? = null,
    val conversationId: String? = null,
)

/** `GET /rides/count`. */
@Serializable
data class RideCountDto(
    val count: Int = 0,
    val capped: Boolean = false,
)

@Serializable
data class CoverImageDto(
    val mediaKey: String,
    val url: String? = null,
    val width: Int? = null,
    val height: Int? = null,
)

@Serializable
data class RiderDto(
    val userId: String,
    val displayName: String? = null,
)

/** Backend `RideView` (one ride, full detail). Enums stay strings and are mapped leniently. */
@Serializable
data class RideDto(
    val id: String,
    val organizerId: String? = null,
    val organizerDisplayName: String? = null,
    val title: String,
    val description: String? = null,
    val vehicleType: String? = null,
    val difficulty: String? = null,
    val visibility: String? = null,
    val joinPolicy: String? = null,
    val status: String? = null,
    val startsAt: String,
    val timeZone: String? = null,
    val estimatedDurationMinutes: Int? = null,
    val startedAt: String? = null,
    val maxParticipants: Int? = null,
    val participantCount: Int = 0,
    val spotsLeft: Int? = null,
    val ridersPreview: List<RiderDto> = emptyList(),
    val isBookmarked: Boolean = false,
    val route: RideRouteDto? = null,
    val images: List<RideImageDto> = emptyList(),
    val conversationId: String? = null,
    val myParticipation: MyParticipationDto? = null,
)

@Serializable
data class RideRouteDto(
    val encodedPolyline: String = "",
    val distanceMeters: Int? = null,
    val durationSeconds: Int? = null,
    val waypoints: List<WaypointDto> = emptyList(),
)

@Serializable
data class WaypointDto(
    val position: Int = 0,
    val kind: String? = null,
    val lat: Double,
    val lng: Double,
    val name: String? = null,
)

@Serializable
data class RideImageDto(
    val id: String? = null,
    val mediaKey: String,
    val url: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val position: Int = 0,
)

@Serializable
data class MyParticipationDto(
    val role: String? = null,
    val status: String? = null,
)

/** Backend `ParticipantView`. */
@Serializable
data class ParticipantDto(
    val userId: String,
    val displayName: String? = null,
    val role: String? = null,
    val status: String? = null,
    val requestedAt: String? = null,
)
