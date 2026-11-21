package com.theriders.ui.pages.chat.thread

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.theriders.R
import com.theriders.ui.pages.chat.common.ChatFormat
import com.theriders.ui.pages.chat.push.ChatNotifications
import com.theriders.ui.pages.chat.thread.contract.ChatThreadEffect
import com.theriders.ui.pages.chat.thread.contract.ChatThreadIntent
import com.theriders.ui.pages.chat.thread.mapper.ThreadItem
import com.theriders.ui.pages.chat.thread.screen.ChatThreadScreen
import com.theriders.ui.pages.chat.thread.screen.rememberThreadItems
import com.theriders.ui.pages.chat.thread.viewModels.ChatThreadViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

/**
 * `Routes.ChatThread` destination: wires [ChatThreadViewModel] to [ChatThreadScreen], reports what is visible
 * (read marker while resumed, "load older" near the top) and handles one-shot effects.
 */
@Composable
fun ChatThreadHost(
    onClose: () -> Unit,
    onOpenInfo: (conversationId: String) -> Unit,
    onOpenRide: (rideId: String) -> Unit,
    onOpenRider: (userId: String) -> Unit = {},
) {
    val viewModel: ChatThreadViewModel = hiltViewModel<ChatThreadViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val listState = rememberLazyListState()
    val items = rememberThreadItems(state)
    val currentItems by rememberUpdatedState(items)
    val currentClose by rememberUpdatedState(onClose)
    val currentInfo by rememberUpdatedState(onOpenInfo)
    val currentRide by rememberUpdatedState(onOpenRide)
    val currentRider by rememberUpdatedState(onOpenRider)

    // Reversed list: index 0 is the newest item. Report the newest visible message while the screen is resumed.
    LaunchedEffect(listState, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            snapshotFlow {
                val reversed = currentItems.asReversed()
                listState.layoutInfo.visibleItemsInfo.asSequence()
                    .mapNotNull { info -> reversed.getOrNull(info.index - typingOffset(state.typing.isNotEmpty())) }
                    .firstNotNullOfOrNull { item ->
                        when (item) {
                            is ThreadItem.Bubble -> item.message.id.takeUnless { item.message.isLocal }
                            is ThreadItem.System -> item.message.id
                            is ThreadItem.Day -> null
                        }
                    }
            }.distinctUntilChanged()
                .collect { id -> id?.let { viewModel.handleIntent(ChatThreadIntent.NewestVisible(it)) } }
        }
    }

    // Opening the chat clears its notification.
    LaunchedEffect(state.conversationId) {
        if (state.conversationId.isNotEmpty()) ChatNotifications.cancel(
            context,
            state.conversationId
        )
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - NEAR_TOP_ITEMS
        }.distinctUntilChanged().filter { it }
            .collect { viewModel.handleIntent(ChatThreadIntent.ScrolledNearTop) }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ChatThreadEffect.Close -> currentClose()
                is ChatThreadEffect.OpenInfo -> currentInfo(effect.conversationId)
                is ChatThreadEffect.OpenRide -> currentRide(effect.rideId)
                is ChatThreadEffect.OpenRider -> currentRider(effect.userId)
                is ChatThreadEffect.CopyText -> {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText(null, effect.text))
                    Toast.makeText(context, R.string.chat_copied, Toast.LENGTH_SHORT).show()
                }

                is ChatThreadEffect.ScrollToMessage -> {
                    val index = currentItems.asReversed().indexOfFirst {
                        (it is ThreadItem.Bubble && it.message.id == effect.messageId) ||
                                (it is ThreadItem.System && it.message.id == effect.messageId)
                    }
                    if (index >= 0) listState.animateScrollToItem(index + typingOffset(state.typing.isNotEmpty()))
                }

                ChatThreadEffect.ScrollToBottom -> listState.animateScrollToItem(0)
                is ChatThreadEffect.ShowError ->
                    Toast.makeText(
                        context,
                        ChatFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()

                ChatThreadEffect.PhotoUnreadable ->
                    Toast.makeText(
                        context,
                        R.string.chat_attach_photo_unreadable,
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }

    ChatThreadScreen(
        state = state,
        onIntent = viewModel::handleIntent,
        listState = listState,
        items = items
    )
}

/** The typing row sits at index 0 of the reversed list when shown. */
private fun typingOffset(typingShown: Boolean) = if (typingShown) 1 else 0

private const val NEAR_TOP_ITEMS = 5
