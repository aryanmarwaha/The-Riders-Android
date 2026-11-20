package com.theriders.ui.pages.createRide.mapper

import android.content.res.Resources
import androidx.annotation.StringRes
import com.theriders.R
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.ChatChoice
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.DraftIssue
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideVisibility
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.RideImage
import com.theriders.domain.model.ride.RideStatus
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.model.ride.Rider
import com.theriders.domain.model.ride.VehicleType
import com.theriders.ui.pages.rides.mapper.RidesUiMapper
import com.theriders.ui.pages.rides.model.RideCardUiModel
import java.text.DecimalFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Formatting for the create-ride flow. Pure functions of their inputs. */
object CreateRideUiMapper {

    @StringRes
    fun issueText(issue: DraftIssue): Int = when (issue) {
        DraftIssue.START_MISSING -> R.string.create_ride_issue_start
        DraftIssue.END_MISSING -> R.string.create_ride_issue_end
        DraftIssue.ROUTE_MISSING -> R.string.create_ride_issue_route
        DraftIssue.TITLE_TOO_SHORT -> R.string.create_ride_issue_title_short
        DraftIssue.TITLE_TOO_LONG -> R.string.create_ride_issue_title_long
        DraftIssue.DESCRIPTION_TOO_LONG -> R.string.create_ride_issue_description_long
        DraftIssue.DATE_MISSING -> R.string.create_ride_issue_date
        DraftIssue.TIME_MISSING -> R.string.create_ride_issue_time
        DraftIssue.START_TOO_SOON -> R.string.create_ride_issue_too_soon
        DraftIssue.DURATION_INVALID -> R.string.create_ride_issue_duration
        DraftIssue.GROUP_SIZE_INVALID -> R.string.create_ride_issue_group_size
        DraftIssue.CHAT_NOT_PICKED -> R.string.create_ride_issue_chat
    }

    @StringRes
    fun errorText(error: CreateRideError): Int = when (error) {
        CreateRideError.Network -> R.string.create_ride_error_network
        CreateRideError.NoRoute -> R.string.create_ride_error_no_route
        CreateRideError.LocationUnavailable -> R.string.create_ride_error_location
        CreateRideError.PhotoUnreadable -> R.string.create_ride_error_photo
        is CreateRideError.Unknown ->
            if (error.message?.contains("MAPS_API_KEY") == true) R.string.create_ride_error_maps_key
            else R.string.create_ride_error_generic
    }

    /** The backend's `detail` when it sent one (e.g. an INVALID_ROUTE explanation), else a generic line. */
    fun remoteErrorText(error: RemoteError, resources: Resources): String = when (error) {
        RemoteError.Network -> resources.getString(R.string.create_ride_error_network)
        is RemoteError.Unknown -> error.message?.takeIf { it.isNotBlank() }
            ?: resources.getString(R.string.create_ride_error_generic)

        else -> resources.getString(R.string.create_ride_error_generic)
    }

    fun placeName(place: Place, resources: Resources): String =
        place.name.ifBlank {
            place.address?.takeIf { it.isNotBlank() }
                ?: resources.getString(R.string.create_ride_place_pinned)
        }

    fun distance(meters: Int, resources: Resources): String =
        resources.getString(
            R.string.ride_distance_km,
            DecimalFormat("#,##0.#").format(meters / 1000.0)
        )

    fun duration(totalMinutes: Int, resources: Resources): String {
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours == 0 -> resources.getString(R.string.ride_duration_minutes, minutes)
            minutes == 0 -> resources.getString(R.string.ride_duration_hours, hours)
            else -> resources.getString(R.string.ride_duration_hours_minutes, hours, minutes)
        }
    }

    /** "64 km · 1h 30m riding". */
    fun routeSummary(draft: RideDraft, resources: Resources): String? {
        val route = draft.route ?: return null
        return resources.getString(
            R.string.create_ride_route_summary,
            distance(route.distanceMeters, resources),
            duration(((route.durationSeconds + 59) / 60).coerceAtLeast(1), resources),
        )
    }

    fun date(date: LocalDate, locale: Locale): String =
        DateTimeFormatter.ofPattern("EEE, MMM d", locale).format(date)

    fun time(time: LocalTime, locale: Locale): String =
        DateTimeFormatter.ofPattern("h:mm a", locale).format(time)

    /** "India Standard Time" style name of the draft's zone. */
    fun zoneName(timeZone: String, locale: Locale): String =
        runCatching { ZoneId.of(timeZone).getDisplayName(TextStyle.FULL, locale) }.getOrDefault(
            timeZone
        )

    fun routeLine(draft: RideDraft, resources: Resources): String {
        val start = draft.start?.let { placeName(it, resources) }.orEmpty()
        val end = draft.end?.let { placeName(it, resources) }.orEmpty()
        val line = resources.getString(R.string.ride_route, start, end)
        return if (draft.stops.isEmpty()) line
        else "$line · " + resources.getQuantityString(
            R.plurals.create_ride_review_stops,
            draft.stops.size,
            draft.stops.size
        )
    }

    fun detailsLine(draft: RideDraft, resources: Resources): String = listOf(
        resources.getString(
            if (draft.vehicleType == VehicleType.BICYCLE) R.string.create_ride_vehicle_bicycle else R.string.create_ride_vehicle_motorcycle
        ),
        resources.getString(
            when (draft.difficulty) {
                RideDifficulty.EASY -> R.string.ride_pace_easy
                RideDifficulty.MODERATE -> R.string.ride_pace_moderate
                RideDifficulty.HARD -> R.string.ride_pace_hard
            }
        ),
        if (draft.photos.isEmpty()) resources.getString(R.string.create_ride_review_no_photos)
        else resources.getQuantityString(
            R.plurals.create_ride_review_photos,
            draft.photos.size,
            draft.photos.size
        ),
    ).joinToString(" · ")

    fun whenLine(draft: RideDraft, resources: Resources, locale: Locale): String {
        val date = draft.date?.let { date(it, locale) }.orEmpty()
        val time = draft.time?.let { time(it, locale) }.orEmpty()
        val duration = draft.effectiveDurationMinutes?.let { duration(it, resources) }
        return if (duration == null) "$date · $time"
        else resources.getString(R.string.create_ride_review_when_value, date, time, duration)
    }

    fun crewLine(draft: RideDraft, resources: Resources): String = listOf(
        draft.maxParticipants?.let {
            resources.getString(
                R.string.create_ride_review_crew_limit,
                it
            )
        }
            ?: resources.getString(R.string.create_ride_review_crew_unlimited),
        resources.getString(
            if (draft.visibility == RideVisibility.PUBLIC) R.string.create_ride_visibility_public else R.string.create_ride_visibility_private
        ),
        resources.getString(
            if (draft.joinPolicy == JoinPolicy.OPEN) R.string.create_ride_join_open else R.string.create_ride_join_approval
        ),
    ).joinToString(" · ")

    fun chatLine(draft: RideDraft, resources: Resources): String = when (val chat = draft.chat) {
        ChatChoice.CreateNew -> resources.getString(
            R.string.create_ride_review_chat_new,
            draft.title.trim()
        )

        is ChatChoice.Attach -> resources.getString(
            R.string.create_ride_review_chat_attach,
            chat.title
        )

        ChatChoice.None -> resources.getString(R.string.create_ride_review_chat_none)
    }

    /** The card exactly as Home will show it, built from the draft (cover = first local photo). */
    fun previewCard(
        draft: RideDraft,
        organizer: Rider?,
        resources: Resources,
        locale: Locale
    ): RideCardUiModel {
        val me = organizer ?: Rider(
            userId = "me",
            displayName = resources.getString(R.string.create_ride_you)
        )
        val cover = draft.photos.firstOrNull()
        val summary = RideSummary(
            id = draft.id,
            title = draft.title.trim()
                .ifBlank { resources.getString(R.string.create_ride_untitled) },
            status = RideStatus.SCHEDULED,
            vehicleType = draft.vehicleType,
            difficulty = draft.difficulty,
            startsAt = draft.startsAt ?: Instant.now(),
            timeZone = draft.timeZone,
            startName = draft.start?.let { placeName(it, resources) },
            endName = draft.end?.let { placeName(it, resources) },
            distanceMeters = draft.route?.distanceMeters,
            durationMinutes = draft.effectiveDurationMinutes,
            coverImage = cover?.let {
                RideImage(
                    mediaKey = it.localPath,
                    url = it.localPath,
                    width = it.width,
                    height = it.height
                )
            },
            organizer = me,
            participantCount = 1,
            maxParticipants = draft.maxParticipants,
            spotsLeft = draft.maxParticipants?.minus(1),
            ridersPreview = listOf(me),
            isBookmarked = false,
            myParticipationStatus = null,
        )
        return RidesUiMapper.rideCard(
            summary,
            isBookmarkPending = true,
            resources = resources,
            locale = locale
        )
            .copy(ridersText = resources.getString(R.string.create_ride_only_you))
    }

    /** Plain-text invite for the share sheet. */
    fun shareText(draft: RideDraft, resources: Resources, locale: Locale): String =
        resources.getString(
            R.string.create_ride_share_text,
            draft.title.trim(),
            listOfNotNull(
                draft.date?.let { date(it, locale) },
                draft.time?.let { time(it, locale) }).joinToString(" · "),
            routeLine(draft, resources),
        )
}
