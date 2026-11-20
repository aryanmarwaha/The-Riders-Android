package com.theriders.domain.notifications.usecase

import com.theriders.domain.model.common.Page
import com.theriders.domain.notifications.model.AppNotification
import com.theriders.domain.notifications.model.BadgeTarget
import com.theriders.domain.notifications.model.NotificationSummary
import com.theriders.domain.notifications.repository.NotificationsRepository
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveNotificationSummaryUseCase @Inject constructor(private val notifications: NotificationsRepository) {
    operator fun invoke(): Flow<NotificationSummary> = notifications.summary
}

class RefreshNotificationSummaryUseCase @Inject constructor(private val notifications: NotificationsRepository) {
    operator fun invoke() = notifications.requestRefresh()
}

class GetNotificationsPageUseCase @Inject constructor(private val notifications: NotificationsRepository) {
    suspend operator fun invoke(cursor: String?): RemoteOutcome<Page<AppNotification>> =
        notifications.page(cursor)
}

class MarkNotificationReadUseCase @Inject constructor(private val notifications: NotificationsRepository) {
    suspend operator fun invoke(notificationId: String): RemoteOutcome<Unit> =
        notifications.markRead(notificationId)
}

class MarkAllNotificationsReadUseCase @Inject constructor(private val notifications: NotificationsRepository) {
    suspend operator fun invoke(): RemoteOutcome<Unit> = notifications.markAllRead()
}

class ClearTabBadgeUseCase @Inject constructor(private val notifications: NotificationsRepository) {
    operator fun invoke(target: BadgeTarget) = notifications.clearBadge(target)
}
