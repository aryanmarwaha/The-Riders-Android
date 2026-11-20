package com.theriders.data.mapper.profile

import com.theriders.data.remote.profile.clients.BikeDto
import com.theriders.data.remote.profile.clients.BikeRequestDto
import com.theriders.data.remote.profile.clients.MyProfileDto
import com.theriders.data.remote.profile.clients.NotificationSettingsDto
import com.theriders.data.remote.profile.clients.RiderProfileDto
import com.theriders.data.remote.profile.clients.RiderStatsDto
import com.theriders.data.remote.profile.clients.UsernameCheckDto
import com.theriders.domain.profile.model.Bike
import com.theriders.domain.profile.model.BikeDraft
import com.theriders.domain.profile.model.BikeStyle
import com.theriders.domain.profile.model.BikeType
import com.theriders.domain.profile.model.MyProfile
import com.theriders.domain.profile.model.MyRidesRole
import com.theriders.domain.profile.model.NotificationSettings
import com.theriders.domain.profile.model.RiderProfile
import com.theriders.domain.profile.model.RiderStats
import com.theriders.domain.profile.model.TopCoRider
import com.theriders.domain.profile.model.UsernameCheck
import java.time.Instant
import java.time.format.DateTimeParseException

internal fun MyProfileDto.toDomain() = MyProfile(
    id = id,
    displayName = displayName,
    firstName = firstName,
    lastName = lastName,
    username = username,
    bio = bio,
    homeCity = homeCity,
    email = email,
    phoneNumber = phoneNumber,
    emailVerified = emailVerified,
    phoneVerified = phoneVerified,
    avatarKey = avatarKey,
    avatarUrl = avatarUrl,
    coverKey = coverKey,
    coverUrl = coverUrl,
    memberSince = memberSince.toInstantOrNull(),
)

internal fun MyProfile.toDto() = MyProfileDto(
    id = id,
    email = email,
    phoneNumber = phoneNumber,
    emailVerified = emailVerified,
    phoneVerified = phoneVerified,
    displayName = displayName,
    firstName = firstName,
    lastName = lastName,
    username = username,
    bio = bio,
    homeCity = homeCity,
    avatarKey = avatarKey,
    avatarUrl = avatarUrl,
    coverKey = coverKey,
    coverUrl = coverUrl,
    memberSince = memberSince?.toString(),
)

internal fun RiderProfileDto.toDomain() = RiderProfile(
    id = id,
    displayName = displayName,
    username = username,
    bio = bio,
    homeCity = homeCity,
    avatarUrl = avatarUrl,
    coverUrl = coverUrl,
    verified = verified,
    primaryBike = primaryVehicle?.toDomain(),
    memberSince = memberSince.toInstantOrNull(),
)

/** Unknown types/styles from a newer backend fall back instead of failing the whole response. */
internal fun BikeDto.toDomain(): Bike {
    val bikeType = runCatching { BikeType.valueOf(type) }.getOrDefault(BikeType.MOTORCYCLE)
    return Bike(
        id = id,
        type = bikeType,
        make = make,
        model = model,
        year = year,
        colour = colour,
        style = style?.let { s -> runCatching { BikeStyle.valueOf(s) }.getOrNull() },
        primary = primary,
    )
}

internal fun BikeDraft.toRequest() = BikeRequestDto(
    type = type.name,
    make = make.trim(),
    model = model.trim(),
    year = year,
    colour = colour.trim(),
    style = style?.takeIf { it.type == type }?.name,
    primary = if (primary) true else null,
)

internal fun RiderStatsDto.toDomain() = RiderStats(
    completedRides = completedRides,
    distanceMeters = distanceMeters,
    crewCount = crewCount,
    ridesTogether = ridesTogether,
    upcomingCount = upcomingCount,
    savedCount = savedCount,
    topCoRider = topCoRider?.let { TopCoRider(it.userId, it.displayName, it.ridesTogether) },
)

internal fun UsernameCheckDto.toDomain(): UsernameCheck = when {
    available -> UsernameCheck.AVAILABLE
    reason == "TAKEN" -> UsernameCheck.TAKEN
    reason == "RESERVED" -> UsernameCheck.RESERVED
    else -> UsernameCheck.INVALID
}

internal fun NotificationSettingsDto.toDomain() = NotificationSettings(chatPush, showPreview)

internal fun NotificationSettings.toDto() = NotificationSettingsDto(chatPush, showPreview)

internal fun MyRidesRole.toApi(): String = when (this) {
    MyRidesRole.ALL -> "ALL"
    MyRidesRole.ORGANIZING -> "ORGANIZER"
    MyRidesRole.RIDING -> "RIDER"
}

private fun String?.toInstantOrNull(): Instant? = try {
    this?.let(Instant::parse)
} catch (e: DateTimeParseException) {
    null
}
