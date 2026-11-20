package com.theriders.domain.chat.repository

import com.theriders.domain.chat.model.ChatCandidate
import com.theriders.domain.chat.model.ChatEdit
import com.theriders.domain.chat.model.ChatMember
import com.theriders.domain.chat.model.ChatRole
import com.theriders.domain.chat.model.ConnectionState
import com.theriders.domain.chat.model.Conversation
import com.theriders.domain.chat.model.Message
import com.theriders.domain.chat.model.OutgoingPhoto
import com.theriders.domain.chat.model.ShareableRide
import com.theriders.domain.chat.model.TypingUser
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import kotlinx.coroutines.flow.StateFlow

/**
 * Chats and messages. Every `observe*` flow reads the local cache (Room); network results and live events are
 * written to the cache, never handed out directly, so screens open instantly and work offline.
 */
interface ChatRepository {

    fun observeInbox(): Flow<List<Conversation>>

    fun observeConversation(conversationId: String): Flow<Conversation?>

    /** The newest [limit] messages (oldest first), growing as older pages are loaded. */
    fun observeMessages(conversationId: String, limit: Int): Flow<List<Message>>

    /** Refreshes the inbox (first page). */
    suspend fun refreshInbox(): RemoteOutcome<Unit>

    /** Fetches the chat and every message newer than the cached ones. */
    suspend fun syncConversation(conversationId: String): RemoteOutcome<Unit>

    /** Loads the page before the oldest cached message. @return true when the start of the chat was reached. */
    suspend fun loadOlder(conversationId: String): RemoteOutcome<Boolean>

    /** Shows the message at once (SENDING) and queues it; delivery survives process death. */
    suspend fun sendText(conversationId: String, text: String, replyToMessageId: String?)

    suspend fun sendPhotos(conversationId: String, photos: List<OutgoingPhoto>, caption: String?)

    suspend fun shareRide(conversationId: String, rideId: String, comment: String?)

    /** Re-queues a FAILED message. */
    suspend fun retry(clientMessageId: String)

    /** Drops a FAILED message from this phone. */
    suspend fun discard(clientMessageId: String)

    suspend fun edit(conversationId: String, messageId: String, text: String): RemoteOutcome<Unit>

    suspend fun delete(conversationId: String, messageId: String): RemoteOutcome<Unit>

    suspend fun setPinned(
        conversationId: String,
        messageId: String,
        pinned: Boolean
    ): RemoteOutcome<Unit>

    /** Moves the read marker forward (local unread count drops immediately). */
    suspend fun markRead(conversationId: String, messageId: String)

    /** The viewer's upcoming rides (organizing or going), for "Share a ride". */
    suspend fun shareableRides(): RemoteOutcome<List<ShareableRide>>

    /** Rides linked to this chat. */
    suspend fun ridesOfChat(conversationId: String): RemoteOutcome<List<RideSummary>>

    suspend fun updateChat(conversationId: String, edit: ChatEdit): RemoteOutcome<Unit>

    /** Downscales a picked image (content URI) into an app-private JPEG ready to send. Null if unreadable. */
    suspend fun preparePhoto(sourceUri: String): OutgoingPhoto?

    /** Deletes a prepared photo that won't be sent. */
    suspend fun discardPhoto(photo: OutgoingPhoto)
}

/** Members of a chat. */
interface ChatMembersRepository {

    fun observeMembers(conversationId: String): Flow<List<ChatMember>>

    /** Fetches all members (paged on the server) into the cache. */
    suspend fun refreshMembers(conversationId: String): RemoteOutcome<Unit>

    suspend fun addMembers(conversationId: String, userIds: List<String>): RemoteOutcome<Int>

    suspend fun removeMember(conversationId: String, userId: String): RemoteOutcome<Unit>

    /** [ChatRole.OWNER] transfers ownership (the viewer becomes ADMIN). */
    suspend fun changeRole(
        conversationId: String,
        userId: String,
        role: ChatRole
    ): RemoteOutcome<Unit>

    suspend fun leave(conversationId: String): RemoteOutcome<Unit>

    suspend fun archive(conversationId: String): RemoteOutcome<Unit>

    /** Mutes this chat's pushes for the viewer until [until]; null unmutes. */
    suspend fun setMuted(conversationId: String, until: Instant?): RemoteOutcome<Unit>

    suspend fun searchRiders(query: String): RemoteOutcome<List<ChatCandidate>>

    /** Riders the viewer rode with who aren't members yet. */
    suspend fun suggestions(conversationId: String): RemoteOutcome<List<ChatCandidate>>
}

/** The live link (WebSocket) and ephemeral state that never goes to the cache. */
interface ChatRealtime {

    val connection: StateFlow<ConnectionState>

    /** Riders typing in [conversationId] (expired entries are dropped). */
    fun observeTyping(conversationId: String): Flow<List<TypingUser>>

    /** Throttled by the caller; ignored while offline. */
    fun sendTyping(conversationId: String)

    /** The chat on screen: kept in sync after reconnects, and its notifications are suppressed. */
    fun setOpenConversation(conversationId: String)

    /** [conversationId] left the screen (no-op if another chat has been opened since). */
    fun closeConversation(conversationId: String)

    /** Total unread across chats (bottom bar badge). */
    fun observeUnreadTotal(): Flow<Int>

    /** True while [conversationId] is on screen with the app in the foreground (no notification needed). */
    fun isShowing(conversationId: String): Boolean

    /** A chat push arrived: refresh the cache when the live link is down. */
    fun onPushReceived(conversationId: String?)
}

/** Push token registration (FCM). */
interface PushRegistrationRepository {

    /** Sends the current token to the backend when logged in (no-op for guests). */
    suspend fun registerCurrentToken()

    suspend fun onNewToken(token: String)

    /** Before logout: removes this phone's token from the account. */
    suspend fun unregister()
}

/**
 * Remembers on this phone whether the notification permission was already asked for, so the system prompt is shown
 * at most once per install (it survives logout; the rider can still enable it in Settings).
 */
interface NotificationPromptRepository {

    suspend fun wasAsked(): Boolean

    suspend fun markAsked()
}
