package com.theriders.ui.pages.createRide.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.model.createride.AdminConversation
import com.theriders.domain.model.createride.ChatChoice
import com.theriders.domain.model.createride.RideDraft
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.IssueList
import com.theriders.ui.pages.createRide.component.OptionCard
import com.theriders.ui.pages.createRide.component.StepBottomBar
import com.theriders.ui.pages.createRide.component.StepHeader
import com.theriders.ui.pages.createRide.component.StepIntro
import com.theriders.ui.pages.createRide.contract.AdminChatsState
import com.theriders.ui.pages.createRide.contract.ChatOption
import com.theriders.ui.pages.createRide.contract.CreateRideIntent
import com.theriders.ui.pages.createRide.contract.CreateRideState
import com.theriders.ui.pages.rides.mapper.RidesUiMapper
import com.theriders.ui.theme.contants.AvatarPalette
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.MidnightSlate
import com.theriders.ui.theme.contants.SteelGray
import kotlin.math.abs
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import com.theriders.domain.model.common.RemoteError

@Composable
fun ChatStepScreen(state: CreateRideState, draft: RideDraft, onIntent: (CreateRideIntent) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        StepHeader(
            title = stringResource(R.string.create_ride_title),
            subtitle = stringResource(
                R.string.create_ride_step_of,
                4,
                stringResource(R.string.create_ride_step_chat)
            ),
            onBack = { onIntent(CreateRideIntent.BackClicked) },
            step = 4,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            StepIntro(
                stringResource(R.string.create_ride_chat_heading),
                stringResource(R.string.create_ride_chat_sub)
            )
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OptionCard(
                    title = stringResource(R.string.create_ride_chat_create),
                    hint = stringResource(R.string.create_ride_chat_create_hint),
                    selected = state.chatOption == ChatOption.CREATE,
                    onClick = { onIntent(CreateRideIntent.ChatOptionSelected(ChatOption.CREATE)) },
                    badge = stringResource(R.string.create_ride_chat_recommended),
                )
                OptionCard(
                    title = stringResource(R.string.create_ride_chat_attach),
                    hint = stringResource(R.string.create_ride_chat_attach_hint),
                    selected = state.chatOption == ChatOption.ATTACH,
                    onClick = { onIntent(CreateRideIntent.ChatOptionSelected(ChatOption.ATTACH)) },
                )
                if (state.chatOption == ChatOption.ATTACH) {
                    AdminChatList(
                        chats = state.adminChats,
                        selectedId = (draft.chat as? ChatChoice.Attach)?.conversationId,
                        onPick = { onIntent(CreateRideIntent.AdminChatPicked(it)) },
                        onRetry = { onIntent(CreateRideIntent.RetryAdminChatsClicked) },
                    )
                }
                OptionCard(
                    title = stringResource(R.string.create_ride_chat_none),
                    hint = stringResource(R.string.create_ride_chat_none_hint),
                    selected = state.chatOption == ChatOption.NONE,
                    onClick = { onIntent(CreateRideIntent.ChatOptionSelected(ChatOption.NONE)) },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    painterResource(R.drawable.ic_info),
                    contentDescription = null,
                    tint = SteelGray,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(R.string.create_ride_chat_later),
                    style = CreateRideText.small.copy(fontSize = 14.sp)
                )
            }
            IssueList(state.issues)
        }
        StepBottomBar(
            primaryText = stringResource(R.string.create_ride_review_cta),
            onPrimary = { onIntent(CreateRideIntent.ContinueClicked) },
            onSecondary = { onIntent(CreateRideIntent.BackClicked) },
        )
    }
}

/** The user's owner/admin group chats as a radio list (also used by ride details' "Add a crew chat" sheet). */
@Composable
internal fun AdminChatList(
    chats: AdminChatsState,
    selectedId: String?,
    onPick: (AdminConversation) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier.padding(start = 34.dp),
) {
    Column(
        modifier = modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (chats) {
            AdminChatsState.Idle, AdminChatsState.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                CircularProgressIndicator(
                    color = CyberCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(R.string.create_ride_chat_loading),
                    style = CreateRideText.small
                )
            }

            is AdminChatsState.Failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.create_ride_chat_failed),
                    style = CreateRideText.small,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onRetry) {
                    Text(
                        stringResource(R.string.create_ride_retry),
                        style = CreateRideText.link
                    )
                }
            }

            is AdminChatsState.Loaded ->
                if (chats.chats.isEmpty()) {
                    Text(
                        stringResource(R.string.create_ride_chat_empty),
                        style = CreateRideText.small,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    chats.chats.forEach { chat ->
                        AdminChatRow(
                            chat,
                            selected = chat.id == selectedId,
                            onClick = { onPick(chat) })
                    }
                }
        }
    }
}

@Composable
private fun AdminChatRow(chat: AdminConversation, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(if (selected) MidnightSlate else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AvatarPalette[abs(chat.id.hashCode()) % AvatarPalette.size]),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                RidesUiMapper.initials(chat.title),
                style = CreateRideText.label.copy(
                    color = Color.White,
                    fontSize = 13.sp,
                    letterSpacing = 0.sp
                )
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                chat.title,
                style = CreateRideText.bodyStrong.copy(fontSize = 16.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                stringResource(
                    if (chat.isOwner) R.string.create_ride_chat_owner else R.string.create_ride_chat_admin,
                    chat.memberCount
                ),
                style = CreateRideText.small,
            )
        }
        if (selected) Icon(
            painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = CyberCyan,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun ChatStepScreenPreview() {
    TheRidersTheme {
        ChatStepScreen(
            state = CreateRideState(draft = PreviewSamples.fullDraft),
            draft = PreviewSamples.fullDraft,
            onIntent = {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun ChatStepScreenAttachPreview() {
    val chat = PreviewSamples.adminChats.first()
    val draft = PreviewSamples.fullDraft.copy(chat = ChatChoice.Attach(chat.id, chat.title))
    TheRidersTheme {
        ChatStepScreen(
            state = CreateRideState(
                draft = draft,
                chatOption = ChatOption.ATTACH,
                adminChats = AdminChatsState.Loaded(PreviewSamples.adminChats)
            ),
            draft = draft,
            onIntent = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun AdminChatListStatesPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AdminChatList(AdminChatsState.Loading, selectedId = null, onPick = {}, onRetry = {})
            AdminChatList(
                AdminChatsState.Loaded(emptyList()),
                selectedId = null,
                onPick = {},
                onRetry = {})
            AdminChatList(
                AdminChatsState.Failed(RemoteError.Network),
                selectedId = null,
                onPick = {},
                onRetry = {})
        }
    }
}
