package com.theriders.data.remote.dto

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
