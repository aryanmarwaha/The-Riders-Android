package com.theriders.domain.profile.model

import java.time.Instant

/**
 * The signed-in rider's own profile (`GET /users/me`). Also kept as a local snapshot so Home, Profile and Settings
 * show it instantly and offline. Photo URLs are short-lived; cache images by [avatarKey] / [coverKey].
 */
data class MyProfile(
    val id: String,
    val displayName: String?,
    val firstName: String?,
    val lastName: String?,
    val username: String?,
    val bio: String?,
    val homeCity: String?,
    val email: String?,
    val phoneNumber: String?,
    val emailVerified: Boolean,
    val phoneVerified: Boolean,
    val avatarKey: String?,
    val avatarUrl: String?,
    val coverKey: String?,
    val coverUrl: String?,
    val memberSince: Instant?,
) {
    /** Email or phone verified (both come from login). Shown as "Verified rider", not as an ID check. */
    val verified: Boolean get() = emailVerified || phoneVerified
}

/** Another rider's public profile (`GET /users/{id}`): never email or phone. */
data class RiderProfile(
    val id: String,
    val displayName: String?,
    val username: String?,
    val bio: String?,
    val homeCity: String?,
    val avatarUrl: String?,
    val coverUrl: String?,
    val verified: Boolean,
    val primaryBike: Bike?,
    val memberSince: Instant?,
)

/**
 * Profile numbers (`GET /rides/stats`). Only completed rides count.
 *
 * @param crewCount different riders who finished at least one ride with this rider.
 * @param ridesTogether only for someone else's stats: completed rides you both rode.
 * @param upcomingCount / [savedCount] / [topCoRider] only on your own stats.
 */
data class RiderStats(
    val completedRides: Long,
    val distanceMeters: Long,
    val crewCount: Long,
    val ridesTogether: Long? = null,
    val upcomingCount: Long? = null,
    val savedCount: Long? = null,
    val topCoRider: TopCoRider? = null,
) {
    companion object {
        val EMPTY = RiderStats(0, 0, 0)
    }
}

data class TopCoRider(val userId: String, val displayName: String?, val ridesTogether: Long)

enum class BikeType { MOTORCYCLE, BICYCLE }

/** Riding style; each belongs to one [BikeType]. */
enum class BikeStyle(val type: BikeType) {
    STREET(BikeType.MOTORCYCLE),
    SPORT(BikeType.MOTORCYCLE),
    TOURING(BikeType.MOTORCYCLE),
    ADVENTURE(BikeType.MOTORCYCLE),
    CRUISER(BikeType.MOTORCYCLE),
    OFF_ROAD(BikeType.MOTORCYCLE),
    ROAD(BikeType.BICYCLE),
    GRAVEL(BikeType.BICYCLE),
    MOUNTAIN(BikeType.BICYCLE),
    CITY(BikeType.BICYCLE),
    E_BIKE(BikeType.BICYCLE);

    companion object {
        fun of(type: BikeType): List<BikeStyle> = entries.filter { it.type == type }
    }
}

/** A bike in the garage. Exactly one is [primary] when the garage isn't empty. */
data class Bike(
    val id: String,
    val type: BikeType,
    val make: String,
    val model: String,
    val year: Int?,
    val colour: String?,
    val style: BikeStyle?,
    val primary: Boolean,
) {
    val name: String get() = "$make $model".trim()
}

/** Add or edit a bike. On edit, an empty [colour] clears it. */
data class BikeDraft(
    val type: BikeType,
    val make: String,
    val model: String,
    val year: Int?,
    val colour: String,
    val style: BikeStyle?,
    val primary: Boolean,
)

/**
 * Edit profile. Null = unchanged; for [username], [bio], [homeCity] an empty string clears.
 * [newAvatarUri] / [newCoverUri] are content URIs from the photo picker (resized and uploaded on save).
 */
data class ProfileEdit(
    val displayName: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val username: String? = null,
    val bio: String? = null,
    val homeCity: String? = null,
    val newAvatarUri: String? = null,
    val newCoverUri: String? = null,
    val removeAvatar: Boolean = false,
    val removeCover: Boolean = false,
)

/** As-you-type username check. */
enum class UsernameCheck { AVAILABLE, INVALID, RESERVED, TAKEN }

/** `chatPush`: push for chat messages. `showPreview`: show the message text (off = "New message"). */
data class NotificationSettings(val chatPush: Boolean = true, val showPreview: Boolean = true)

enum class MyRidesTab { UPCOMING, PAST, SAVED }

enum class MyRidesRole { ALL, ORGANIZING, RIDING }
