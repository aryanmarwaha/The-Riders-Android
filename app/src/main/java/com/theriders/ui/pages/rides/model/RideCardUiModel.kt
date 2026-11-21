package com.theriders.ui.pages.rides.model

/** Display-ready ride card. Everything is already formatted; the composable only lays it out. */
data class RideCardUiModel(
    val id: String,
    val title: String,
    /** e.g. "FRI, OCT 18 · 8:30 PM" in the ride's own time zone. */
    val dateLine: String,
    /** "Ocean Beach → Pacifica", or just one end, or null. */
    val routeLine: String?,
    val distanceText: String?,
    val durationText: String?,
    val paceText: String?,
    /** "12 SPOTS LEFT" / "FULL"; null when unlimited. */
    val spotsText: String?,
    val isFull: Boolean,
    val coverMediaKey: String?,
    val coverUrl: String?,
    val isBookmarked: Boolean,
    val isBookmarkPending: Boolean,
    val avatars: List<AvatarUiModel>,
    /** Riders not shown in [avatars] ("+8"); 0 = no bubble. */
    val extraRiders: Int,
    /** "Jordan + 10 riders". */
    val ridersText: String?,
    /** The viewer's own part in the ride; only set on "your rides" lists (Rides tab). */
    val myStatus: MyRideStatus? = null,
)

/** Shown as a small pill on the viewer's own rides. */
enum class MyRideStatus { ORGANIZING, JOINED, REQUESTED }

/** A rider bubble: initials on a colour picked deterministically from the user id. */
data class AvatarUiModel(
    val userId: String,
    val initials: String,
    val colorIndex: Int,
)
