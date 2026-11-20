package com.theriders.domain.notifications.model

import java.time.Instant

/** Kind of in-app notification. Unknown kinds from a newer backend are shown like [GENERIC]. */
enum class NotificationType { GENERIC, UNKNOWN }

/** Where an unread notification shows a dot. [BELL] = the action-bar bell; the rest are bottom-nav tabs. */
enum class BadgeTarget { BELL, HOME, EXPLORE, RIDES, CHAT, PROFILE }

/**
 * One in-app notification, already rendered by the server in the rider's language.
 *
 * @param deepLink `theriders://…`; null = tapping only marks it read.
 */
data class AppNotification(
    val id: String,
    val type: NotificationType,
    val title: String,
    val body: String,
    val actionLabel: String?,
    val icon: String,
    val deepLink: String?,
    val actorName: String?,
    val createdAt: Instant,
    val isRead: Boolean,
)

/** Bell + tab dots. The app shows dots only, never [unreadCount]. */
data class NotificationSummary(
    val unreadCount: Long,
    val showBadgeOn: Set<BadgeTarget>,
) {
    fun hasDot(target: BadgeTarget): Boolean = target in showBadgeOn

    companion object {
        val EMPTY = NotificationSummary(0, emptySet())
    }
}

/** Where a notification's deep link leads (parsed from `theriders://…`). */
sealed interface NotificationDestination {
    data class Ride(val rideId: String) : NotificationDestination
    data class Chat(val conversationId: String) : NotificationDestination
    data object EditProfile : NotificationDestination
    data object Garage : NotificationDestination
    data object Notifications : NotificationDestination

    companion object {
        private const val SCHEME = "theriders://"

        /** Null for missing or unknown links (the tap then only marks the notification read). */
        fun parse(link: String?): NotificationDestination? {
            if (link == null || !link.startsWith(SCHEME)) return null
            val parts = link.removePrefix(SCHEME).substringBefore('?').trim('/').split('/')
            return when {
                parts.size == 2 && parts[0] == "ride" && parts[1].isNotBlank() -> Ride(parts[1])
                parts.size == 2 && parts[0] == "chat" && parts[1].isNotBlank() -> Chat(parts[1])
                parts == listOf("profile", "edit") -> EditProfile
                parts == listOf("garage") -> Garage
                parts == listOf("notifications") -> Notifications
                else -> null
            }
        }
    }
}
