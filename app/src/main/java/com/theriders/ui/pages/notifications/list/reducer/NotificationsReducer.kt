package com.theriders.ui.pages.notifications.list.reducer

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.notifications.model.NotificationDestination
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.notifications.list.contract.NotificationsAction
import com.theriders.ui.pages.notifications.list.contract.NotificationsCommand
import com.theriders.ui.pages.notifications.list.contract.NotificationsEffect
import com.theriders.ui.pages.notifications.list.contract.NotificationsIntent
import com.theriders.ui.pages.notifications.list.contract.NotificationsResult
import com.theriders.ui.pages.notifications.list.contract.NotificationsState
import javax.inject.Inject

private typealias NotifReduction = Reduction<NotificationsState, NotificationsCommand, NotificationsEffect>

/**
 * Paged feed with optimistic reads: a tap marks the row read at once and opens its link; "Mark all read" flips every
 * row and rolls back if the server refuses. One page request at a time; refresh starts a new generation.
 */
class NotificationsReducer @Inject constructor() :
    Reducer<NotificationsState, NotificationsAction, NotificationsCommand, NotificationsEffect> {

    override fun reduce(state: NotificationsState, action: NotificationsAction): NotifReduction =
        when (action) {
            is NotificationsResult.SessionChanged ->
                if (action.isGuest) NotifReduction(
                    state.copy(
                        isGuest = true,
                        sessionKnown = true,
                        items = null,
                        error = null
                    )
                )
                else firstPage(state.copy(isGuest = false, sessionKnown = true), refreshing = false)

            NotificationsIntent.Refresh ->
                if (state.isGuest || !state.sessionKnown) NotifReduction(state) else firstPage(
                    state,
                    refreshing = state.items != null
                )

            NotificationsIntent.Retry ->
                if (state.items == null) firstPage(
                    state,
                    refreshing = false
                ) else reduce(state.copy(error = null), NotificationsIntent.LoadMore)

            NotificationsIntent.LoadMore -> {
                val cursor = state.nextCursor
                if (state.items == null || cursor == null || state.isLoadingMore || state.error != null) NotifReduction(
                    state
                )
                else NotifReduction(
                    state.copy(isLoadingMore = true),
                    commands = listOf(NotificationsCommand.LoadPage(state.generation, cursor)),
                )
            }

            is NotificationsIntent.NotificationClicked -> {
                val item = state.items?.firstOrNull { it.id == action.notificationId }
                if (item == null) NotifReduction(state)
                else NotifReduction(
                    state.copy(
                        items = state.items.orEmpty()
                            .map { if (it.id == item.id) it.copy(isRead = true) else it }),
                    commands = if (item.isRead) emptyList() else listOf(
                        NotificationsCommand.MarkRead(
                            item.id
                        )
                    ),
                    effects = listOfNotNull(
                        NotificationDestination.parse(item.deepLink)?.let(NotificationsEffect::Open)
                    ),
                )
            }

            NotificationsIntent.MarkAllReadClicked -> {
                val items = state.items
                if (items == null || !state.hasUnread) NotifReduction(state)
                else NotifReduction(
                    state.copy(items = items.map { it.copy(isRead = true) }),
                    commands = listOf(NotificationsCommand.MarkAllRead(previous = items)),
                )
            }

            NotificationsIntent.LoginClicked -> NotifReduction(
                state,
                effects = listOf(NotificationsEffect.OpenLogin)
            )

            NotificationsIntent.BackClicked -> NotifReduction(
                state,
                effects = listOf(NotificationsEffect.Close)
            )

            is NotificationsResult.PageLoaded ->
                if (action.generation != state.generation) NotifReduction(state)
                else {
                    val items = if (action.append) {
                        val shown = state.items.orEmpty().mapTo(HashSet()) { it.id }
                        state.items.orEmpty() + action.items.filter { shown.add(it.id) }
                    } else action.items
                    NotifReduction(
                        state.copy(
                            items = items,
                            nextCursor = action.nextCursor,
                            isLoadingMore = false,
                            isRefreshing = false,
                            error = null
                        )
                    )
                }

            is NotificationsResult.PageFailed ->
                if (action.generation != state.generation) NotifReduction(state)
                else when {
                    action.error == RemoteError.SessionExpired || action.error == RemoteError.LoginRequired -> NotifReduction(
                        state.copy(isLoadingMore = false, isRefreshing = false),
                        effects = listOf(NotificationsEffect.OpenLogin),
                    )
                    // A failed refresh keeps what is on screen.
                    state.items != null && state.isRefreshing -> NotifReduction(
                        state.copy(isRefreshing = false),
                        effects = listOf(NotificationsEffect.ShowError(action.error)),
                    )

                    else -> NotifReduction(
                        state.copy(
                            isLoadingMore = false,
                            isRefreshing = false,
                            error = action.error
                        )
                    )
                }

            is NotificationsResult.MarkAllFailed -> NotifReduction(
                state.copy(items = action.previous),
                effects = listOf(NotificationsEffect.ShowError(action.error)),
            )
        }

    private fun firstPage(state: NotificationsState, refreshing: Boolean): NotifReduction {
        val generation = state.generation + 1
        return NotifReduction(
            state.copy(
                generation = generation,
                items = if (refreshing) state.items else null,
                nextCursor = if (refreshing) state.nextCursor else null,
                isRefreshing = refreshing,
                isLoadingMore = false,
                error = null,
            ),
            commands = listOf(NotificationsCommand.LoadPage(generation, cursor = null)),
        )
    }
}
