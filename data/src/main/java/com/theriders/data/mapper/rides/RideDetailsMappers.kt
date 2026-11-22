package com.theriders.data.mapper.rides

import com.theriders.data.remote.rides.ParticipantDto
import com.theriders.data.remote.rides.RideDto
import com.theriders.data.remote.rides.RideImageDto
import com.theriders.data.remote.rides.RideRouteDto
import com.theriders.data.remote.rides.WaypointDto
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.createride.RideVisibility
import com.theriders.domain.model.ride.Participant
import com.theriders.domain.model.ride.ParticipantRole
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.RideImage
import com.theriders.domain.model.ride.RideRoute
import com.theriders.domain.model.ride.RideStatus
import com.theriders.domain.model.ride.RideWaypoint
import com.theriders.domain.model.ride.Rider
import com.theriders.domain.model.ride.VehicleType
import com.theriders.domain.model.ride.WaypointKind
import java.time.Instant
import java.time.ZoneId

internal fun RideDto.toDomain(): RideDetails = RideDetails(
    id = id,
    title = title,
    description = description?.takeIf { it.isNotBlank() },
    status = enumOr(status, RideStatus.UNKNOWN),
    vehicleType = enumOr(vehicleType, VehicleType.UNKNOWN),
    difficulty = enumOrNullOf<RideDifficulty>(difficulty),
    visibility = enumOr(visibility, RideVisibility.PUBLIC),
    joinPolicy = enumOr(joinPolicy, JoinPolicy.OPEN),
    startsAt = Instant.parse(startsAt),
    timeZone = timeZone ?: ZoneId.systemDefault().id,
    estimatedDurationMinutes = estimatedDurationMinutes,
    startedAt = startedAt?.let(Instant::parse),
    organizer = Rider(userId = organizerId.orEmpty(), displayName = organizerDisplayName),
    maxParticipants = maxParticipants,
    participantCount = participantCount,
    spotsLeft = spotsLeft,
    ridersPreview = ridersPreview.map { Rider(it.userId, it.displayName) },
    isBookmarked = isBookmarked,
    route = route?.toDomain(),
    images = images.sortedBy { it.position }.map { it.toDomain() },
    conversationId = conversationId,
    myRole = enumOrNullOf<ParticipantRole>(myParticipation?.role),
    myStatus = enumOrNullOf<ParticipationStatus>(myParticipation?.status),
)

internal fun ParticipantDto.toDomain(): Participant = Participant(
    userId = userId,
    displayName = displayName,
    role = enumOr(role, ParticipantRole.RIDER),
    status = enumOr(status, ParticipationStatus.JOINED),
    requestedAt = requestedAt?.let(Instant::parse),
)

private fun RideRouteDto.toDomain() = RideRoute(
    encodedPolyline = encodedPolyline,
    distanceMeters = distanceMeters,
    durationSeconds = durationSeconds,
    waypoints = waypoints.sortedBy { it.position }.mapNotNull { it.toDomain() },
)

private fun WaypointDto.toDomain(): RideWaypoint? {
    val kind = enumOrNullOf<WaypointKind>(kind) ?: return null
    return RideWaypoint(kind = kind, lat = lat, lng = lng, name = name?.takeIf { it.isNotBlank() })
}

private fun RideImageDto.toDomain() =
    RideImage(mediaKey = mediaKey, url = url, width = width, height = height, id = id)

private inline fun <reified E : Enum<E>> enumOrNullOf(value: String?): E? =
    value?.let { name -> enumValues<E>().firstOrNull { it.name == name } }

private inline fun <reified E : Enum<E>> enumOr(value: String?, fallback: E): E =
    enumOrNullOf<E>(value) ?: fallback
