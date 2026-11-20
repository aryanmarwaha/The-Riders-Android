package com.theriders.ui.preview

import com.theriders.domain.model.createride.AdminConversation
import com.theriders.domain.model.createride.ChatChoice
import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.createride.DraftPhoto
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.PlaceSuggestion
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideDraftSummary
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.createride.RideVisibility
import com.theriders.domain.model.ride.Participant
import com.theriders.domain.model.ride.ParticipantRole
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.RideRoute
import com.theriders.domain.model.ride.RideWaypoint
import com.theriders.domain.model.ride.WaypointKind
import com.theriders.domain.model.ride.RideStatus
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.model.ride.Rider
import com.theriders.domain.model.ride.VehicleType
import com.theriders.ui.pages.rides.model.AvatarUiModel
import com.theriders.ui.pages.rides.model.RideCardUiModel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Sample data for `@Preview`s only. Never used at runtime. */
object PreviewSamples {

    /** Background of every screen, for `@Preview(showBackground = true, backgroundColor = BACKGROUND)`. */
    const val BACKGROUND = 0xFF0B0D10

    val rideCard = RideCardUiModel(
        id = "1",
        title = "Midnight Coast Run",
        dateLine = "FRI, OCT 18 · 8:30 PM",
        routeLine = "Ocean Beach → Pacifica",
        distanceText = "64 km",
        durationText = "2h 15m",
        paceText = "Chill pace",
        spotsText = "12 SPOTS LEFT",
        isFull = false,
        coverMediaKey = null,
        coverUrl = null,
        isBookmarked = false,
        isBookmarkPending = false,
        avatars = listOf(
            AvatarUiModel("a", "JR", 0),
            AvatarUiModel("b", "MK", 1),
            AvatarUiModel("c", "AS", 2),
        ),
        extraRiders = 8,
        ridersText = "Jordan + 10 riders",
    )

    val rideCards = listOf(
        rideCard,
        rideCard.copy(
            id = "2",
            title = "Nandi Hills Sunrise",
            routeLine = "Hebbal → Nandi Hills",
            isBookmarked = true,
            spotsText = "FULL",
            isFull = true
        ),
        rideCard.copy(
            id = "3",
            title = "Weekend Twisties",
            routeLine = "Mysuru → Coorg",
            avatars = emptyList(),
            extraRiders = 0,
            ridersText = "Arjun"
        ),
    )

    private val organizer = Rider("u1", "Aryan Marwaha")

    val rideSummaries: List<RideSummary> = listOf(
        RideSummary(
            id = "r1",
            title = "Nandi Hills Sunrise",
            status = RideStatus.SCHEDULED,
            vehicleType = VehicleType.MOTORCYCLE,
            difficulty = RideDifficulty.MODERATE,
            startsAt = Instant.now().plus(2, ChronoUnit.DAYS),
            timeZone = "Asia/Kolkata",
            startName = "Hebbal",
            endName = "Nandi Hills",
            distanceMeters = 61_200,
            durationMinutes = 150,
            coverImage = null,
            organizer = organizer,
            participantCount = 9,
            maxParticipants = 15,
            spotsLeft = 6,
            ridersPreview = listOf(organizer, Rider("u2", "Meera Kapoor"), Rider("u3", "Jay Rao")),
            isBookmarked = false,
            myParticipationStatus = null,
        ),
        RideSummary(
            id = "r2",
            title = "Coffee run to Coorg",
            status = RideStatus.SCHEDULED,
            vehicleType = VehicleType.BICYCLE,
            difficulty = RideDifficulty.EASY,
            startsAt = Instant.now().plus(5, ChronoUnit.DAYS),
            timeZone = "Asia/Kolkata",
            startName = "Mysuru",
            endName = "Madikeri",
            distanceMeters = 118_000,
            durationMinutes = 300,
            coverImage = null,
            organizer = organizer,
            participantCount = 1,
            maxParticipants = null,
            spotsLeft = null,
            ridersPreview = listOf(organizer),
            isBookmarked = true,
            myParticipationStatus = null,
        ),
    )

    val start =
        Place("p1", "Hebbal Flyover", "Hebbal, Bengaluru, Karnataka", GeoPoint(13.0358, 77.5970))
    val stop = Place(
        "p2",
        "Cafe Coffee Day, Devanahalli",
        "NH 44, Devanahalli",
        GeoPoint(13.2470, 77.7120)
    )
    val end = Place("p3", "Nandi Hills", "Nandi Hills, Karnataka", GeoPoint(13.3702, 77.6835))
    val pin = Place(null, "", null, GeoPoint(13.1, 77.6))

    val suggestions = listOf(
        PlaceSuggestion("s1", "Nandi Hills", "Karnataka, India"),
        PlaceSuggestion("s2", "Nandi Hills Road", "Chikkaballapur, Karnataka"),
        PlaceSuggestion("s3", "Nandi Temple", "Bengaluru, Karnataka"),
    )

    val adminChats = listOf(
        AdminConversation("c1", "Sunday Coastal Crew", 24, isOwner = true, pictureUrl = null),
        AdminConversation("c2", "Night Owls BLR", 58, isOwner = false, pictureUrl = null),
        AdminConversation("c3", "Weekend Twisties", 12, isOwner = false, pictureUrl = null),
    )

    val photos = listOf(
        DraftPhoto("/preview/cover.jpg", 2048, 1365),
        DraftPhoto("/preview/viewpoint.jpg", 1536, 2048),
    )

    val emptyDraft = RideDraft(
        id = "draft-empty",
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
        timeZone = "Asia/Kolkata",
    )

    val fullDraft = emptyDraft.copy(
        id = "draft-full",
        start = start,
        stops = listOf(stop),
        end = end,
        route = ComputedRoute(
            encodedPolyline = "",
            distanceMeters = 61_200,
            durationSeconds = 5_400
        ),
        photos = photos,
        title = "Sunday Nandi Hills run",
        description = "Easy sunrise cruise. Regroup at Devanahalli, breakfast at the top.",
        date = LocalDate.now().plusDays(3),
        time = LocalTime.of(5, 30),
        maxParticipants = 15,
        chat = ChatChoice.CreateNew,
    )

    val savedDrafts = listOf(
        RideDraftSummary(
            "d1",
            "Sunday Nandi Hills run",
            "Hebbal Flyover",
            "Nandi Hills",
            Instant.now().minus(2, ChronoUnit.HOURS)
        ),
        RideDraftSummary("d2", "", "Koramangala", null, Instant.now().minus(3, ChronoUnit.DAYS)),
    )

    // ---------------------------------------------------------------- ride details

    val rideDetails = RideDetails(
        id = "r1",
        title = "Sunday Nandi Hills run",
        description = "Easy sunrise cruise. Regroup at Devanahalli, breakfast at the top. Full gear please, the climb gets busy after 7.",
        status = RideStatus.SCHEDULED,
        vehicleType = VehicleType.MOTORCYCLE,
        difficulty = RideDifficulty.MODERATE,
        visibility = RideVisibility.PUBLIC,
        joinPolicy = JoinPolicy.OPEN,
        startsAt = Instant.now().plus(2, ChronoUnit.DAYS),
        timeZone = "Asia/Kolkata",
        estimatedDurationMinutes = 150,
        startedAt = null,
        organizer = Rider("u1", "Aryan Marwaha"),
        maxParticipants = 15,
        participantCount = 9,
        spotsLeft = 6,
        ridersPreview = listOf(
            Rider("u1", "Aryan Marwaha"),
            Rider("u2", "Meera Kapoor"),
            Rider("u3", "Jay Rao")
        ),
        isBookmarked = false,
        route = RideRoute(
            encodedPolyline = "",
            distanceMeters = 61_200,
            durationSeconds = 5_400,
            waypoints = listOf(
                RideWaypoint(WaypointKind.START, 13.0358, 77.5970, "Hebbal Flyover"),
                RideWaypoint(WaypointKind.STOP, 13.2470, 77.7120, "Cafe Coffee Day, Devanahalli"),
                RideWaypoint(WaypointKind.END, 13.3702, 77.6835, "Nandi Hills"),
            ),
        ),
        images = emptyList(),
        conversationId = null,
        myRole = null,
        myStatus = null,
    )

    val rideDetailsJoined = rideDetails.copy(
        participantCount = 10,
        spotsLeft = 5,
        conversationId = "c1",
        myRole = ParticipantRole.RIDER,
        myStatus = ParticipationStatus.JOINED,
    )

    val rideDetailsOrganizer = rideDetails.copy(
        joinPolicy = JoinPolicy.APPROVAL_REQUIRED,
        conversationId = "c1",
        myRole = ParticipantRole.ORGANIZER,
        myStatus = ParticipationStatus.JOINED,
    )

    val riders = listOf(
        Participant(
            "u1",
            "Aryan Marwaha",
            ParticipantRole.ORGANIZER,
            ParticipationStatus.JOINED,
            null
        ),
        Participant("u2", "Meera Kapoor", ParticipantRole.RIDER, ParticipationStatus.JOINED, null),
        Participant("u3", "Jay Rao", ParticipantRole.RIDER, ParticipationStatus.JOINED, null),
    )

    val joinRequests = listOf(
        Participant(
            "u7",
            "Rohan Iyer",
            ParticipantRole.RIDER,
            ParticipationStatus.PENDING,
            Instant.now().minus(2, ChronoUnit.HOURS)
        ),
        Participant(
            "u8",
            "Sana Qureshi",
            ParticipantRole.RIDER,
            ParticipationStatus.PENDING,
            Instant.now().minus(1, ChronoUnit.DAYS)
        ),
    )
}
