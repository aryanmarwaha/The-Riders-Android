package com.theriders.ui.pages.chat.thread.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.chat.model.ConnectionState
import com.theriders.domain.chat.model.MessageContent
import com.theriders.ui.pages.chat.common.ChatWallpaper
import com.theriders.ui.pages.chat.common.ChatFormat
import com.theriders.ui.pages.chat.common.ChatText
import com.theriders.ui.pages.chat.thread.component.AttachSheet
import com.theriders.ui.pages.chat.thread.component.Composer
import com.theriders.ui.pages.chat.thread.component.ConnectionBanner
import com.theriders.ui.pages.chat.thread.component.DayChip
import com.theriders.ui.pages.chat.thread.component.DeleteMessageDialog
import com.theriders.ui.pages.chat.thread.component.MessageActionKind
import com.theriders.ui.pages.chat.thread.component.MessageActionsSheet
import com.theriders.ui.pages.chat.thread.component.MessageBubble
import com.theriders.ui.pages.chat.thread.component.PhotoViewer
import com.theriders.ui.pages.chat.thread.component.PinnedBanner
import com.theriders.ui.pages.chat.thread.component.SystemLine
import com.theriders.ui.pages.chat.thread.component.ThreadHeader
import com.theriders.ui.pages.chat.thread.component.TypingIndicator
import com.theriders.ui.pages.chat.thread.component.messageActions
import com.theriders.ui.pages.chat.thread.contract.ChatThreadIntent
import com.theriders.ui.pages.chat.thread.contract.ChatThreadState
import com.theriders.ui.pages.chat.thread.contract.ThreadSheet
import com.theriders.ui.pages.chat.thread.mapper.ThreadItem
import com.theriders.ui.pages.chat.thread.mapper.ThreadUiMapper
import com.theriders.ui.preview.ChatPreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ObsidianBlack
import java.time.Instant

/**
 * Stateless conversation screen. The list is reversed (newest at the bottom, index 0) so it opens at the latest
 * message and keeps its place while older pages load above.
 */
@Composable
fun ChatThreadScreen(
    state: ChatThreadState,
    onIntent: (ChatThreadIntent) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    items: List<ThreadItem> = rememberThreadItems(state),
    now: Instant = Instant.now(),
) {
    val resources = LocalContext.current.resources
    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        ThreadHeader(
            conversation = state.conversation,
            typing = state.typing,
            onBack = { onIntent(ChatThreadIntent.BackClicked) },
            onInfo = { onIntent(ChatThreadIntent.InfoClicked) },
        )
        val pins = state.pinnedIds
        if (pins.isNotEmpty()) {
            val index = state.pinnedIndex.coerceIn(0, pins.lastIndex)
            val pinned = state.message(pins[pins.lastIndex - index])
            PinnedBanner(
                preview = pinned?.let { ChatFormat.preview(it, resources) }
                    ?: stringResource(R.string.chat_pinned),
                position = index + 1,
                count = pins.size,
                onClick = { onIntent(ChatThreadIntent.PinnedBannerClicked) },
            )
        }
        ConnectionBanner(state.connection)
        Box(Modifier
            .weight(1f)
            .fillMaxWidth()) {
            // Playful riding doodles behind the messages (decorative, very low contrast).
            ChatWallpaper(Modifier.matchParentSize())
            when {
                items.isEmpty() && state.isSyncing -> CircularProgressIndicator(
                    color = CyberCyan,
                    modifier = Modifier
                        .size(32.dp)
                        .align(Alignment.Center),
                )

                items.isEmpty() && state.syncError != null -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.chat_load_failed), style = ChatText.body)
                    TextButton(onClick = { onIntent(ChatThreadIntent.RetryLoad) }) {
                        Text(
                            stringResource(R.string.chat_retry),
                            style = ChatText.body.copy(color = CyberCyan)
                        )
                    }
                }

                else -> MessageList(state, items, listState, onIntent)
            }
        }
        Composer(
            composer = state.composer,
            enabled = state.canWrite,
            disabledText = when {
                state.conversation == null -> null
                state.conversation.isArchived -> stringResource(R.string.chat_composer_archived)
                else -> stringResource(R.string.chat_composer_not_member)
            },
            onTextChange = { onIntent(ChatThreadIntent.TextChanged(it, Instant.now())) },
            onSend = { onIntent(ChatThreadIntent.SendClicked) },
            onAttach = { onIntent(ChatThreadIntent.AttachClicked) },
            onCancelMode = { onIntent(ChatThreadIntent.CancelComposerMode) },
        )
    }
    Sheets(state, onIntent)
}

@Composable
fun rememberThreadItems(state: ChatThreadState): List<ThreadItem> {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    return remember(state.messages, state.members, state.conversation?.type, locale) {
        ThreadUiMapper.items(
            state.messages,
            state.members,
            state.conversation?.type,
            resources,
            locale
        )
    }
}

@Composable
private fun MessageList(
    state: ChatThreadState,
    items: List<ThreadItem>,
    listState: LazyListState,
    onIntent: (ChatThreadIntent) -> Unit,
) {
    val reversed = remember(items) { items.asReversed() }
    LazyColumn(
        state = listState,
        reverseLayout = true,
        // No horizontal padding: message rows span the full width so their pressed highlight does too.
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (state.typing.isNotEmpty()) {
            item(key = "typing") {
                TypingIndicator(
                    state.typing,
                    Modifier.padding(horizontal = 12.dp)
                )
            }
        }
        items(reversed, key = { it.key }, contentType = { it::class }) { item ->
            when (item) {
                is ThreadItem.Day -> DayChip(item.label)
                is ThreadItem.System -> SystemLine(
                    item,
                    onLongPress = { onIntent(ChatThreadIntent.LongPressed(item.message.id)) },
                    onRideClick = { onIntent(ChatThreadIntent.RideClicked(it)) },
                )

                is ThreadItem.Bubble -> MessageBubble(
                    item = item,
                    onLongPress = { onIntent(ChatThreadIntent.LongPressed(item.message.id)) },
                    onFailedClick = { onIntent(ChatThreadIntent.FailedMessageClicked(item.message.id)) },
                    onRideClick = { onIntent(ChatThreadIntent.RideClicked(it)) },
                    onPhotoClick = { onIntent(ChatThreadIntent.PhotoClicked(item.message.id, it)) },
                    onReplyClick = { onIntent(ChatThreadIntent.ReplyPreviewClicked(it)) },
                    highlighted = (state.sheet as? ThreadSheet.Actions)?.messageId == item.message.id,
                )
            }
        }
        if (state.isLoadingOlder) {
            item(key = "older") {
                Box(Modifier
                    .fillMaxWidth()
                    .padding(8.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = CyberCyan,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun Sheets(state: ChatThreadState, onIntent: (ChatThreadIntent) -> Unit) {
    val dismiss = { onIntent(ChatThreadIntent.SheetDismissed) }
    when (val sheet = state.sheet) {
        is ThreadSheet.Actions -> {
            val message = state.message(sheet.messageId) ?: return
            MessageActionsSheet(
                actions = messageActions(
                    message,
                    state.isAdmin,
                    message.id in state.pinnedIds,
                    state.canWrite
                ),
                deleteAsAdmin = !message.isMine && state.isAdmin,
                senderName = message.sender?.displayName,
                onAction = { action ->
                    onIntent(
                        when (action) {
                            MessageActionKind.REPLY -> ChatThreadIntent.ReplyChosen
                            MessageActionKind.COPY -> ChatThreadIntent.CopyChosen
                            MessageActionKind.EDIT -> ChatThreadIntent.EditChosen
                            MessageActionKind.PIN, MessageActionKind.UNPIN -> ChatThreadIntent.PinToggleChosen
                            MessageActionKind.PROFILE -> ChatThreadIntent.ProfileChosen
                            MessageActionKind.DELETE -> ChatThreadIntent.DeleteChosen
                            MessageActionKind.RETRY -> ChatThreadIntent.RetryChosen
                            MessageActionKind.DISCARD -> ChatThreadIntent.DiscardChosen
                        }
                    )
                },
                onDismiss = dismiss,
            )
        }

        is ThreadSheet.ConfirmDelete -> DeleteMessageDialog(
            onConfirm = { onIntent(ChatThreadIntent.DeleteConfirmed) },
            onDismiss = dismiss,
        )

        ThreadSheet.Attach -> AttachSheet(
            attach = state.attach,
            onTab = { onIntent(ChatThreadIntent.AttachTabSelected(it)) },
            onPhotosPicked = { onIntent(ChatThreadIntent.PhotosPicked(it)) },
            onRemovePhoto = { onIntent(ChatThreadIntent.PhotoRemoved(it)) },
            onCaption = { onIntent(ChatThreadIntent.CaptionChanged(it)) },
            onSendPhotos = { onIntent(ChatThreadIntent.SendPhotosClicked) },
            onRideSelected = { onIntent(ChatThreadIntent.RideSelected(it)) },
            onShareRide = { onIntent(ChatThreadIntent.ShareRideClicked) },
            onRetryRides = { onIntent(ChatThreadIntent.RetryRides) },
            onDismiss = dismiss,
        )

        is ThreadSheet.PhotoViewer -> {
            val photos = (state.message(sheet.messageId)?.content as? MessageContent.Photos)?.images
                ?: return
            PhotoViewer(photos, sheet.index, onDismiss = dismiss)
        }

        null -> Unit
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ChatThreadScreenPreview() {
    TheRidersTheme {
        ChatThreadScreen(
            state = ChatThreadState(
                conversationId = ChatPreviewSamples.CONVERSATION_ID,
                conversation = ChatPreviewSamples.conversation,
                conversationLoaded = true,
                messages = ChatPreviewSamples.messages,
                members = ChatPreviewSamples.members,
                typing = ChatPreviewSamples.typing,
            ),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 600)
@Composable
private fun ChatThreadArchivedOfflinePreview() {
    TheRidersTheme {
        ChatThreadScreen(
            state = ChatThreadState(
                conversation = ChatPreviewSamples.conversation.copy(
                    isArchived = true,
                    pinnedMessageIds = emptyList()
                ),
                messages = ChatPreviewSamples.messages.take(3),
                connection = ConnectionState.OFFLINE,
            ),
            onIntent = {},
        )
    }
}
