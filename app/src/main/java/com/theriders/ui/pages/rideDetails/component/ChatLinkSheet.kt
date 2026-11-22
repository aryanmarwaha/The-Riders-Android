package com.theriders.ui.pages.rideDetails.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.model.createride.AdminConversation
import com.theriders.domain.model.createride.ChatChoice
import com.theriders.ui.pages.createRide.component.CardSurface
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.OptionCard
import com.theriders.ui.pages.createRide.component.PrimaryButton
import com.theriders.ui.pages.createRide.contract.AdminChatsState
import com.theriders.ui.pages.createRide.screen.AdminChatList
import com.theriders.ui.pages.rideDetails.contract.ChatSheetState
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.Teal

/** Organizer, ride without a crew chat: shown where the chat card would be. */
@Composable
fun AddChatCard(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    CardSurface(modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Teal),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_message),
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.ride_details_no_chat_title),
                        style = CreateRideText.bodyStrong.copy(fontSize = 16.sp),
                    )
                    Text(
                        stringResource(R.string.ride_details_no_chat_body),
                        style = CreateRideText.small,
                    )
                }
            }
            OutlinedButton(
                onClick = onAdd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan),
            ) {
                Icon(
                    painterResource(R.drawable.ic_plus),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(R.string.ride_details_add_chat),
                    style = CreateRideText.bodyStrong.copy(fontSize = 15.sp, color = CyberCyan),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

/** "Add a crew chat": a new chat named after the ride, or one of the organizer's own group chats. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatLinkSheet(
    sheet: ChatSheetState,
    onCreate: () -> Unit,
    onAttach: () -> Unit,
    onPick: (AdminConversation) -> Unit,
    onRetry: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KuroiBlack,
    ) {
        ChatLinkContent(sheet, onCreate, onAttach, onPick, onRetry, onConfirm)
    }
}

@Composable
fun ChatLinkContent(
    sheet: ChatSheetState,
    onCreate: () -> Unit,
    onAttach: () -> Unit,
    onPick: (AdminConversation) -> Unit,
    onRetry: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.ride_details_add_chat_title),
                style = CreateRideText.bodyStrong.copy(fontSize = 22.sp),
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.ride_details_add_chat_body),
                style = CreateRideText.body.copy(color = Color(0xFFB9C2CE), lineHeight = 22.sp),
            )
        }
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OptionCard(
                title = stringResource(R.string.create_ride_chat_create),
                hint = stringResource(R.string.create_ride_chat_create_hint),
                selected = !sheet.attachOpen,
                onClick = onCreate,
                badge = stringResource(R.string.create_ride_chat_recommended),
            )
            OptionCard(
                title = stringResource(R.string.create_ride_chat_attach),
                hint = stringResource(R.string.create_ride_chat_attach_hint),
                selected = sheet.attachOpen,
                onClick = onAttach,
            )
            if (sheet.attachOpen) {
                AdminChatList(
                    chats = sheet.chats,
                    selectedId = (sheet.choice as? ChatChoice.Attach)?.conversationId,
                    onPick = onPick,
                    onRetry = onRetry,
                )
            }
        }
        PrimaryButton(
            text = stringResource(R.string.ride_details_add_chat_confirm),
            onClick = onConfirm,
            modifier = Modifier.fillMaxWidth(),
            enabled = sheet.choice != null,
            isLoading = sheet.isSaving,
        )
    }
}

// ---------------------------------------------------------------- previews

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun AddChatCardPreview() {
    TheRidersTheme { AddChatCard(onAdd = {}, modifier = Modifier.padding(20.dp)) }
}

@Preview(showBackground = true, backgroundColor = 0xFF101418, widthDp = 390)
@Composable
private fun ChatLinkContentCreatePreview() {
    TheRidersTheme {
        ChatLinkContent(ChatSheetState(), {}, {}, {}, {}, {}, Modifier.padding(top = 16.dp))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101418, widthDp = 390, heightDp = 760)
@Composable
private fun ChatLinkContentAttachPreview() {
    val chat = PreviewSamples.adminChats.first()
    TheRidersTheme {
        ChatLinkContent(
            ChatSheetState(
                choice = ChatChoice.Attach(chat.id, chat.title),
                attachOpen = true,
                chats = AdminChatsState.Loaded(PreviewSamples.adminChats),
                isSaving = false,
            ),
            {}, {}, {}, {}, {}, Modifier.padding(top = 16.dp),
        )
    }
}
