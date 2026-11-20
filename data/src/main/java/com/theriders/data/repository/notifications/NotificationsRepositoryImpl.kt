package com.theriders.data.repository.notifications

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.data.mapper.notifications.badgeTargets
import com.theriders.data.mapper.notifications.toDomain
import com.theriders.data.remote.notifications.NotificationsApi
import com.theriders.data.repository.user.UserSessionRepositoryImpl
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.notifications.model.AppNotification
import com.theriders.domain.notifications.model.BadgeTarget
import com.theriders.domain.notifications.model.NotificationSummary
import com.theriders.domain.notifications.repository.NotificationsRepository
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App-scoped, pull-based notification state:
 * - polls `GET /notifications/summary` while a member is signed in and the app is in the foreground: right away,
 *   every [POLL_INTERVAL_MS], and whenever [requestRefresh] is called (FCM `notification.sync`, after reading);
 * - keeps the last summary across network errors; resets to empty for guests / on logout / account change;
 * - hides a tab's dot immediately when it is cleared (the server is told in the background).
 */
@Singleton
class NotificationsRepositoryImpl @Inject constructor(
    private val api: NotificationsApi,
    private val session: UserSessionRepositoryImpl,
    private val safeApiCall: MapToSafeApiCall,
) : NotificationsRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = AtomicBoolean(false)
    private val state = MutableStateFlow(NotificationSummary.EMPTY)
    private val refreshRequests = Channel<Unit>(Channel.CONFLATED)
    private var pollJob: Job? = null

    @Volatile
    private var polledUser: String? = null

    override val summary: Flow<NotificationSummary> = state.asStateFlow()

    /** Called once from Application.onCreate. */
    fun start() {
        if (!started.compareAndSet(false, true)) return
        scope.launch {
            val foreground = MutableStateFlow(false)
            launch(Dispatchers.Main) {
                ProcessLifecycleOwner.get().lifecycle.currentStateFlow
                    .map { it.isAtLeast(Lifecycle.State.STARTED) }
                    .distinctUntilChanged()
                    .collect { foreground.value = it }
            }
            combine(
                session.sessionState,
                foreground
            ) { s, fg -> (s as? SessionState.LoggedIn)?.session?.userId to fg }
                .distinctUntilChanged()
                .collect { (userId, fg) ->
                    pollJob?.cancel()
                    if (userId == null) {
                        state.value = NotificationSummary.EMPTY
                        return@collect
                    }
                    if (fg) pollJob = scope.launch { pollLoop(userId) }
                }
        }
    }

    private suspend fun pollLoop(userId: String) {
        if (polledUser != userId) {
            state.value =
                NotificationSummary.EMPTY // a different account: never show the previous rider's dots
            polledUser = userId
        }
        while (true) {
            fetchSummary()
            // Wait for the interval or an explicit refresh, whichever comes first.
            withTimeoutOrNull(POLL_INTERVAL_MS) { refreshRequests.receive() }
        }
    }

    private suspend fun fetchSummary() {
        when (val result = safeApiCall.call { api.summary() }) {
            is DomainResult.Success -> state.value = result.data.toDomain()
            is DomainResult.Failure -> Unit // keep the last summary; the next poll retries
        }
    }

    override fun requestRefresh() {
        refreshRequests.trySend(Unit)
    }

    override suspend fun page(cursor: String?): RemoteOutcome<Page<AppNotification>> =
        withContext(Dispatchers.IO) {
            safeApiCall.call {
                val dto = api.page(cursor, PAGE_SIZE)
                // The page carries the summary too: keep the bell in step with what the rider sees.
                state.value = NotificationSummary(dto.unreadCount, badgeTargets(dto.showBadgeOn))
                Page(dto.items.map { it.toDomain() }, dto.nextCursor)
            }
        }

    override suspend fun markRead(notificationId: String): RemoteOutcome<Unit> =
        withContext(Dispatchers.IO) {
            safeApiCall.call { api.markRead(notificationId) }.also { requestRefresh() }
        }

    override suspend fun markAllRead(): RemoteOutcome<Unit> = withContext(Dispatchers.IO) {
        val result = safeApiCall.call { api.markAllRead() }
        if (result is DomainResult.Success) state.value = NotificationSummary.EMPTY
        requestRefresh()
        result
    }

    override fun clearBadge(target: BadgeTarget) {
        if (target == BadgeTarget.BELL) return
        val current = state.value
        if (!current.hasDot(target)) return
        state.value = current.copy(showBadgeOn = current.showBadgeOn - target)
        scope.launch { safeApiCall.call { api.clearBadge(target.name) } }
    }

    private companion object {
        const val POLL_INTERVAL_MS = 60_000L
        const val PAGE_SIZE = 20
    }
}
