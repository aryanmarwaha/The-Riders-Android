package com.theriders.ui.pages.rideDetails.mapper

import android.content.res.Resources
import android.net.Uri
import android.text.format.DateUtils
import com.theriders.R
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.RideStatus
import com.theriders.domain.model.ride.RideWaypoint
import com.theriders.domain.model.ride.VehicleType
import com.theriders.domain.model.ride.WaypointKind
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.pages.rideDetails.contract.RideAction
import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formatting for the ride details screen. Pure functions of their inputs. */
object RideDetailsUiMapper {

    fun zone(ride: RideDetails): ZoneId = try {
        ZoneId.of(ride.timeZone)
    } catch (e: DateTimeException) {
        ZoneId.systemDefault()
    }

    private fun local(ride: RideDetails): ZonedDateTime = ride.startsAt.atZone(zone(ride))

    /** "SUN, NOV 16 · 5:30 AM IST" in the ride's own zone. */
    fun dateLine(ride: RideDetails, locale: Locale): String =
        DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a z", locale).format(local(ride))
            .uppercase(locale)

    /** "5:30 AM IST". */
    fun meetTime(ride: RideDetails, locale: Locale): String =
        DateTimeFormatter.ofPattern("h:mm a z", locale).format(local(ride))

    /** "in 2 days" / "in 25 minutes" relative to [now]. */
    fun relative(instant: Instant, now: Instant): String =
        DateUtils.getRelativeTimeSpanString(
            instant.toEpochMilli(),
            now.toEpochMilli(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()

    fun waypointName(waypoint: RideWaypoint?, resources: Resources): String =
        waypoint?.name ?: resources.getString(R.string.ride_details_wp_unnamed)

    fun routeLine(ride: RideDetails, resources: Resources): String? {
        val route = ride.route ?: return null
        return resources.getString(
            R.string.ride_route,
            waypointName(route.start, resources),
            waypointName(route.end, resources)
        )
    }

    fun distance(ride: RideDetails, resources: Resources): String =
        ride.route?.distanceMeters?.let { CreateRideUiMapper.distance(it, resources) }
            ?: resources.getString(R.string.ride_details_unknown)

    fun duration(ride: RideDetails, resources: Resources): String {
        val minutes =
            ride.estimatedDurationMinutes ?: ride.route?.durationSeconds?.let { (it + 59) / 60 }
        return minutes?.takeIf { it > 0 }?.let { CreateRideUiMapper.duration(it, resources) }
            ?: resources.getString(R.string.ride_details_unknown)
    }

    fun pace(ride: RideDetails, resources: Resources): String = resources.getString(
        when (ride.difficulty) {
            RideDifficulty.EASY -> R.string.ride_details_pace_easy
            RideDifficulty.MODERATE -> R.string.ride_details_pace_moderate
            RideDifficulty.HARD -> R.string.ride_details_pace_hard
            null -> R.string.ride_details_unknown
        }
    )

    fun vehicle(ride: RideDetails, resources: Resources): String = resources.getString(
        when (ride.vehicleType) {
            VehicleType.MOTORCYCLE -> R.string.ride_details_vehicle_motorcycle
            VehicleType.BICYCLE -> R.string.ride_details_vehicle_bicycle
            VehicleType.UNKNOWN -> R.string.ride_details_unknown
        }
    )

    fun organizerName(ride: RideDetails, resources: Resources): String =
        ride.organizer.displayName?.takeIf { it.isNotBlank() }
            ?: resources.getString(R.string.ride_details_the_organizer)

    fun organizerFirstName(ride: RideDetails, resources: Resources): String =
        organizerName(ride, resources).trim().substringBefore(' ')

    fun ridersLine(ride: RideDetails, resources: Resources): String {
        val joined = ride.myStatus == ParticipationStatus.JOINED && !ride.isOrganizer
        return when {
            joined && ride.participantCount <= 1 -> resources.getString(R.string.ride_details_only_you)
            joined -> resources.getQuantityString(
                R.plurals.ride_details_you_plus,
                ride.participantCount - 1,
                ride.participantCount - 1
            )

            else -> resources.getQuantityString(
                R.plurals.ride_details_riders_going,
                ride.participantCount,
                ride.participantCount
            )
        }
    }

    fun spotsLine(ride: RideDetails, resources: Resources): String {
        val max = ride.maxParticipants ?: return resources.getString(R.string.ride_details_no_limit)
        val left = ride.spotsLeft ?: (max - ride.participantCount)
        return if (left <= 0) resources.getString(R.string.ride_details_no_spots)
        else resources.getString(R.string.ride_details_spots_of, left, max)
    }

    /** 0..1, or null when there's no limit. */
    fun fill(ride: RideDetails): Float? {
        val max = ride.maxParticipants?.takeIf { it > 0 } ?: return null
        return (ride.participantCount.toFloat() / max).coerceIn(0f, 1f)
    }

    /** The chip on the cover: spots for riders of upcoming rides, otherwise the ride's status. */
    fun coverChip(ride: RideDetails, now: Instant, resources: Resources): Pair<String, ChipTone> {
        val spots = ride.spotsLeft
        return when (ride.status) {
            RideStatus.CANCELLED -> resources.getString(R.string.ride_details_status_cancelled) to ChipTone.ALERT
            RideStatus.COMPLETED -> resources.getString(R.string.ride_details_status_completed) to ChipTone.MUTED
            RideStatus.ONGOING -> resources.getString(R.string.ride_details_status_ongoing) to ChipTone.ACTIVE
            else -> when {
                ride.isOrganizer && ride.canStartAt(now) -> resources.getString(R.string.ride_details_status_soon) to ChipTone.WARN
                ride.isOrganizer -> resources.getString(R.string.ride_details_status_scheduled) to ChipTone.OK
                ride.isFull -> resources.getString(R.string.ride_full) to ChipTone.ALERT
                spots != null -> resources.getQuantityString(
                    R.plurals.ride_spots_left,
                    spots,
                    spots
                ) to ChipTone.OK

                else -> resources.getString(R.string.ride_details_status_scheduled) to ChipTone.OK
            }
        }
    }

    enum class ChipTone { OK, WARN, ACTIVE, MUTED, ALERT }

    /** Waypoints as places for the shared route map. */
    fun places(ride: RideDetails): Triple<Place?, List<Place>, Place?> {
        val waypoints = ride.route?.waypoints.orEmpty()
        fun RideWaypoint.toPlace() = Place(
            placeId = null,
            name = name.orEmpty(),
            address = null,
            location = GeoPoint(lat, lng)
        )
        return Triple(
            waypoints.firstOrNull { it.kind == WaypointKind.START }?.toPlace(),
            waypoints.filter { it.kind == WaypointKind.STOP }.map { it.toPlace() },
            waypoints.lastOrNull { it.kind == WaypointKind.END }?.toPlace(),
        )
    }

    /** Google Maps directions through all waypoints (opens the Maps app when installed). */
    fun mapsUri(ride: RideDetails): Uri? {
        val waypoints = ride.route?.waypoints?.takeIf { it.size >= 2 } ?: return null
        fun RideWaypoint.coords() = "$lat,$lng"
        val builder = Uri.parse("https://www.google.com/maps/dir/").buildUpon()
            .appendQueryParameter("api", "1")
            .appendQueryParameter("origin", waypoints.first().coords())
            .appendQueryParameter("destination", waypoints.last().coords())
            .appendQueryParameter(
                "travelmode",
                if (ride.vehicleType == VehicleType.BICYCLE) "bicycling" else "driving"
            )
        val stops = waypoints.subList(1, waypoints.size - 1)
        if (stops.isNotEmpty()) builder.appendQueryParameter(
            "waypoints",
            stops.joinToString("|") { it.coords() })
        return builder.build()
    }

    fun shareText(ride: RideDetails, resources: Resources, locale: Locale): String =
        resources.getString(
            R.string.ride_details_share_text,
            ride.title,
            DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a z", locale).format(local(ride)),
            routeLine(ride, resources).orEmpty(),
        )

    fun actionDoneText(
        action: RideAction,
        ride: RideDetails,
        previousStatus: ParticipationStatus?,
        resources: Resources
    ): String = resources.getString(
        when (action) {
            RideAction.JOIN ->
                if (ride.myStatus == ParticipationStatus.PENDING) R.string.ride_details_done_request else R.string.ride_details_done_join

            RideAction.LEAVE ->
                if (previousStatus == ParticipationStatus.PENDING) R.string.ride_details_done_withdraw else R.string.ride_details_done_leave

            RideAction.START -> R.string.ride_details_done_start
            RideAction.COMPLETE -> R.string.ride_details_done_complete
            RideAction.CANCEL -> R.string.ride_details_done_cancel
        }
    )

    fun errorText(error: RemoteError, resources: Resources): String = when (error) {
        RemoteError.Network -> resources.getString(R.string.ride_details_error_network)
        RemoteError.NotFound -> resources.getString(R.string.ride_details_not_found)
        is RemoteError.Unknown -> when (error.code) {
            "RIDE_FULL" -> resources.getString(R.string.ride_details_error_full)
            "RIDE_START_TOO_EARLY" -> resources.getString(R.string.ride_details_error_too_early)
            "RIDE_PARTICIPANT_REMOVED" -> resources.getString(R.string.ride_details_error_removed)
            "RIDE_INVALID_STATE", "CONCURRENT_MODIFICATION" -> resources.getString(R.string.ride_details_error_state)
            else -> error.message?.takeIf { it.isNotBlank() }
                ?: resources.getString(R.string.ride_details_error_generic)
        }

        else -> resources.getString(R.string.ride_details_error_generic)
    }
}
