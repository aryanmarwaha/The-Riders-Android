package com.theriders.data.persistance.chatDataBase.manager

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.theriders.data.remote.chat.ChatMessageDto
import com.theriders.data.remote.chat.ChatSocketEventDto
import com.theriders.data.remote.chat.ConversationChangeDto
import com.theriders.data.remote.chat.MemberChangeDto
import com.theriders.data.remote.chat.ReadMarkerDto
import com.theriders.data.remote.chat.TypingDto
import com.theriders.data.repository.user.PushRegistrationRepositoryImpl
import com.theriders.data.persistance.chatDataBase.dao.ChatDaoWrapper
import com.theriders.data.remote.chat.socket.ChatSocketClient
import com.theriders.data.persistance.dataStore.auth.SessionTokenSource
import com.theriders.data.repository.user.UserSessionRepositoryImpl
import com.theriders.domain.chat.model.ConnectionState
import com.theriders.domain.chat.model.TypingUser
import com.theriders.domain.chat.repository.ChatRealtime
import com.theriders.domain.model.session.SessionState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.time.Instant
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

/**
 * App-scoped sync engine for chat (the [ChatRealtime] the domain sees):
 * - keeps one STOMP connection while a user is logged in, the app is in the foreground and there is a network,
 *   reconnecting with exponential backoff (1 s → 30 s, jittered);
 * - applies realtime events to the cache ([ChatDaoWrapper]);
 * - after every (re)connect refreshes the inbox and catches up the open chat over REST (events aren't replayed);
 * - holds ephemeral typing state;
 * - clears the cache when the account changes and registers the push token on login.
 */


@Singleton
class ChatSyncManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val socket: ChatSocketClient,
    private val store: ChatDaoWrapper,
    private val remote: ChatRemoteSync,
    private val session: UserSessionRepositoryImpl,
    private val tokens: SessionTokenSource,
    private val json: Json,
    private val push: PushRegistrationRepositoryImpl,
) : ChatRealtime {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val started = AtomicBoolean(false)

    private val mutableConnection = MutableStateFlow(ConnectionState.OFFLINE)
    override val connection: StateFlow<ConnectionState> = mutableConnection.asStateFlow()

    private val typing = MutableStateFlow<Map<String, List<TypingUser>>>(emptyMap())
    private val openConversation = MutableStateFlow<String?>(null)
    private val foreground = MutableStateFlow(false)
    private val online = MutableStateFlow(true)

    @Volatile
    private var wantConnected = false
    private var reconnectJob: Job? = null
    private var attempts = 0

    /** Called once from Application.onCreate. */
    fun start() {
        if (!started.compareAndSet(false, true)) return
        watchNetwork()
        scope.launch(Dispatchers.Main) {
            ProcessLifecycleOwner.get().lifecycle.currentStateFlow
                .map { it.isAtLeast(Lifecycle.State.STARTED) }
                .distinctUntilChanged()
                .collect { foreground.value = it }
        }
        scope.launch { watchAccount() }
        scope.launch {
            combine(session.sessionState, foreground, online) { state, fg, net ->
                Triple(state is SessionState.LoggedIn, fg, net)
            }.distinctUntilChanged().collect { (loggedIn, fg, net) ->
                wantConnected = loggedIn && fg && net
                when {
                    wantConnected -> ensureConnected()
                    else -> {
                        reconnectJob?.cancel()
                        socket.disconnect()
                        store.dao.markAllOutOfSync()
                        mutableConnection.value = ConnectionState.OFFLINE
                    }
                }
            }
        }
        scope.launch { socket.events.collect { onSocketEvent(it) } }
        scope.launch { expireTyping() }
    }

    // ---------------------------------------------------------------- ChatRealtime

    override fun observeTyping(conversationId: String): Flow<List<TypingUser>> =
        typing.map { it[conversationId].orEmpty() }.distinctUntilChanged()

    override fun sendTyping(conversationId: String) = socket.sendTyping(conversationId)

    override fun setOpenConversation(conversationId: String) {
        openConversation.value = conversationId
    }

    override fun closeConversation(conversationId: String) {
        openConversation.compareAndSet(conversationId, null)
    }

    override fun observeUnreadTotal(): Flow<Int> = store.dao.observeUnreadTotal()

    override fun isShowing(conversationId: String): Boolean =
        foreground.value && openConversation.value == conversationId

    /** When the socket isn't live, pull the news over REST so the app is current when opened. */
    override fun onPushReceived(conversationId: String?) {
        if (socket.isConnected()) return
        scope.launch {
            remote.refreshInbox()
            if (conversationId != null && openConversation.value == conversationId) remote.syncConversation(
                conversationId
            )
        }
    }

    // ---------------------------------------------------------------- connection

    private fun ensureConnected() {
        if (socket.isConnected() || reconnectJob?.isActive == true) return
        reconnectJob = scope.launch {
            mutableConnection.value = ConnectionState.CONNECTING
            val token = withContext(Dispatchers.IO) { tokens.currentToken() }
            if (token == null) {
                // Expired session: the next API call sends the user to login.
                mutableConnection.value = ConnectionState.OFFLINE
                return@launch
            }
            socket.connect(token)
        }
    }

    private suspend fun onSocketEvent(event: ChatSocketClient.Event) {
        when (event) {
            ChatSocketClient.Event.Connected -> {
                attempts = 0
                mutableConnection.value = ConnectionState.LIVE
                store.dao.markAllOutOfSync()
                scope.launch {
                    remote.refreshInbox()
                    openConversation.value?.let { remote.syncConversation(it) }
                }
            }

            is ChatSocketClient.Event.Closed -> {
                store.dao.markAllOutOfSync()
                typing.value = emptyMap()
                if (!wantConnected) {
                    mutableConnection.value = ConnectionState.OFFLINE
                    return
                }
                mutableConnection.value =
                    if (online.value) ConnectionState.CONNECTING else ConnectionState.OFFLINE
                scheduleReconnect()
            }

            is ChatSocketClient.Event.Message -> runCatching {
                apply(
                    json.decodeFromString(
                        ChatSocketEventDto.serializer(),
                        event.body
                    )
                )
            }
        }
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val base =
                (INITIAL_BACKOFF_MS shl attempts.coerceAtMost(5)).coerceAtMost(MAX_BACKOFF_MS)
            attempts++
            delay(base / 2 + Random.nextLong(base / 2 + 1))
            if (!wantConnected) return@launch
            val token = withContext(Dispatchers.IO) { tokens.currentToken() }
            if (token == null) {
                mutableConnection.value = ConnectionState.OFFLINE
                return@launch
            }
            socket.connect(token)
        }
    }

    private fun watchNetwork() {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return
        online.value = manager.activeNetwork != null
        manager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                online.value = true
                // Back online: try now instead of waiting out the backoff.
                attempts = 0
            }

            override fun onLost(network: Network) {
                online.value = manager.activeNetwork != null
            }
        })
    }

    /** Another account (or none) → the cached chats belong to someone else. */
    private suspend fun watchAccount() {
        var lastUserId: String? = null
        var first = true
        session.sessionState
            .map { (it as? SessionState.LoggedIn)?.session?.userId }
            .distinctUntilChanged()
            .collect { userId ->
                if (!first && userId != lastUserId && lastUserId != null) store.clearAll()
                if (first && userId == null) store.clearAll()
                first = false
                if (userId != null) {
                    lastUserId = userId
                    // Logged in (or app start while logged in): make sure pushes reach this phone.
                    scope.launch { push.registerCurrentToken() }
                }
            }
    }

    // ---------------------------------------------------------------- events

    private suspend fun apply(event: ChatSocketEventDto) {
        val conversationId = event.conversationId
        val payload = event.payload ?: return
        when (event.type) {
            "message.created" -> {
                val message = decode(ChatMessageDto.serializer(), payload)
                store.applyServerMessage(
                    message,
                    live = true,
                    countUnread = !isShowing(message.conversationId)
                )
                // The sender stopped typing once the message is out.
                message.senderId?.let { dropTyping(message.conversationId, it) }
            }

            "message.updated", "message.deleted" ->
                store.applyServerMessage(decode(ChatMessageDto.serializer(), payload), live = true)

            "conversation.updated" -> store.applyConversationChange(
                decode(
                    ConversationChangeDto.serializer(),
                    payload
                )
            )

            // Fetch the full chat (role, unread, last message) for a chat we were just added to.
            "conversation.added" -> conversationId?.let { id ->
                scope.launch {
                    remote.syncConversation(
                        id
                    )
                }
            }

            "conversation.removed" -> conversationId?.let { store.removeConversation(it) }

            "member.changed" -> if (conversationId != null) {
                val change = decode(MemberChangeDto.serializer(), payload)
                store.saveMembers(conversationId, change.upserted, replaceAll = false)
                store.removeMembers(conversationId, change.removed)
                store.updateMemberCount(conversationId, change.memberCount)
                val me = store.myUserId()
                change.upserted.firstOrNull { it.userId == me }?.role?.let {
                    store.setMyRole(
                        conversationId,
                        it
                    )
                }
            }

            "read.updated" -> if (conversationId != null) {
                val marker = decode(ReadMarkerDto.serializer(), payload)
                val messageId = marker.lastReadMessageId ?: return
                store.dao.setMemberRead(conversationId, marker.userId, messageId)
                // My own marker moved on another device → that chat is read here too.
                if (marker.userId == store.myUserId()) store.dao.clearUnread(conversationId)
            }

            "typing" -> if (conversationId != null) {
                val dto = decode(TypingDto.serializer(), payload)
                if (dto.userId == store.myUserId()) return
                val until = dto.until?.let { runCatching { Instant.parse(it) }.getOrNull() }
                    ?: Instant.now().plusSeconds(TYPING_SECONDS)
                val name = store.dao.memberName(conversationId, dto.userId)
                typing.update { all ->
                    val others = all[conversationId].orEmpty().filter { it.userId != dto.userId }
                    all + (conversationId to others + TypingUser(dto.userId, name, until))
                }
            }
        }
    }

    private fun <T> decode(serializer: KSerializer<T>, element: JsonElement): T =
        json.decodeFromJsonElement(serializer, element)

    private fun dropTyping(conversationId: String, userId: String) = typing.update { all ->
        val left = all[conversationId].orEmpty().filter { it.userId != userId }
        if (left.isEmpty()) all - conversationId else all + (conversationId to left)
    }

    private suspend fun expireTyping() {
        while (scope.isActive) {
            delay(1_000.milliseconds)
            val now = Instant.now()
            typing.update { all ->
                all.mapValues { (_, users) -> users.filter { it.until.isAfter(now) } }
                    .filterValues { it.isNotEmpty() }
            }
        }
    }

    private companion object {
        const val INITIAL_BACKOFF_MS = 1_000L
        const val MAX_BACKOFF_MS = 30_000L
        const val TYPING_SECONDS = 6L
    }
}
