package com.theriders.ui.pages.notifications.list.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.notifications.model.AppNotification
import com.theriders.domain.notifications.model.NotificationDestination

/**
 * The Notifications screen (opened from the bell).
 *
 * @param items null while the first page of this [generation] loads.
 * @param generation bumped on every (re)load from the first page; older page results are dropped.
 */
data class NotificationsState(
    val isGuest: Boolean = false,
    val sessionKnown: Boolean = false,
    val items: List<AppNotification>? = null,
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: RemoteError? = null,
    val generation: Int = 0,
) {
    val hasUnread: Boolean get() = items.orEmpty().any { !it.isRead }
}

sealed interface NotificationsAction

sealed interface NotificationsIntent : NotificationsAction {
    data object Refresh : NotificationsIntent
    data object LoadMore : NotificationsIntent
    data object Retry : NotificationsIntent
    data class NotificationClicked(val notificationId: String) : NotificationsIntent
    data object MarkAllReadClicked : NotificationsIntent
    data object LoginClicked : NotificationsIntent
    data object BackClicked : NotificationsIntent
}

sealed interface NotificationsResult : NotificationsAction {
    data class SessionChanged(val isGuest: Boolean) : NotificationsResult
    data class PageLoaded(
        val generation: Int,
        val items: List<AppNotification>,
        val nextCursor: String?,
        val append: Boolean,
    ) : NotificationsResult

    data class PageFailed(val generation: Int, val error: RemoteError) : NotificationsResult
    data class MarkAllFailed(val previous: List<AppNotification>, val error: RemoteError) :
        NotificationsResult
}

sealed interface NotificationsCommand {
    data class LoadPage(val generation: Int, val cursor: String?) : NotificationsCommand
    data class MarkRead(val notificationId: String) : NotificationsCommand
    data class MarkAllRead(val previous: List<AppNotification>) : NotificationsCommand
}

sealed interface NotificationsEffect {
    data object Close : NotificationsEffect
    data object OpenLogin : NotificationsEffect
    data class Open(val destination: NotificationDestination) : NotificationsEffect
    data class ShowError(val error: RemoteError) : NotificationsEffect
}
