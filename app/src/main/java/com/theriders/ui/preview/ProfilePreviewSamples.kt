package com.theriders.ui.preview

import com.theriders.domain.profile.model.Bike
import com.theriders.domain.profile.model.BikeStyle
import com.theriders.domain.profile.model.BikeType
import com.theriders.domain.profile.model.MyProfile
import com.theriders.domain.profile.model.RiderProfile
import com.theriders.domain.profile.model.RiderStats
import com.theriders.domain.profile.model.TopCoRider
import java.time.Instant

/** Sample profile data for @Preview only (mirrors the "My account" artboards). */
object ProfilePreviewSamples {

    val me = MyProfile(
        id = "u-me",
        displayName = "Aryan Marwaha",
        firstName = "Aryan",
        lastName = "Marwaha",
        username = "aryanrides",
        bio = "Weekend tourer. Coffee stops are mandatory.",
        homeCity = "Bengaluru",
        email = "aryan@theriders.in",
        phoneNumber = null,
        emailVerified = true,
        phoneVerified = false,
        avatarKey = null,
        avatarUrl = null,
        coverKey = null,
        coverUrl = null,
        memberSince = Instant.parse("2025-03-02T10:00:00Z"),
    )

    val stats = RiderStats(
        completedRides = 24,
        distanceMeters = 1_482_000,
        crewCount = 31,
        upcomingCount = 2,
        savedCount = 5,
        topCoRider = TopCoRider("u-meera", "Meera Kapoor", 4),
    )

    val himalayan = Bike(
        "b1",
        BikeType.MOTORCYCLE,
        "Royal Enfield",
        "Himalayan 450",
        2024,
        "Kaza Brown",
        BikeStyle.ADVENTURE,
        primary = true
    )
    val ninja = Bike(
        "b2",
        BikeType.MOTORCYCLE,
        "Kawasaki",
        "Ninja 300",
        2019,
        "Lime Green",
        BikeStyle.SPORT,
        primary = false
    )
    val gravel = Bike(
        "b3",
        BikeType.BICYCLE,
        "Trek",
        "Checkpoint ALR 5",
        2023,
        null,
        BikeStyle.GRAVEL,
        primary = false
    )
    val bikes = listOf(himalayan, ninja, gravel)

    val meera = RiderProfile(
        id = "u-meera",
        displayName = "Meera Kapoor",
        username = "meerarides",
        bio = "Ride leader, Sunday mornings. Always carrying a spare visor.",
        homeCity = "Bengaluru",
        avatarUrl = null,
        coverUrl = null,
        verified = true,
        primaryBike = Bike(
            "b9",
            BikeType.MOTORCYCLE,
            "KTM",
            "390 Adventure",
            2023,
            null,
            BikeStyle.ADVENTURE,
            true
        ),
        memberSince = Instant.parse("2024-06-10T10:00:00Z"),
    )

    val meeraStats = RiderStats(
        completedRides = 61,
        distanceMeters = 4_210_000,
        crewCount = 88,
        ridesTogether = 4
    )
}
