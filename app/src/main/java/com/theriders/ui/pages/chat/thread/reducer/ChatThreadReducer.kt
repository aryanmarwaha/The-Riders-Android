package com.theriders.ui.pages.chat.thread.reducer

import com.theriders.domain.chat.model.Message
import com.theriders.domain.chat.model.MessageContent
import com.theriders.domain.chat.model.MessageStatus
import com.theriders.domain.chat.usecase.MessageText
import com.theriders.domain.chat.usecase.SendPhotosUseCase
import com.theriders.domain.model.common.RemoteError
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.chat.thread.contract.AttachState
import com.theriders.ui.pages.chat.thread.contract.AttachTab
import com.theriders.ui.pages.chat.thread.contract.ChatThreadAction
import com.theriders.ui.pages.chat.thread.contract.ChatThreadCommand
import com.theriders.ui.pages.chat.thread.contract.ChatThreadEffect
import com.theriders.ui.pages.chat.thread.contract.ChatThreadIntent
import com.theriders.ui.pages.chat.thread.contract.ChatThreadResult
import com.theriders.ui.pages.chat.thread.contract.ChatThreadState
import com.theriders.ui.pages.chat.thread.contract.ComposerState
import com.theriders.ui.pages.chat.thread.contract.ThreadSheet
import java.time.Duration
import javax.inject.Inject

private typealias ThreadReduction = Reduction<ChatThreadState, ChatThreadCommand, ChatThreadEffect>

/**
 * Pure state machine of a conversation. Sending only queues commands: the message shows up through the cache
 * (Room) like any other, so the reducer never fakes list contents.
 */
class ChatThreadReducer @Inject constructor() :
    Reducer<ChatThreadState, ChatThreadAction, ChatThreadCommand, ChatThreadEffect> {

    override fun reduce(state: ChatThreadState, action: ChatThreadAction): ThreadReduction =
        when (action) {
            is ChatThreadIntent -> intent(state, action)
            is ChatThreadResult -> result(state, action)
        }

    private fun intent(state: ChatThreadState, intent: ChatThreadIntent): ThreadReduction {
        val id = state.conversationId
        return when (intent) {
            is ChatThreadIntent.Opened -> ThreadReduction(
                state.copy(conversationId = intent.conversationId, isSyncing = true),
                commands = listOf(
                    ChatThreadCommand.Observe(intent.conversationId, state.windowSize),
                    ChatThreadCommand.Sync(intent.conversationId),
                ),
            )

            ChatThreadIntent.BackClicked -> ThreadReduction(
                state,
                effects = listOf(ChatThreadEffect.Close)
            )

            ChatThreadIntent.InfoClicked -> ThreadReduction(
                state,
                effects = listOf(ChatThreadEffect.OpenInfo(id))
            )

            ChatThreadIntent.RetryLoad -> ThreadReduction(
                state.copy(isSyncing = true, syncError = null),
                commands = listOf(ChatThreadCommand.Sync(id)),
            )

            ChatThreadIntent.ScrolledNearTop -> {
                if (state.isLoadingOlder || state.messages.size < state.windowSize && state.reachedStart) {
                    ThreadReduction(state)
                } else {
                    val window = state.windowSize + ChatThreadState.PAGE
                    val commands = buildList {
                        add(ChatThreadCommand.Observe(id, window))
                        if (!state.reachedStart) add(ChatThreadCommand.LoadOlder(id))
                    }
                    ThreadReduction(
                        state.copy(
                            windowSize = window,
                            isLoadingOlder = !state.reachedStart
                        ), commands = commands
                    )
                }
            }

            is ChatThreadIntent.NewestVisible -> {
                val messageId = intent.messageId
                val newer = state.lastMarkedRead == null || messageId > state.lastMarkedRead
                if (messageId.startsWith(Message.LOCAL_ID_PREFIX) || !newer) ThreadReduction(state)
                else ThreadReduction(
                    state.copy(lastMarkedRead = messageId),
                    commands = listOf(ChatThreadCommand.MarkRead(id, messageId)),
                )
            }

            // ---------------------------------------------------------------- composer

            is ChatThreadIntent.TextChanged -> {
                val typedNow =
                    intent.text.isNotBlank() && intent.text.length > state.composer.text.length &&
                            state.composer.editing == null &&
                            Duration.between(state.lastTypingSentAt, intent.at) >= TYPING_THROTTLE
                ThreadReduction(
                    state.copy(
                        composer = state.composer.copy(text = intent.text.take(MessageText.MAX_TEXT_LENGTH)),
                        lastTypingSentAt = if (typedNow) intent.at else state.lastTypingSentAt,
                    ),
                    commands = if (typedNow) listOf(ChatThreadCommand.SendTyping(id)) else emptyList(),
                )
            }

            ChatThreadIntent.SendClicked -> {
                val text = MessageText.normalize(state.composer.text)
                val editing = state.composer.editing
                when {
                    text == null || !state.canWrite -> ThreadReduction(state)
                    editing != null -> ThreadReduction(
                        state.copy(composer = ComposerState()),
                        commands = if (text == editing.copyableText) emptyList()
                        else listOf(ChatThreadCommand.Edit(id, editing.id, text)),
                    )

                    else -> ThreadReduction(
                        state.copy(composer = ComposerState()),
                        commands = listOf(
                            ChatThreadCommand.SendText(
                                id,
                                text,
                                state.composer.replyTo?.id
                            )
                        ),
                        effects = listOf(ChatThreadEffect.ScrollToBottom),
                    )
                }
            }

            ChatThreadIntent.CancelComposerMode -> ThreadReduction(
                state.copy(
                    composer = if (state.composer.editing != null) ComposerState()
                    else state.composer.copy(replyTo = null),
                )
            )

            ChatThreadIntent.AttachClicked -> if (!state.canWrite) ThreadReduction(state) else ThreadReduction(
                state.copy(sheet = ThreadSheet.Attach),
            )

            // ---------------------------------------------------------------- messages

            is ChatThreadIntent.LongPressed -> {
                val message = state.message(intent.messageId)
                if (message == null || message.isDeleted || message.content is MessageContent.System && !state.isAdmin) {
                    ThreadReduction(state)
                } else {
                    ThreadReduction(state.copy(sheet = ThreadSheet.Actions(intent.messageId)))
                }
            }

            is ChatThreadIntent.FailedMessageClicked -> ThreadReduction(
                state.copy(
                    sheet = ThreadSheet.Actions(
                        intent.messageId
                    )
                )
            )

            is ChatThreadIntent.RideClicked -> ThreadReduction(
                state,
                effects = listOf(ChatThreadEffect.OpenRide(intent.rideId))
            )

            is ChatThreadIntent.PhotoClicked -> ThreadReduction(
                state.copy(
                    sheet = ThreadSheet.PhotoViewer(
                        intent.messageId,
                        intent.index
                    )
                )
            )

            is ChatThreadIntent.ReplyPreviewClicked -> ThreadReduction(
                state,
                effects = listOf(ChatThreadEffect.ScrollToMessage(intent.messageId))
            )

            ChatThreadIntent.PinnedBannerClicked -> {
                val pins = state.pinnedIds
                if (pins.isEmpty()) ThreadReduction(state)
                else {
                    val index = state.pinnedIndex.coerceIn(0, pins.lastIndex)
                    // Newest pin first, then cycle backwards through older ones.
                    val target = pins[pins.lastIndex - index]
                    ThreadReduction(
                        state.copy(pinnedIndex = (index + 1) % pins.size),
                        effects = listOf(ChatThreadEffect.ScrollToMessage(target)),
                    )
                }
            }

            // ---------------------------------------------------------------- actions sheet

            ChatThreadIntent.ReplyChosen -> withSheetMessage(state) { message ->
                ThreadReduction(
                    state.copy(
                        sheet = null,
                        composer = ComposerState(text = state.composer.text, replyTo = message)
                    )
                )
            }

            ChatThreadIntent.ProfileChosen -> withSheetMessage(state) { message ->
                val sender = message.sender?.takeUnless { message.isMine }
                ThreadReduction(
                    state.copy(sheet = null),
                    effects = listOfNotNull(sender?.let { ChatThreadEffect.OpenRider(it.userId) }),
                )
            }

            ChatThreadIntent.CopyChosen -> withSheetMessage(state) { message ->
                ThreadReduction(
                    state.copy(sheet = null),
                    effects = listOfNotNull(message.copyableText?.let(ChatThreadEffect::CopyText)),
                )
            }

            ChatThreadIntent.EditChosen -> withSheetMessage(state) { message ->
                if (!message.isEditable) ThreadReduction(state.copy(sheet = null))
                else ThreadReduction(
                    state.copy(
                        sheet = null,
                        composer = ComposerState(
                            text = message.copyableText.orEmpty(),
                            editing = message
                        )
                    ),
                )
            }

            ChatThreadIntent.PinToggleChosen -> withSheetMessage(state) { message ->
                if (!state.isAdmin || message.isLocal) ThreadReduction(state.copy(sheet = null))
                else ThreadReduction(
                    state.copy(sheet = null),
                    commands = listOf(
                        ChatThreadCommand.SetPinned(
                            id,
                            message.id,
                            pinned = message.id !in state.pinnedIds
                        )
                    ),
                )
            }

            ChatThreadIntent.DeleteChosen -> withSheetMessage(state) { message ->
                ThreadReduction(state.copy(sheet = ThreadSheet.ConfirmDelete(message.id)))
            }

            ChatThreadIntent.DeleteConfirmed -> {
                val messageId = (state.sheet as? ThreadSheet.ConfirmDelete)?.messageId
                if (messageId == null) ThreadReduction(state)
                else ThreadReduction(
                    state.copy(
                        sheet = null,
                        composer = if (state.composer.editing?.id == messageId || state.composer.replyTo?.id == messageId) ComposerState()
                        else state.composer,
                    ),
                    commands = listOf(ChatThreadCommand.Delete(id, messageId)),
                )
            }

            ChatThreadIntent.RetryChosen -> withSheetMessage(state) { message ->
                ThreadReduction(
                    state.copy(sheet = null),
                    commands = listOfNotNull(message.clientMessageId?.takeIf { message.status == MessageStatus.FAILED }
                        ?.let(ChatThreadCommand::Retry)),
                )
            }

            ChatThreadIntent.DiscardChosen -> withSheetMessage(state) { message ->
                ThreadReduction(
                    state.copy(sheet = null),
                    commands = listOfNotNull(message.clientMessageId?.takeIf { message.status == MessageStatus.FAILED }
                        ?.let(ChatThreadCommand::Discard)),
                )
            }

            ChatThreadIntent.SheetDismissed -> ThreadReduction(state.copy(sheet = null))

            // ---------------------------------------------------------------- attach sheet

            is ChatThreadIntent.AttachTabSelected -> {
                val next = state.copy(attach = state.attach.copy(tab = intent.tab))
                val needRides =
                    intent.tab == AttachTab.RIDE && state.attach.rides == null && !state.attach.ridesLoading
                ThreadReduction(
                    if (needRides) next.copy(
                        attach = next.attach.copy(
                            ridesLoading = true,
                            ridesError = null
                        )
                    ) else next,
                    commands = if (needRides) listOf(ChatThreadCommand.LoadShareableRides) else emptyList(),
                )
            }

            ChatThreadIntent.RetryRides -> ThreadReduction(
                state.copy(attach = state.attach.copy(ridesLoading = true, ridesError = null)),
                commands = listOf(ChatThreadCommand.LoadShareableRides),
            )

            is ChatThreadIntent.PhotosPicked -> {
                val room =
                    SendPhotosUseCase.MAX_PHOTOS - state.attach.photos.size - state.attach.preparing
                val uris = intent.uris.take(room.coerceAtLeast(0))
                if (uris.isEmpty()) ThreadReduction(state)
                else ThreadReduction(
                    state.copy(attach = state.attach.copy(preparing = state.attach.preparing + uris.size)),
                    commands = listOf(ChatThreadCommand.PreparePhotos(uris)),
                )
            }

            is ChatThreadIntent.PhotoRemoved -> {
                val photo = state.attach.photos.getOrNull(intent.index)
                if (photo == null) ThreadReduction(state)
                else ThreadReduction(
                    state.copy(attach = state.attach.copy(photos = state.attach.photos - photo)),
                    commands = listOf(ChatThreadCommand.DiscardPhotos(listOf(photo))),
                )
            }

            is ChatThreadIntent.CaptionChanged -> ThreadReduction(
                state.copy(attach = state.attach.copy(caption = intent.caption.take(MessageText.MAX_TEXT_LENGTH))),
            )

            ChatThreadIntent.SendPhotosClicked -> {
                val photos = state.attach.photos
                if (photos.isEmpty() || state.attach.preparing > 0 || !state.canWrite) ThreadReduction(
                    state
                )
                else ThreadReduction(
                    state.copy(sheet = null, attach = AttachState(rides = state.attach.rides)),
                    commands = listOf(
                        ChatThreadCommand.SendPhotos(
                            id,
                            photos,
                            state.attach.caption
                        )
                    ),
                    effects = listOf(ChatThreadEffect.ScrollToBottom),
                )
            }

            is ChatThreadIntent.RideSelected -> ThreadReduction(
                state.copy(
                    attach = state.attach.copy(
                        selectedRideId = intent.rideId
                    )
                )
            )

            ChatThreadIntent.ShareRideClicked -> {
                val rideId = state.attach.selectedRideId
                if (rideId == null || !state.canWrite) ThreadReduction(state)
                else ThreadReduction(
                    state.copy(
                        sheet = null,
                        attach = state.attach.copy(selectedRideId = null, tab = AttachTab.PHOTOS)
                    ),
                    commands = listOf(ChatThreadCommand.ShareRide(id, rideId)),
                    effects = listOf(ChatThreadEffect.ScrollToBottom),
                )
            }
        }
    }

    private fun result(state: ChatThreadState, result: ChatThreadResult): ThreadReduction =
        when (result) {
            is ChatThreadResult.ConversationChanged -> ThreadReduction(
                state.copy(
                    conversation = result.conversation,
                    conversationLoaded = true,
                    pinnedIndex = state.pinnedIndex.coerceAtMost(
                        (result.conversation?.pinnedMessageIds?.size ?: 1) - 1
                    ).coerceAtLeast(0),
                )
            )

            is ChatThreadResult.MessagesChanged -> {
                // Keep the composer's reply/edit targets pointing at the latest version of their message.
                val byId = result.messages.associateBy { it.id }
                val composer = state.composer.copy(
                    replyTo = state.composer.replyTo?.let { byId[it.id] ?: it },
                    editing = state.composer.editing?.let { byId[it.id] ?: it }
                        ?.takeUnless { it.isDeleted },
                )
                ThreadReduction(state.copy(messages = result.messages, composer = composer))
            }

            is ChatThreadResult.MembersChanged -> ThreadReduction(state.copy(members = result.members))
            is ChatThreadResult.TypingChanged -> ThreadReduction(state.copy(typing = result.typing))
            is ChatThreadResult.ConnectionChanged -> ThreadReduction(state.copy(connection = result.connection))

            is ChatThreadResult.Synced -> {
                val error = result.error
                when {
                    error == RemoteError.NotFound -> ThreadReduction(
                        state.copy(isSyncing = false, syncError = error),
                        effects = listOf(ChatThreadEffect.ShowError(error), ChatThreadEffect.Close),
                    )

                    else -> ThreadReduction(state.copy(isSyncing = false, syncError = error))
                }
            }

            is ChatThreadResult.OlderLoaded -> ThreadReduction(
                state.copy(
                    isLoadingOlder = false,
                    reachedStart = result.reachedStart ?: state.reachedStart
                ),
            )

            is ChatThreadResult.PhotoPrepared -> {
                val attach = state.attach.copy(
                    preparing = (state.attach.preparing - 1).coerceAtLeast(0),
                    photos = result.photo?.let { state.attach.photos + it } ?: state.attach.photos,
                )
                ThreadReduction(
                    state.copy(attach = attach),
                    effects = if (result.photo == null) listOf(ChatThreadEffect.PhotoUnreadable) else emptyList(),
                )
            }

            is ChatThreadResult.RidesLoaded -> ThreadReduction(
                state.copy(
                    attach = state.attach.copy(
                        rides = result.rides ?: state.attach.rides,
                        ridesLoading = false,
                        ridesError = result.error,
                        selectedRideId = state.attach.selectedRideId
                            ?: result.rides?.firstOrNull()?.id,
                    ),
                )
            )

            is ChatThreadResult.ActionFailed -> ThreadReduction(
                state,
                effects = listOf(ChatThreadEffect.ShowError(result.error))
            )
        }

    private inline fun withSheetMessage(
        state: ChatThreadState,
        block: (Message) -> ThreadReduction
    ): ThreadReduction {
        val messageId = (state.sheet as? ThreadSheet.Actions)?.messageId
        val message = state.message(messageId) ?: return ThreadReduction(state.copy(sheet = null))
        return block(message)
    }

    private companion object {
        val TYPING_THROTTLE: Duration = Duration.ofSeconds(3)
    }
}
