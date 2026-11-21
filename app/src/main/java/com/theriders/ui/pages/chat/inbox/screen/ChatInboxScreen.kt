package com.theriders.ui.pages.chat.inbox.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.chat.model.Conversation
import com.theriders.ui.pages.chat.common.ChatAvatar
import com.theriders.ui.pages.chat.common.ChatFormat
import com.theriders.ui.pages.chat.common.ChatText
import com.theriders.ui.pages.chat.common.ConnectionPill
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxIntent
import com.theriders.ui.pages.chat.inbox.component.InboxFilterChips
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxState
import com.theriders.ui.pages.chat.inbox.contract.InboxFilter
import com.theriders.ui.preview.ChatPreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInboxScreen(
    state: ChatInboxState,
    onIntent: (ChatInboxIntent) -> Unit,
    modifier: Modifier = Modifier,
    now: Instant = Instant.now(),
) {
    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.chat_inbox_title),
                    style = ChatText.title,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                if (!state.isGuest) ConnectionPill(state.connection)
            }
            if (!state.isGuest) SearchField(
                state.query,
                onQueryChange = { onIntent(ChatInboxIntent.QueryChanged(it)) })
        }
        if (!state.isGuest && state.hasLoaded && state.conversations.isNotEmpty()) {
            InboxFilterChips(
                selected = state.filter,
                unreadChats = state.unreadChats,
                showEnded = state.hasEnded,
                onSelect = { onIntent(ChatInboxIntent.FilterSelected(it)) },
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        when {
            state.isGuest && state.sessionKnown -> GuestPrompt(onLogin = { onIntent(ChatInboxIntent.LoginClicked) })
            else -> PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onIntent(ChatInboxIntent.Refresh) },
                modifier = Modifier.fillMaxSize(),
            ) {
                val visible = state.visible
                when {
                    !state.hasLoaded -> Unit
                    state.conversations.isEmpty() -> EmptyMessage(
                        stringResource(R.string.chat_inbox_empty_title),
                        stringResource(R.string.chat_inbox_empty_body),
                    )

                    visible.isEmpty() && state.query.isNotBlank() -> EmptyMessage(
                        stringResource(
                            R.string.chat_inbox_no_results,
                            state.query.trim()
                        ), null
                    )

                    visible.isEmpty() -> FilterEmptyMessage(state.filter)

                    else -> LazyColumn(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp)
                    ) {
                        items(visible, key = { it.id }) { conversation ->
                            InboxRow(
                                conversation,
                                now,
                                onClick = {
                                    onIntent(
                                        ChatInboxIntent.ConversationClicked(conversation.id)
                                    )
                                })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val hint = stringResource(R.string.chat_search_hint)
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = SteelGray,
            modifier = Modifier.size(18.dp)
        )
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text(hint, style = ChatText.body.copy(color = SteelGray))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = ChatText.body,
                cursorBrush = SolidColor(CyberCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = hint },
            )
        }
    }
}

@Composable
fun InboxRow(
    conversation: Conversation,
    now: Instant,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = context.resources
    val locale = LocalConfiguration.current.locales[0]
    val unread = conversation.unreadCount > 0 && !conversation.isArchived
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ChatAvatar(
            name = conversation.title,
            seed = conversation.id,
            size = 52.dp,
            shape = RoundedCornerShape(16.dp),
            pictureUrl = conversation.pictureUrl,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    conversation.title,
                    style = ChatText.rowTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    ChatFormat.inboxTime(conversation.lastActivityAt, now, resources, locale),
                    style = ChatText.small.copy(
                        color = if (unread) CyberCyan else SteelGray,
                        fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    if (conversation.isArchived) stringResource(R.string.chat_archived) + " · " + ChatFormat.preview(
                        conversation.lastMessage,
                        resources
                    )
                    else ChatFormat.preview(conversation.lastMessage, resources),
                    style = ChatText.preview.copy(
                        color = if (unread) IceWhite else SteelGray,
                        fontWeight = if (unread) FontWeight.Medium else FontWeight.Normal,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (unread) UnreadBadge(conversation.unreadCount)
            }
        }
    }
}

@Composable
private fun UnreadBadge(count: Int) {
    val label = pluralStringResource(R.plurals.chat_unread_label, count, count)
    Box(
        Modifier
            .heightIn(min = 22.dp)
            .widthIn(min = 22.dp)
            .clip(RoundedCornerShape(50))
            .background(ElectricCyan)
            .padding(horizontal = 6.dp)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count > 9) stringResource(R.string.chat_unread_many) else count.toString(),
            style = ChatText.tiny.copy(
                color = ObsidianBlack,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
        )
    }
}

/** Nothing under the selected chip (and no search typed). */
@Composable
private fun FilterEmptyMessage(filter: InboxFilter) {
    val (title, body) = when (filter) {
        InboxFilter.ALL -> R.string.chat_inbox_empty_title to R.string.chat_inbox_empty_body
        InboxFilter.UNREAD -> R.string.chat_inbox_unread_empty_title to R.string.chat_inbox_unread_empty_body
        InboxFilter.CREWS -> R.string.chat_inbox_crews_empty_title to R.string.chat_inbox_empty_body
        InboxFilter.DIRECT -> R.string.chat_inbox_direct_empty_title to R.string.chat_inbox_direct_empty_body
        InboxFilter.ENDED -> R.string.chat_inbox_ended_empty_title to null
    }
    EmptyMessage(stringResource(title), body?.let { stringResource(it) })
}

@Composable
private fun EmptyMessage(title: String, body: String?) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Icon(
            painterResource(R.drawable.ic_message),
            contentDescription = null,
            tint = SteelGray,
            modifier = Modifier.size(36.dp)
        )
        Text(title, style = ChatText.header, textAlign = TextAlign.Center)
        if (body != null) Text(body, style = ChatText.small, textAlign = TextAlign.Center)
    }
}

@Composable
private fun GuestPrompt(onLogin: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(
            stringResource(R.string.chat_inbox_login_title),
            style = ChatText.header,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onLogin,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.height(52.dp),
        ) { Text(stringResource(R.string.chat_inbox_login_cta), style = ChatText.button) }
    }
}

@Preview(heightDp = 760)
@Composable
private fun ChatInboxScreenPreview() {
    TheRidersTheme {
        ChatInboxScreen(
            state = ChatInboxState(
                conversations = ChatPreviewSamples.conversations,
                hasLoaded = true,
                isGuest = false,
                sessionKnown = true,
                connection = com.theriders.domain.chat.model.ConnectionState.LIVE,
            ),
            onIntent = {},
            now = ChatPreviewSamples.now,
        )
    }
}

@Preview(heightDp = 760)
@Composable
private fun ChatInboxUnreadPreview() {
    TheRidersTheme {
        val conversations = ChatPreviewSamples.conversations
        ChatInboxScreen(
            state = ChatInboxState(
                conversations = conversations,
                hasLoaded = true,
                isGuest = false,
                sessionKnown = true,
                connection = com.theriders.domain.chat.model.ConnectionState.LIVE,
                filter = InboxFilter.UNREAD,
                stickyUnreadIds = conversations.filter { it.unreadCount > 0 }.map { it.id }.toSet(),
            ),
            onIntent = {},
            now = ChatPreviewSamples.now,
        )
    }
}

@Preview(heightDp = 600)
@Composable
private fun ChatInboxDirectEmptyPreview() {
    TheRidersTheme {
        ChatInboxScreen(
            state = ChatInboxState(
                conversations = ChatPreviewSamples.conversations.filter {
                    it.type == com.theriders.domain.chat.model.ConversationType.GROUP
                },
                hasLoaded = true,
                isGuest = false,
                sessionKnown = true,
                filter = InboxFilter.DIRECT,
            ),
            onIntent = {},
            now = ChatPreviewSamples.now,
        )
    }
}

@Preview(heightDp = 500)
@Composable
private fun ChatInboxEmptyPreview() {
    TheRidersTheme {
        ChatInboxScreen(
            ChatInboxState(hasLoaded = true, isGuest = false, sessionKnown = true),
            onIntent = {})
    }
}

@Preview(heightDp = 500)
@Composable
private fun ChatInboxGuestPreview() {
    TheRidersTheme {
        ChatInboxScreen(
            ChatInboxState(isGuest = true, sessionKnown = true),
            onIntent = {})
    }
}
