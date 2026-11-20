package com.theriders.ui.preview

import com.theriders.domain.notifications.model.AppNotification
import com.theriders.domain.notifications.model.NotificationType
import java.time.Instant

/** Sample notifications for @Preview only (mirrors the "Notifications" artboards). */
object NotificationsPreviewSamples {

    val now: Instant = Instant.parse("2026-11-20T14:00:00Z")

    val items = listOf(
        AppNotification(
            "n1",
            NotificationType.GENERIC,
            "Welcome to The Riders",
            "Set up your profile and add your bike so your crew knows what you ride.",
            "Set up profile",
            "BELL",
            "theriders://profile/edit",
            null,
            Instant.parse("2026-11-20T12:00:00Z"),
            isRead = false,
        ),
        AppNotification(
            "n2",
            NotificationType.GENERIC,
            "Ride reminder",
            "Skandagiri sunrise meets at 5:45 AM tomorrow. Charge your phone and pack a jacket.",
            "View ride",
            "BELL",
            "theriders://ride/r1",
            null,
            Instant.parse("2026-11-20T09:00:00Z"),
            isRead = false,
        ),
        AppNotification(
            "n3", NotificationType.GENERIC, "App update",
            "Crew chats now work offline. Messages send as soon as you are back online.",
            null, "BELL", null, null, Instant.parse("2026-11-16T09:00:00Z"), isRead = true,
        ),
        AppNotification(
            "n4",
            NotificationType.GENERIC,
            "Garage is here",
            "Add the bikes you ride. The primary one shows on your profile.",
            "Open garage",
            "BELL",
            "theriders://garage",
            null,
            Instant.parse("2026-11-09T09:00:00Z"),
            isRead = true,
        ),
    )
}
