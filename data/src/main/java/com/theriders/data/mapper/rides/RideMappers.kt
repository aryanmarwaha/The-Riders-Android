package com.theriders.data.mapper.rides

import com.theriders.data.remote.rides.CoverImageDto
import com.theriders.data.remote.rides.PageDto
import com.theriders.data.remote.rides.RideSummaryDto
import com.theriders.data.remote.rides.RiderDto
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.RideImage
import com.theriders.domain.model.ride.RideStatus
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.model.ride.Rider
import com.theriders.domain.model.ride.VehicleType
import java.time.Instant
import java.time.ZoneId

internal fun <T, R> PageDto<T>.toDomain(transform: (T) -> R): Page<R> =
    Page(items = items.map(transform), nextCursor = nextCursor)

internal fun RideSummaryDto.toDomain(): RideSummary = RideSummary(
    id = id,
    title = title,
    status = enumOrNull<RideStatus>(status) ?: RideStatus.UNKNOWN,
    vehicleType = enumOrNull<VehicleType>(vehicleType) ?: VehicleType.UNKNOWN,
    difficulty = enumOrNull<RideDifficulty>(difficulty),
    startsAt = Instant.parse(startsAt),
    timeZone = timeZone ?: ZoneId.systemDefault().id,
    startName = startName,
    endName = endName,
    distanceMeters = distanceMeters,
    durationMinutes = durationMinutes,
    coverImage = coverImage?.toDomain(),
    organizer = organizer?.toDomain() ?: Rider(userId = "", displayName = null),
    participantCount = participantCount,
    maxParticipants = maxParticipants,
    spotsLeft = spotsLeft,
    ridersPreview = ridersPreview.map { it.toDomain() },
    isBookmarked = isBookmarked,
    myParticipationStatus = enumOrNull<ParticipationStatus>(myParticipationStatus),
    distanceKm = distanceKm,
    startedAt = startedAt?.let { runCatching { Instant.parse(it) }.getOrNull() },
    conversationId = conversationId,
)

private fun CoverImageDto.toDomain() =
    RideImage(mediaKey = mediaKey, url = url, width = width, height = height)

private fun RiderDto.toDomain() = Rider(userId = userId, displayName = displayName)

/** Unknown values (a newer backend) map to null instead of crashing the whole page. */
private inline fun <reified E : Enum<E>> enumOrNull(value: String?): E? =
    value?.let { name -> enumValues<E>().firstOrNull { it.name == name } }
