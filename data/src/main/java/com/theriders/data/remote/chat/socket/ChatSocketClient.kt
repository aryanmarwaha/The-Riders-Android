package com.theriders.data.remote.chat.socket

import com.theriders.data.buildconfig.NetworkConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/**
 * One STOMP-over-WebSocket connection to the backend's `/ws` (API.md §5.13). Connects, subscribes to the user's
 * chat queue, keeps heart-beats, and reports what happens as [Event]s. It never reconnects by itself —
 * [com.theriders.data.persistance.chatDataBase.manager.ChatSyncManager] decides when to (backoff, app in foreground, logged in).
 *
 * The access token travels only in the CONNECT frame and is never logged.
 */

interface ChatSocketClient {
    sealed interface Event {
        data object Connected : Event

        /** @param authRejected the server refused the token (ERROR frame before CONNECTED). */
        data class Closed(val authRejected: Boolean) : Event

        data class Message(val body: String) : Event
    }

    val events: SharedFlow<Event>

    fun isConnected(): Boolean
    fun connect(accessToken: String)
    fun disconnect()
    fun sendTyping(conversationId: String)

    @Singleton
    class Impl @Inject constructor(
        client: OkHttpClient,
        config: NetworkConfig,
    ) : ChatSocketClient {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val mutableEvents = MutableSharedFlow<Event>(extraBufferCapacity = 256)
        override val events: SharedFlow<Event> = mutableEvents.asSharedFlow()

        // Long-lived socket: no read timeout (STOMP heart-beats detect dead links instead).
        private val socketClient: OkHttpClient = client.newBuilder()
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .build()

        private val url: String = config.baseUrl.trimEnd('/')
            .replaceFirst(Regex("^http", RegexOption.IGNORE_CASE), "ws") + "/ws"

        @Volatile
        private var socket: WebSocket? = null

        @Volatile
        private var connected = false

        @Volatile
        private var lastReceivedAt = 0L
        private var heartbeatJob: Job? = null

        override fun isConnected(): Boolean = connected

        /** Opens a new connection (closing any previous one) with [accessToken]. */
        @Synchronized
        override fun connect(accessToken: String) {
            closeSocket()
            val listener = Listener(accessToken)
            socket = socketClient.newWebSocket(
                Request.Builder().url(url).build(), listener
            )
        }

        @Synchronized
        override fun disconnect() {
            socket?.let { ws ->
                if (connected) ws.send(StompFrame(StompFrame.DISCONNECT).encode())
                ws.close(NORMAL_CLOSURE, null)
            }
            closeSocket()
        }

        /** Fire-and-forget; dropped while not connected. */
        override fun sendTyping(conversationId: String) {
            if (!connected) return
            socket?.send(
                StompFrame(
                    StompFrame.SEND,
                    mapOf(
                        "destination" to "/app/conversations/$conversationId/typing",
                        "content-type" to "application/json"
                    ),
                    body = "{}",
                ).encode()
            )
        }

        private fun closeSocket() {
            heartbeatJob?.cancel()
            heartbeatJob = null
            connected = false
            socket = null
        }

        private inner class Listener(private val accessToken: String) : WebSocketListener() {

            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (!isCurrent(webSocket)) return
                lastReceivedAt = System.currentTimeMillis()
                webSocket.send(
                    StompFrame(
                        StompFrame.CONNECT,
                        mapOf(
                            "accept-version" to "1.2",
                            "heart-beat" to "$HEARTBEAT_MS,$HEARTBEAT_MS",
                            "Authorization" to "Bearer $accessToken",
                        ),
                    ).encode()
                )
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (!isCurrent(webSocket)) return
                lastReceivedAt = System.currentTimeMillis()
                StompFrame.decodeAll(text).forEach { frame ->
                    when (frame.command) {
                        StompFrame.CONNECTED -> {
                            connected = true
                            webSocket.send(
                                StompFrame(
                                    StompFrame.SUBSCRIBE,
                                    mapOf(
                                        "id" to "chat-0",
                                        "destination" to QUEUE,
                                        "ack" to "auto"
                                    ),
                                ).encode()
                            )
                            startHeartbeats(webSocket, frame.headers["heart-beat"])
                            mutableEvents.tryEmit(Event.Connected)
                        }

                        StompFrame.MESSAGE -> mutableEvents.tryEmit(Event.Message(frame.body))

                        StompFrame.ERROR -> {
                            val authRejected = !connected
                            webSocket.close(NORMAL_CLOSURE, null)
                            finish(webSocket, authRejected)
                        }
                    }
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(NORMAL_CLOSURE, null)
                finish(webSocket, authRejected = false)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) =
                finish(webSocket, authRejected = false)

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) =
                finish(webSocket, authRejected = response?.code == 401)

            private fun isCurrent(webSocket: WebSocket) = socket === webSocket
            private fun finish(webSocket: WebSocket, authRejected: Boolean) {
                synchronized(this@Impl) {
                    if (!isCurrent(webSocket)) return
                    closeSocket()
                }
                mutableEvents.tryEmit(Event.Closed(authRejected))
            }
        }

        /** Sends our heart-beats and closes the socket when the server goes quiet for too long. */
        private fun startHeartbeats(webSocket: WebSocket, serverHeader: String?) {
            val (serverSends, serverWants) = serverHeader?.split(',')
                ?.mapNotNull { it.trim().toLongOrNull() }
                ?.takeIf { it.size == 2 }?.let { it[0] to it[1] } ?: (0L to 0L)
            val sendEvery = if (serverWants == 0L) 0L else maxOf(HEARTBEAT_MS, serverWants)
            val expectEvery = if (serverSends == 0L) 0L else maxOf(HEARTBEAT_MS, serverSends)
            heartbeatJob?.cancel()
            heartbeatJob = scope.launch {
                val tick =
                    listOf(sendEvery, expectEvery).filter { it > 0 }.minOrNull() ?: return@launch
                while (isActive) {
                    delay(tick.milliseconds)
                    if (sendEvery > 0) webSocket.send("\n")
                    if (expectEvery > 0 && System.currentTimeMillis() - lastReceivedAt > expectEvery * 5 / 2) {
                        webSocket.cancel() // → onFailure → Closed
                        return@launch
                    }
                }
            }
        }

        private companion object {
            const val QUEUE = "/user/queue/chat"
            const val HEARTBEAT_MS = 10_000L
            const val NORMAL_CLOSURE = 1000
        }
    }
}
