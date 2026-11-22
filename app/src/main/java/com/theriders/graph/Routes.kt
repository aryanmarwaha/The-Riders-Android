package com.theriders.graph

import kotlinx.serialization.Serializable

@Serializable
sealed interface Routes {
    @Serializable
    data object BottomNav : Routes

    /** Whole login flow (identifier → OTP / password) lives behind this single destination. */
    @Serializable
    data object Login : Routes

    /** Full-screen create-ride flow. [draftId] resumes a saved draft; null starts fresh (saved drafts are offered). */
    @Serializable
    data class CreateRide(val draftId: String? = null) : Routes

    /** One ride: riders join / leave here, the organizer manages it. */
    @Serializable
    data class RideDetails(val rideId: String) : Routes

    /** Organizer: edit a scheduled ride's details, schedule and joining settings. */
    @Serializable
    data class EditRide(val rideId: String) : Routes

    /** One chat conversation (inbox row, ride details "Open", notification tap). */
    @Serializable
    data class ChatThread(val conversationId: String) : Routes

    /** Chat info & members. */
    @Serializable
    data class ChatInfo(val conversationId: String) : Routes

    /** Add riders to a chat (owner / admin). */
    @Serializable
    data class ChatAddMembers(val conversationId: String) : Routes

    // ---------------------------------------------------------------- profile / my account

    @Serializable
    data object EditProfile : Routes

    @Serializable
    data object Garage : Routes

    /** Add ([bikeId] null) or edit a bike. */
    @Serializable
    data class GarageBike(val bikeId: String? = null) : Routes

    /** [tab] is a `MyRidesTab` name: UPCOMING, PAST or SAVED. */
    @Serializable
    data class MyRides(val tab: String = "UPCOMING") : Routes

    /** App feedback: rating, bug report / suggestion, developer contact. Opens login first for guests. */
    @Serializable
    data object Feedback : Routes

    /** Hidden developer options (auth / FCM tokens, build info); reached from Settings once available. */
    @Serializable
    data object DeveloperOptions : Routes

    /** Ride search ("Explore routes"), opened from the Rides tab on top of the bottom nav. */
    @Serializable
    data object ExploreRides : Routes

    @Serializable
    data object Settings : Routes

    @Serializable
    data object NotificationSettings : Routes

    /** In-app notifications (the bell). */
    @Serializable
    data object Notifications : Routes

    /** Another rider's public profile (ride details, chat members, add-members rows). */
    @Serializable
    data class RiderProfile(val userId: String) : Routes
}

/** Set on the BottomNav entry's SavedStateHandle after a ride was published, so the Rides tab reloads its feed. */
const val RIDE_CREATED_RESULT_KEY = "rideCreated"


/** Set on the RideDetails entry's SavedStateHandle after the edit screen saved, so the details reload. */
const val RIDE_EDITED_RESULT_KEY = "rideEdited"
