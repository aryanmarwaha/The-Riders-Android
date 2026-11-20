package com.theriders.ui.pages.notifications.list.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.notifications.model.AppNotification
import com.theriders.ui.pages.notifications.common.NotificationFormat
import com.theriders.ui.pages.notifications.list.contract.NotificationsIntent
import com.theriders.ui.pages.notifications.list.contract.NotificationsState
import com.theriders.ui.preview.NotificationsPreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.MidnightSlate
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.Teal
import com.theriders.ui.theme.contants.fontFamily
import java.time.Instant

private object NotifText {
    val header = TextStyle(
        fontFamily = fontFamily,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = IceWhite
    )
    val section = TextStyle(
        fontFamily = fontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = SteelGray
    )
    val body = TextStyle(
        fontFamily = fontFamily,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        color = androidx.compose.ui.graphics.Color(0xFFC9D0DA)
    )
    val time = TextStyle(fontFamily = fontFamily, fontSize = 12.sp, color = SteelGray)
    val action = TextStyle(
        fontFamily = fontFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = CyberCyan
    )
    val emptyTitle = TextStyle(
        fontFamily = fontFamily,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = IceWhite
    )
    val emptyBody =
        TextStyle(fontFamily = fontFamily, fontSize = 15.sp, lineHeight = 20.sp, color = SteelGray)

    fun title(read: Boolean) = TextStyle(
        fontFamily = fontFamily, fontSize = 16.sp, color = IceWhite,
        fontWeight = if (read) FontWeight.Medium else FontWeight.Bold,
    )
}

/** @param now injectable for previews. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    state: NotificationsState,
    onIntent: (NotificationsIntent) -> Unit,
    modifier: Modifier = Modifier,
    now: Instant = Instant.now(),
) {
    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val back = stringResource(R.string.notifications_back)
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(KuroiBlack)
                    .border(1.dp, GraphiteSlate, RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) { onIntent(NotificationsIntent.BackClicked) }
                    .semantics { contentDescription = back },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_chevron_left),
                    null,
                    tint = IceWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                stringResource(R.string.notifications_title),
                style = NotifText.header,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            if (state.hasUnread) {
                TextButton(onClick = { onIntent(NotificationsIntent.MarkAllReadClicked) }) {
                    Text(
                        stringResource(R.string.notifications_mark_all_read),
                        style = NotifText.action.copy(fontSize = 15.sp)
                    )
                }
            }
        }
        val items = state.items
        Box(Modifier
            .weight(1f)
            .fillMaxWidth()) {
            when {
                state.isGuest -> Message(
                    title = stringResource(R.string.notifications_guest_title),
                    body = stringResource(R.string.notifications_guest_body),
                    action = stringResource(R.string.notifications_guest_login),
                    onAction = { onIntent(NotificationsIntent.LoginClicked) },
                )

                items == null && state.error != null -> Message(
                    title = stringResource(R.string.notifications_error_title),
                    body = NotificationFormat.errorText(
                        state.error,
                        LocalContext.current.resources
                    ),
                    action = stringResource(R.string.notifications_retry),
                    onAction = { onIntent(NotificationsIntent.Retry) },
                )

                items == null -> CircularProgressIndicator(
                    color = CyberCyan,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp),
                )

                else -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { onIntent(NotificationsIntent.Refresh) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (items.isEmpty()) {
                        Message(
                            title = stringResource(R.string.notifications_empty_title),
                            body = stringResource(R.string.notifications_empty_body),
                        )
                    } else {
                        Feed(state, items, now, onIntent)
                    }
                }
            }
        }
    }
}

@Composable
private fun Feed(
    state: NotificationsState,
    items: List<AppNotification>,
    now: Instant,
    onIntent: (NotificationsIntent) -> Unit
) {
    val listState = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, items.size) { if (nearEnd) onIntent(NotificationsIntent.LoadMore) }
    val (today, earlier) = remember(items, now) { NotificationFormat.sections(items, now) }
    val todayLabel = stringResource(R.string.notifications_section_today)
    val earlierLabel = stringResource(R.string.notifications_section_earlier)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        section(todayLabel, today, now, onIntent)
        section(earlierLabel, earlier, now, onIntent)
        if (state.isLoadingMore) {
            item(key = "more") {
                Box(Modifier
                    .fillMaxWidth()
                    .padding(12.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = CyberCyan,
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                }
            }
        }
        if (state.error != null) {
            item(key = "retry") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = { onIntent(NotificationsIntent.Retry) }) {
                        Text(stringResource(R.string.notifications_retry), style = NotifText.action)
                    }
                }
            }
        }
        if (state.nextCursor == null) {
            item(key = "footer") {
                Text(
                    stringResource(R.string.notifications_footer),
                    style = NotifText.time.copy(fontSize = 13.sp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                )
            }
        }
    }
}

private fun LazyListScope.section(
    title: String,
    items: List<AppNotification>,
    now: Instant,
    onIntent: (NotificationsIntent) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = "section-$title") {
        Text(
            title.uppercase(),
            style = NotifText.section,
            modifier = Modifier
                .padding(start = 8.dp, top = 12.dp, bottom = 6.dp)
                .semantics { heading() },
        )
    }
    items(items, key = { it.id }) { notification ->
        NotificationRow(notification, now) {
            onIntent(
                NotificationsIntent.NotificationClicked(
                    notification.id
                )
            )
        }
    }
}

@Composable
private fun NotificationRow(notification: AppNotification, now: Instant, onClick: () -> Unit) {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    val time = NotificationFormat.time(notification.createdAt, now, resources, locale)
    val read = notification.isRead
    val description = (if (read) "" else stringResource(R.string.notifications_unread) + ". ") +
            "${notification.title}. ${notification.body}, $time"
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (read) ObsidianBlack else KuroiBlack)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (read) MidnightSlate else Teal),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_bell_filled),
                null,
                tint = if (read) SteelGray else CyberCyan,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    notification.title,
                    style = NotifText.title(read),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(time, style = NotifText.time)
            }
            Text(
                notification.body,
                style = NotifText.body,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            notification.actionLabel?.let {
                Text(
                    stringResource(R.string.notifications_action, it),
                    style = NotifText.action,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        Box(
            Modifier
                .padding(top = 8.dp)
                .size(9.dp)
                .clip(CircleShape)
                .background(if (read) ObsidianBlack else CyberCyan),
        )
    }
}

@Composable
private fun Message(
    title: String,
    body: String,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Teal),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_bell_filled),
                null,
                tint = CyberCyan,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(title, style = NotifText.emptyTitle, textAlign = TextAlign.Center)
        Text(body, style = NotifText.emptyBody, textAlign = TextAlign.Center)
        if (action != null) {
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianBlack
                ),
                modifier = Modifier
                    .padding(top = 10.dp)
                    .heightIn(min = 52.dp),
            ) {
                Text(
                    action,
                    style = NotifText.action.copy(fontSize = 17.sp, color = ObsidianBlack)
                )
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 1000)
@Composable
private fun NotificationsListPreview() {
    TheRidersTheme {
        NotificationsScreen(
            NotificationsState(sessionKnown = true, items = NotificationsPreviewSamples.items),
            onIntent = {},
            now = NotificationsPreviewSamples.now,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun NotificationsEmptyPreview() {
    TheRidersTheme {
        NotificationsScreen(
            NotificationsState(
                sessionKnown = true,
                items = emptyList()
            ), onIntent = {})
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun NotificationsGuestPreview() {
    TheRidersTheme {
        NotificationsScreen(
            NotificationsState(isGuest = true, sessionKnown = true),
            onIntent = {})
    }
}
