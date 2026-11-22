package com.theriders.domain.model.ride

import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideVisibility
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The editable fields of a scheduled ride (organizer). Route and photos are not part of it.
 *
 * @param date / [time] are wall-clock values in [timeZone] (the ride's own zone, not the phone's).
 * @param durationMinutes null = not set.
 * @param maxParticipants null = no limit.
 */
data class RideEditForm(
    val title: String,
    val description: String,
    val vehicleType: VehicleType,
    val difficulty: RideDifficulty?,
    val date: LocalDate,
    val time: LocalTime,
    val timeZone: String,
    val durationMinutes: Int?,
    val maxParticipants: Int?,
    val visibility: RideVisibility,
    val joinPolicy: JoinPolicy,
) {
    val startsAt: Instant get() = ZonedDateTime.of(date, time, zone(timeZone)).toInstant()

    companion object {
        fun from(ride: RideDetails): RideEditForm {
            val local = ride.startsAt.atZone(zone(ride.timeZone))
            return RideEditForm(
                title = ride.title,
                description = ride.description.orEmpty(),
                vehicleType = ride.vehicleType,
                difficulty = ride.difficulty,
                date = local.toLocalDate(),
                time = local.toLocalTime().withSecond(0).withNano(0),
                timeZone = ride.timeZone,
                durationMinutes = ride.estimatedDurationMinutes,
                maxParticipants = ride.maxParticipants,
                visibility = ride.visibility,
                joinPolicy = ride.joinPolicy,
            )
        }

        /** Falls back to UTC for a zone id this device doesn't know. */
        private fun zone(id: String): ZoneId =
            runCatching { ZoneId.of(id) }.getOrDefault(ZoneId.of("UTC"))

        const val TITLE_MIN = RideDraft.TITLE_MIN
        const val TITLE_MAX = RideDraft.TITLE_MAX
        const val DESCRIPTION_MAX = RideDraft.DESCRIPTION_MAX
    }
}

/** Why the edit can't be saved yet. Mirrors the backend's `PATCH /rides/{id}` rules. */
enum class RideEditIssue {
    TITLE_TOO_SHORT,
    TITLE_TOO_LONG,
    DESCRIPTION_TOO_LONG,
    START_TOO_SOON,
    DURATION_INVALID,
    GROUP_SIZE_INVALID,

    /** The limit is below the riders already going. */
    GROUP_BELOW_RIDERS,
}

/**
 * `PATCH /rides/{id}` body: only the changed fields are set (null = unchanged).
 *
 * @param description an empty string clears it.
 * @param maxParticipants 0 removes the limit.
 */
data class RideUpdate(
    val title: String? = null,
    val description: String? = null,
    val vehicleType: VehicleType? = null,
    val difficulty: RideDifficulty? = null,
    val visibility: RideVisibility? = null,
    val joinPolicy: JoinPolicy? = null,
    val startsAt: Instant? = null,
    val timeZone: String? = null,
    val estimatedDurationMinutes: Int? = null,
    val maxParticipants: Int? = null,
) {
    val isEmpty: Boolean get() = this == RideUpdate()

    companion object {
        /** What changed from [original] to [edited]. Text is trimmed first. */
        fun between(original: RideEditForm, edited: RideEditForm): RideUpdate {
            val title = edited.title.trim()
            val description = edited.description.trim()
            val startsAt = edited.startsAt
            return RideUpdate(
                title = title.takeIf { it != original.title.trim() },
                description = description.takeIf { it != original.description.trim() },
                vehicleType = edited.vehicleType.takeIf { it != original.vehicleType && it != VehicleType.UNKNOWN },
                difficulty = edited.difficulty.takeIf { it != original.difficulty },
                visibility = edited.visibility.takeIf { it != original.visibility },
                joinPolicy = edited.joinPolicy.takeIf { it != original.joinPolicy },
                startsAt = startsAt.takeIf { it != original.startsAt },
                estimatedDurationMinutes = edited.durationMinutes.takeIf { it != original.durationMinutes },
                maxParticipants = if (edited.maxParticipants == original.maxParticipants) null
                else edited.maxParticipants ?: 0,
            )
        }
    }
}

/** A replacement route for a published ride (`PUT /rides/{id}/route`). */
data class RideRouteEdit(
    val start: Place,
    val stops: List<Place>,
    val end: Place,
    val route: ComputedRoute,
) {
    val waypoints: List<Place> get() = listOf(start) + stops + end
}

/** The ride's current route as editable places; null when it has no usable route. */
fun RideDetails.toRouteEdit(): RideRouteEdit? {
    val route = route ?: return null
    fun RideWaypoint.toPlace() =
        Place(placeId = null, name = name.orEmpty(), address = null, location = GeoPoint(lat, lng))

    val start = route.start ?: return null
    val end = route.end ?: return null
    return RideRouteEdit(
        start = start.toPlace(),
        stops = route.waypoints.filter { it.kind == WaypointKind.STOP }.map { it.toPlace() },
        end = end.toPlace(),
        route = ComputedRoute(
            encodedPolyline = route.encodedPolyline,
            distanceMeters = route.distanceMeters ?: 0,
            durationSeconds = route.durationSeconds ?: 0,
        ),
    )
}

/** Straight-line distance in metres (haversine). */
fun GeoPoint.metersTo(other: GeoPoint): Double {
    val r = 6_371_000.0
    val dLat = Math.toRadians(other.lat - lat)
    val dLng = Math.toRadians(other.lng - lng)
    val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(other.lat)) *
            Math.sin(dLng / 2) * Math.sin(dLng / 2)
    return 2 * r * Math.asin(Math.sqrt(a))
}

/** How a save went: the route is sent first, then the other fields. */
sealed interface RideEditSaveResult {
    data class Saved(val ride: RideDetails) : RideEditSaveResult

    /** The route was saved but the other fields weren't. */
    data class RouteOnly(
        val ride: RideDetails,
        val error: com.theriders.domain.model.common.RemoteError
    ) :
        RideEditSaveResult

    data class Failed(val error: com.theriders.domain.model.common.RemoteError) : RideEditSaveResult
}

/** Meet-up moved by more than this → riders going are warned about it. */
const val MEET_UP_MOVED_METERS = 100.0
