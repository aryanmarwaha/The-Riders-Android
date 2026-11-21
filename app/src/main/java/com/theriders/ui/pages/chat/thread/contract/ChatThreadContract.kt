package com.theriders.ui.pages.chat.thread.contract

import com.theriders.domain.chat.model.ChatMember
import com.theriders.domain.chat.model.ConnectionState
import com.theriders.domain.chat.model.Conversation
import com.theriders.domain.chat.model.Message
import com.theriders.domain.chat.model.OutgoingPhoto
import com.theriders.domain.chat.model.ShareableRide
import com.theriders.domain.chat.model.TypingUser
import com.theriders.domain.model.common.RemoteError
import java.time.Instant

/**
 * One conversation. Everything visible comes from the cache ([messages] is a window of the newest [windowSize]);
 * the network only fills the cache.
 *
 * @param lastMarkedRead newest message id already reported as read (never moves back).
 */
data class ChatThreadState(
    val conversationId: String = "",
    val conversation: Conversation? = null,
    val conversationLoaded: Boolean = false,
    val messages: List<Message> = emptyList(),
    val members: List<ChatMember> = emptyList(),
    val windowSize: Int = PAGE,
    val isLoadingOlder: Boolean = false,
    val reachedStart: Boolean = false,
    val syncError: RemoteError? = null,
    val isSyncing: Boolean = false,
    val composer: ComposerState = ComposerState(),
    val typing: List<TypingUser> = emptyList(),
    val connection: ConnectionState = ConnectionState.LIVE,
    val pinnedIndex: Int = 0,
    val sheet: ThreadSheet? = null,
    val attach: AttachState = AttachState(),
    val lastMarkedRead: String? = null,
    val lastTypingSentAt: Instant = Instant.EPOCH,
) {
    val canWrite: Boolean get() = conversation != null && !conversation.isArchived && conversation.myRole != null

    val isAdmin: Boolean get() = conversation?.myRole?.isAdmin == true

    /** Pinned ids, newest pin last. */
    val pinnedIds: List<String> get() = conversation?.pinnedMessageIds.orEmpty()

    fun message(id: String?): Message? =
        id?.let { wanted -> messages.firstOrNull { it.id == wanted } }

    companion object {
        const val PAGE = 50
    }
}

/** Text field state: a reply target or a message being edited (never both). */
data class ComposerState(
    val text: String = "",
    val replyTo: Message? = null,
    val editing: Message? = null,
)

sealed interface ThreadSheet {
    data class Actions(val messageId: String) : ThreadSheet
    data object Attach : ThreadSheet
    data class PhotoViewer(val messageId: String, val index: Int) : ThreadSheet
    data class ConfirmDelete(val messageId: String) : ThreadSheet
}

enum class AttachTab { PHOTOS, RIDE }

data class AttachState(
    val tab: AttachTab = AttachTab.PHOTOS,
    val photos: List<OutgoingPhoto> = emptyList(),
    val preparing: Int = 0,
    val caption: String = "",
    val rides: List<ShareableRide>? = null,
    val ridesLoading: Boolean = false,
    val ridesError: RemoteError? = null,
    val selectedRideId: String? = null,
)

sealed interface ChatThreadAction

sealed interface ChatThreadIntent : ChatThreadAction {
    data class Opened(val conversationId: String) : ChatThreadIntent
    data object BackClicked : ChatThreadIntent
    data object InfoClicked : ChatThreadIntent
    data object RetryLoad : ChatThreadIntent
    data object ScrolledNearTop : ChatThreadIntent
    data class NewestVisible(val messageId: String) : ChatThreadIntent

    // Composer
    data class TextChanged(val text: String, val at: Instant) : ChatThreadIntent
    data object SendClicked : ChatThreadIntent
    data object CancelComposerMode : ChatThreadIntent
    data object AttachClicked : ChatThreadIntent

    // Messages
    data class LongPressed(val messageId: String) : ChatThreadIntent
    data class FailedMessageClicked(val messageId: String) : ChatThreadIntent
    data class RideClicked(val rideId: String) : ChatThreadIntent
    data class PhotoClicked(val messageId: String, val index: Int) : ChatThreadIntent
    data class ReplyPreviewClicked(val messageId: String) : ChatThreadIntent
    data object PinnedBannerClicked : ChatThreadIntent

    // Actions sheet
    data object ReplyChosen : ChatThreadIntent
    data object CopyChosen : ChatThreadIntent
    data object EditChosen : ChatThreadIntent
    data object PinToggleChosen : ChatThreadIntent
    data object ProfileChosen : ChatThreadIntent
    data object DeleteChosen : ChatThreadIntent
    data object RetryChosen : ChatThreadIntent
    data object DiscardChosen : ChatThreadIntent
    data object DeleteConfirmed : ChatThreadIntent
    data object SheetDismissed : ChatThreadIntent

    // Attach sheet
    data class AttachTabSelected(val tab: AttachTab) : ChatThreadIntent
    data class PhotosPicked(val uris: List<String>) : ChatThreadIntent
    data class PhotoRemoved(val index: Int) : ChatThreadIntent
    data class CaptionChanged(val caption: String) : ChatThreadIntent
    data object SendPhotosClicked : ChatThreadIntent
    data class RideSelected(val rideId: String) : ChatThreadIntent
    data object ShareRideClicked : ChatThreadIntent
    data object RetryRides : ChatThreadIntent
}

sealed interface ChatThreadResult : ChatThreadAction {
    data class ConversationChanged(val conversation: Conversation?) : ChatThreadResult
    data class MessagesChanged(val messages: List<Message>) : ChatThreadResult
    data class MembersChanged(val members: List<ChatMember>) : ChatThreadResult
    data class TypingChanged(val typing: List<TypingUser>) : ChatThreadResult
    data class ConnectionChanged(val connection: ConnectionState) : ChatThreadResult
    data class Synced(val error: RemoteError?) : ChatThreadResult
    data class OlderLoaded(val reachedStart: Boolean?, val error: RemoteError?) : ChatThreadResult
    data class PhotoPrepared(val photo: OutgoingPhoto?) : ChatThreadResult
    data class RidesLoaded(val rides: List<ShareableRide>?, val error: RemoteError?) :
        ChatThreadResult

    data class ActionFailed(val error: RemoteError) : ChatThreadResult
}

sealed interface ChatThreadCommand {
    data class Observe(val conversationId: String, val windowSize: Int) : ChatThreadCommand
    data class Sync(val conversationId: String) : ChatThreadCommand
    data class LoadOlder(val conversationId: String) : ChatThreadCommand
    data class SendText(
        val conversationId: String,
        val text: String,
        val replyToMessageId: String?
    ) : ChatThreadCommand

    data class Edit(val conversationId: String, val messageId: String, val text: String) :
        ChatThreadCommand

    data class Delete(val conversationId: String, val messageId: String) : ChatThreadCommand
    data class SetPinned(val conversationId: String, val messageId: String, val pinned: Boolean) :
        ChatThreadCommand

    data class Retry(val clientMessageId: String) : ChatThreadCommand
    data class Discard(val clientMessageId: String) : ChatThreadCommand
    data class MarkRead(val conversationId: String, val messageId: String) : ChatThreadCommand
    data class SendTyping(val conversationId: String) : ChatThreadCommand
    data class PreparePhotos(val uris: List<String>) : ChatThreadCommand
    data class DiscardPhotos(val photos: List<OutgoingPhoto>) : ChatThreadCommand
    data class SendPhotos(
        val conversationId: String,
        val photos: List<OutgoingPhoto>,
        val caption: String
    ) : ChatThreadCommand

    data object LoadShareableRides : ChatThreadCommand
    data class ShareRide(val conversationId: String, val rideId: String) : ChatThreadCommand
}

sealed interface ChatThreadEffect {
    data object Close : ChatThreadEffect
    data class OpenInfo(val conversationId: String) : ChatThreadEffect
    data class OpenRide(val rideId: String) : ChatThreadEffect
    data class OpenRider(val userId: String) : ChatThreadEffect
    data class CopyText(val text: String) : ChatThreadEffect
    data class ScrollToMessage(val messageId: String) : ChatThreadEffect
    data object ScrollToBottom : ChatThreadEffect
    data class ShowError(val error: RemoteError) : ChatThreadEffect
    data object PhotoUnreadable : ChatThreadEffect
}
