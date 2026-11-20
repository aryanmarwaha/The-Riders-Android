package com.theriders.domain.notifications.repository

import com.theriders.domain.model.common.Page
import com.theriders.domain.notifications.model.AppNotification
import com.theriders.domain.notifications.model.BadgeTarget
import com.theriders.domain.notifications.model.NotificationSummary
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.flow.Flow

/**
 * The in-app notification feed (pull-based). One app-wide [summary] feeds the bell and the tab dots; it is polled
 * while the app is in the foreground and refreshed on demand (FCM nudge, after reading).
 */
interface NotificationsRepository {

    /** Latest summary; [NotificationSummary.EMPTY] for guests and before the first answer. */
    val summary: Flow<NotificationSummary>

    /** Ask the server now (fire and forget). */
    fun requestRefresh()

    suspend fun page(cursor: String?): RemoteOutcome<Page<AppNotification>>

    suspend fun markRead(notificationId: String): RemoteOutcome<Unit>

    suspend fun markAllRead(): RemoteOutcome<Unit>

    /** The rider opened [target]'s tab: hide its dot now, tell the server in the background. [BadgeTarget.BELL] is ignored. */
    fun clearBadge(target: BadgeTarget)
}
