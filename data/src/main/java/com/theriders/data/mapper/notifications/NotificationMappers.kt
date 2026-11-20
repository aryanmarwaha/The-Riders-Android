package com.theriders.data.mapper.notifications

import com.theriders.data.remote.notifications.NotificationDto
import com.theriders.data.remote.notifications.NotificationSummaryDto
import com.theriders.domain.notifications.model.AppNotification
import com.theriders.domain.notifications.model.BadgeTarget
import com.theriders.domain.notifications.model.NotificationSummary
import com.theriders.domain.notifications.model.NotificationType
import java.time.Instant

internal fun NotificationDto.toDomain() = AppNotification(
    id = id,
    type = type?.let { runCatching { NotificationType.valueOf(it) }.getOrNull() }
        ?: NotificationType.UNKNOWN,
    title = title,
    body = body,
    actionLabel = actionLabel,
    icon = icon ?: "BELL",
    deepLink = deepLink,
    actorName = actor?.displayName,
    createdAt = Instant.parse(createdAt),
    isRead = read,
)

/** Unknown targets from a newer backend are dropped. */
internal fun badgeTargets(values: List<String>): Set<BadgeTarget> =
    values.mapNotNullTo(LinkedHashSet()) { runCatching { BadgeTarget.valueOf(it) }.getOrNull() }

internal fun NotificationSummaryDto.toDomain() =
    NotificationSummary(unreadCount, badgeTargets(showBadgeOn))
