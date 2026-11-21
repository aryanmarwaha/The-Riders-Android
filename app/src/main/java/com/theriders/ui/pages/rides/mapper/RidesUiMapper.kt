package com.theriders.ui.pages.rides.mapper

import android.content.res.Resources
import com.theriders.R
import com.theriders.domain.model.home.GreetingPeriod
import com.theriders.domain.model.profile.Viewer
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.RideSummary
import com.theriders.ui.pages.rides.component.ActiveRideUiModel
import com.theriders.ui.pages.rides.model.AvatarUiModel
import com.theriders.ui.pages.rides.model.GreetingUiModel
import com.theriders.ui.pages.rides.model.MyRideStatus
import com.theriders.ui.pages.rides.model.RideCardUiModel
import java.text.DecimalFormat
import java.time.DateTimeException
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** Formats domain models for Home. Pure functions of their inputs (resources + locale), no state. */
object RidesUiMapper {

    /** Number of avatar colours the UI provides (see `RiderAvatarStack`). */
    const val AVATAR_COLOR_COUNT = 6

    fun greeting(period: GreetingPeriod, viewer: Viewer, resources: Resources): GreetingUiModel {
        val greetingResId = when (period) {
            GreetingPeriod.MORNING -> R.string.good_morning_x
            GreetingPeriod.AFTERNOON -> R.string.good_afternoon_x
            GreetingPeriod.EVENING -> R.string.good_evening_x
        }
        return when (viewer) {
            Viewer.Guest -> GreetingUiModel(
                greetingResId,
                resources.getString(R.string.rides_guest_name),
                ""
            )

            is Viewer.Member -> {
                // The display name is what the rider chose in Edit profile, so it leads; first name is the fallback.
                val profile = viewer.profile
                val displayName = profile.displayName?.trim()?.takeIf { it.isNotBlank() }
                val fullName = listOfNotNull(profile.firstName, profile.lastName).joinToString(" ")
                    .ifBlank { null }
                val name = displayName?.substringBefore(' ')
                    ?: profile.firstName?.takeIf { it.isNotBlank() }
                    ?: resources.getString(R.string.rides_guest_name)
                GreetingUiModel(
                    greetingResId,
                    name,
                    initials(displayName ?: fullName),
                    profile.avatarUrl
                )
            }
        }
    }

    fun rideCard(
        ride: RideSummary,
        isBookmarkPending: Boolean,
        resources: Resources,
        locale: Locale,
        viewerId: String? = null,
    ): RideCardUiModel {
        val avatars = ride.ridersPreview.map { rider ->
            AvatarUiModel(
                userId = rider.userId,
                initials = initials(rider.displayName),
                colorIndex = abs(rider.userId.hashCode()) % AVATAR_COLOR_COUNT,
            )
        }
        return RideCardUiModel(
            id = ride.id,
            title = ride.title,
            dateLine = dateLine(ride, locale),
            routeLine = routeLine(ride.startName, ride.endName, resources),
            distanceText = ride.distanceMeters?.let { meters ->
                resources.getString(
                    R.string.ride_distance_km,
                    DecimalFormat("#,##0.#").format(meters / 1000.0)
                )
            },
            durationText = ride.durationMinutes?.takeIf { it > 0 }?.let { duration(it, resources) },
            paceText = ride.difficulty?.let { pace(it, resources) },
            spotsText = ride.spotsLeft?.let { spots ->
                if (spots <= 0) resources.getString(R.string.ride_full)
                else resources.getQuantityString(R.plurals.ride_spots_left, spots, spots)
            },
            isFull = ride.spotsLeft == 0,
            coverMediaKey = ride.coverImage?.mediaKey,
            coverUrl = ride.coverImage?.url,
            isBookmarked = ride.isBookmarked,
            isBookmarkPending = isBookmarkPending,
            avatars = avatars,
            extraRiders = (ride.participantCount - avatars.size).coerceAtLeast(0),
            ridersText = ridersText(ride, resources),
            myStatus = viewerId?.let { myStatus(ride, it) },
        )
    }

    /** "Active now" card. [now] decides "Started 40 min ago". */
    fun activeRide(
        ride: RideSummary,
        viewerId: String?,
        now: Instant,
        resources: Resources
    ): ActiveRideUiModel {
        val started = ride.startedAt ?: ride.startsAt
        val minutes = Duration.between(started, now).toMinutes().coerceAtLeast(0)
        val startedText = when {
            minutes < 1 -> resources.getString(R.string.rides_started_just_now)
            minutes < 60 -> resources.getQuantityString(
                R.plurals.rides_started_minutes_ago,
                minutes.toInt(),
                minutes.toInt()
            )

            else -> (minutes / 60).toInt()
                .let { resources.getQuantityString(R.plurals.rides_started_hours_ago, it, it) }
        }
        val role = resources.getString(
            if (viewerId != null && ride.organizer.userId == viewerId) R.string.rides_you_are_leading
            else R.string.rides_you_are_riding
        )
        val riders = resources.getQuantityString(
            R.plurals.rides_active_riders,
            ride.participantCount,
            ride.participantCount
        )
        val route = routeLine(ride.startName, ride.endName, resources)
        return ActiveRideUiModel(
            id = ride.id,
            title = ride.title,
            statusLine = "$startedText · $role",
            detailLine = listOfNotNull(route, riders).joinToString(" · "),
            conversationId = ride.conversationId,
        )
    }

    /** Organizing / joined / requested, from the viewer's point of view; null when not taking part. */
    fun myStatus(ride: RideSummary, viewerId: String): MyRideStatus? = when {
        ride.organizer.userId == viewerId -> MyRideStatus.ORGANIZING
        ride.myParticipationStatus == ParticipationStatus.JOINED -> MyRideStatus.JOINED
        ride.myParticipationStatus == ParticipationStatus.PENDING -> MyRideStatus.REQUESTED
        else -> null
    }

    /** "Aryan Marwaha" → "AM", "NightOwl" → "N", blank → "". */
    fun initials(name: String?): String {
        val words = name?.trim()?.split(Regex("\\s+"))?.filter { it.isNotEmpty() }.orEmpty()
        return words.take(2).joinToString("") { it.first().uppercaseChar().toString() }
    }

    private fun dateLine(ride: RideSummary, locale: Locale): String {
        val zone = try {
            ZoneId.of(ride.timeZone)
        } catch (e: DateTimeException) {
            ZoneId.systemDefault()
        }
        val local = ride.startsAt.atZone(zone)
        val day = DateTimeFormatter.ofPattern("EEE, MMM d", locale).format(local).uppercase(locale)
        val time = DateTimeFormatter.ofPattern("h:mm a", locale).format(local).uppercase(locale)
        return "$day · $time"
    }

    private fun routeLine(start: String?, end: String?, resources: Resources): String? = when {
        !start.isNullOrBlank() && !end.isNullOrBlank() -> resources.getString(
            R.string.ride_route,
            start,
            end
        )

        !start.isNullOrBlank() -> start
        !end.isNullOrBlank() -> end
        else -> null
    }

    private fun duration(totalMinutes: Int, resources: Resources): String {
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours == 0 -> resources.getString(R.string.ride_duration_minutes, minutes)
            minutes == 0 -> resources.getString(R.string.ride_duration_hours, hours)
            else -> resources.getString(R.string.ride_duration_hours_minutes, hours, minutes)
        }
    }

    private fun pace(difficulty: RideDifficulty, resources: Resources): String =
        resources.getString(
            when (difficulty) {
                RideDifficulty.EASY -> R.string.ride_pace_easy
                RideDifficulty.MODERATE -> R.string.ride_pace_moderate
                RideDifficulty.HARD -> R.string.ride_pace_hard
            }
        )

    /** "Jordan + 10 riders": first previewed rider + everyone else. */
    private fun ridersText(ride: RideSummary, resources: Resources): String? {
        val first = ride.ridersPreview.firstOrNull()?.displayName?.trim()?.substringBefore(' ')
            ?.takeIf { it.isNotBlank() }
        val others = ride.participantCount - 1
        return when {
            first != null && others > 0 -> resources.getQuantityString(
                R.plurals.ride_riders_with_name,
                others,
                first,
                others
            )

            first != null -> first
            ride.participantCount > 0 ->
                resources.getQuantityString(
                    R.plurals.ride_riders_count,
                    ride.participantCount,
                    ride.participantCount
                )

            else -> null
        }
    }
}
