package com.theriders.data.remote.profile.clients

import kotlinx.serialization.Serializable

/** Backend `GET /users/me`. */
@Serializable
data class MyProfileDto(
    val id: String,
    val email: String? = null,
    val phoneNumber: String? = null,
    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false,
    val displayName: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val username: String? = null,
    val bio: String? = null,
    val homeCity: String? = null,
    val avatarKey: String? = null,
    val avatarUrl: String? = null,
    val coverKey: String? = null,
    val coverUrl: String? = null,
    val memberSince: String? = null,
)

/** Null fields are omitted (the Json instance has explicitNulls = false) = unchanged. */
@Serializable
data class UpdateProfileRequestDto(
    val displayName: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val username: String? = null,
    val bio: String? = null,
    val homeCity: String? = null,
    val avatarKey: String? = null,
    val coverKey: String? = null,
)

@Serializable
data class UsernameCheckDto(val available: Boolean, val reason: String? = null)

@Serializable
data class ProfileUploadUrlRequestDto(val contentType: String, val sizeBytes: Long)

@Serializable
data class ProfileUploadTicketDto(
    val mediaKey: String,
    val uploadUrl: String,
    val method: String? = null,
    val headers: Map<String, String> = emptyMap(),
)

@Serializable
data class RiderProfileDto(
    val id: String,
    val displayName: String? = null,
    val username: String? = null,
    val bio: String? = null,
    val homeCity: String? = null,
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val verified: Boolean = false,
    val primaryVehicle: BikeDto? = null,
    val memberSince: String? = null,
)

@Serializable
data class BikeDto(
    val id: String,
    val type: String,
    val make: String,
    val model: String,
    val year: Int? = null,
    val colour: String? = null,
    val style: String? = null,
    val primary: Boolean = false,
)

@Serializable
data class BikeRequestDto(
    val type: String,
    val make: String,
    val model: String,
    val year: Int? = null,
    val colour: String,
    val style: String? = null,
    val primary: Boolean? = null,
)

@Serializable
data class TopCoRiderDto(
    val userId: String,
    val displayName: String? = null,
    val ridesTogether: Long = 0
)

@Serializable
data class RiderStatsDto(
    val completedRides: Long = 0,
    val distanceMeters: Long = 0,
    val crewCount: Long = 0,
    val ridesTogether: Long? = null,
    val upcomingCount: Long? = null,
    val savedCount: Long? = null,
    val topCoRider: TopCoRiderDto? = null,
)

@Serializable
data class NotificationSettingsDto(val chatPush: Boolean = true, val showPreview: Boolean = true)

@Serializable
data class PasswordStatusDto(val isPasswordSet: Boolean = false)

@Serializable
data class SetPasswordRequestDto(val currentPassword: String? = null, val newPassword: String)
