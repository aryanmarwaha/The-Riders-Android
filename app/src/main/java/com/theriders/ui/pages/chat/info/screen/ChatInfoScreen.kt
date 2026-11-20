package com.theriders.ui.pages.chat.info.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.theriders.R
import com.theriders.domain.chat.model.ChatMember
import com.theriders.domain.chat.model.ChatRole
import com.theriders.domain.chat.usecase.MemberAction
import com.theriders.domain.chat.usecase.ManageMemberUseCase
import com.theriders.domain.model.ride.RideSummary
import com.theriders.ui.pages.chat.common.ChatAvatar
import com.theriders.ui.pages.chat.common.ChatIconButton
import com.theriders.ui.pages.chat.common.ChatText
import com.theriders.ui.pages.chat.info.contract.ChatInfoIntent
import com.theriders.ui.pages.chat.info.contract.ChatInfoState
import com.theriders.ui.pages.chat.info.contract.EditState
import com.theriders.ui.pages.chat.info.contract.InfoConfirm
import com.theriders.ui.preview.ChatPreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.MidnightSlate
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.Teal
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ChatInfoScreen(
    state: ChatInfoState,
    onIntent: (ChatInfoIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val conversation = state.conversation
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
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChatIconButton(
                R.drawable.ic_chevron_left,
                stringResource(R.string.chat_back),
                onClick = { onIntent(ChatInfoIntent.BackClicked) })
            Text(
                stringResource(R.string.chat_info_title),
                style = ChatText.header,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() })
            if (state.isAdmin && state.canWrite) {
                OutlinedButton(
                    onClick = { onIntent(ChatInfoIntent.EditClicked) },
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GraphiteSlate),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = KuroiBlack,
                        contentColor = IceWhite
                    ),
                    modifier = Modifier.height(44.dp),
                ) {
                    Text(
                        stringResource(R.string.chat_info_edit),
                        style = ChatText.rowTitle.copy(fontSize = 15.sp)
                    )
                }
            }
        }
        if (conversation != null) InfoBody(state, conversation, onIntent)
    }
    Overlays(state, onIntent)
}

@Composable
private fun InfoBody(
    state: ChatInfoState,
    conversation: com.theriders.domain.chat.model.Conversation,
    onIntent: (ChatInfoIntent) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChatAvatar(
                conversation.title,
                conversation.id,
                size = 96.dp,
                shape = RoundedCornerShape(30.dp),
                pictureUrl = conversation.pictureUrl
            )
            Text(
                conversation.title,
                style = ChatText.title.copy(fontSize = 26.sp, textAlign = TextAlign.Center)
            )
            conversation.description?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = ChatText.body.copy(
                        color = SteelGray,
                        textAlign = TextAlign.Center,
                        fontSize = 15.sp
                    )
                )
            }
            Text(
                (if (conversation.isArchived) stringResource(R.string.chat_archived) + " · " else "") +
                        stringResource(
                            R.string.chat_info_meta,
                            pluralStringResource(
                                R.plurals.chat_members_count,
                                conversation.memberCount,
                                conversation.memberCount
                            )
                        ),
                style = ChatText.small,
            )
        }

        if (state.rides.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.chat_info_rides), style = ChatText.label)
                state.rides.forEach { ride ->
                    RideRow(
                        ride,
                        onClick = { onIntent(ChatInfoIntent.RideClicked(ride.id)) })
                }
            }
        }

        if (conversation.pinnedMessageIds.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(KuroiBlack)
                    .border(1.dp, GraphiteSlate, RoundedCornerShape(18.dp))
                    .clickable { onIntent(ChatInfoIntent.PinnedClicked) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_chat_pin),
                    null,
                    tint = CyberCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(R.string.chat_info_pinned),
                    style = ChatText.body,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    conversation.pinnedMessageIds.size.toString(),
                    style = ChatText.body.copy(color = SteelGray)
                )
            }
        }

        if (conversation.myRole != null) MuteRow(
            conversation.isMuted(java.time.Instant.now()),
            enabled = !state.isBusy
        ) {
            onIntent(ChatInfoIntent.MuteToggled(it))
        }

        MembersSection(state, onIntent)

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (conversation.myRole != null) {
                OutlinedButton(
                    onClick = { onIntent(ChatInfoIntent.LeaveClicked) },
                    enabled = !state.isBusy,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF3A2A2A)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = KuroiBlack,
                        contentColor = Color(0xFFFF8A8A)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        stringResource(R.string.chat_info_leave),
                        style = ChatText.rowTitle.copy(color = Color(0xFFFF8A8A))
                    )
                }
            }
            if (state.isOwner && !conversation.isArchived) {
                TextButton(
                    onClick = { onIntent(ChatInfoIntent.ArchiveClicked) },
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        stringResource(R.string.chat_info_archive),
                        style = ChatText.rowTitle.copy(color = Color(0xFFFF8A8A), fontSize = 15.sp)
                    )
                }
            }
            if (conversation.myRole != null) {
                Text(
                    stringResource(if (state.isOwner) R.string.chat_info_leave_note_owner else R.string.chat_info_leave_note),
                    style = ChatText.small,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun RideRow(ride: RideSummary, onClick: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val zone = runCatching { ZoneId.of(ride.timeZone) }.getOrDefault(ZoneId.systemDefault())
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(
                            Color(0xFF1F3B52),
                            Color(0xFF12202D)
                        )
                    )
                )
        ) {
            ride.coverImage?.url?.let {
                AsyncImage(
                    it,
                    null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a", locale)
                    .format(ride.startsAt.atZone(zone)).uppercase(locale),
                style = ChatText.tiny.copy(color = CyberCyan, fontSize = 11.sp),
            )
            Text(
                ride.title,
                style = ChatText.rowTitle.copy(fontSize = 16.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                pluralStringResource(
                    R.plurals.chat_ride_going,
                    ride.participantCount,
                    ride.participantCount
                ), style = ChatText.small
            )
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            null,
            tint = SteelGray,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MembersSection(state: ChatInfoState, onIntent: (ChatInfoIntent) -> Unit) {
    val members = state.members
    val shown = if (state.showAllMembers) members else members.take(ChatInfoState.COLLAPSED_MEMBERS)
    val total = maxOf(members.size, state.conversation?.memberCount ?: 0)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                pluralStringResource(R.plurals.chat_info_members_header, total, total),
                style = ChatText.label,
                modifier = Modifier.weight(1f)
            )
            if (state.isAdmin && state.canWrite) {
                TextButton(onClick = { onIntent(ChatInfoIntent.AddMembersClicked) }) {
                    Text(
                        stringResource(R.string.chat_info_add_members),
                        style = ChatText.rowTitle.copy(color = CyberCyan, fontSize = 15.sp)
                    )
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(KuroiBlack)
                .border(1.dp, GraphiteSlate, RoundedCornerShape(20.dp)),
        ) {
            shown.forEachIndexed { index, member ->
                MemberRow(
                    member = member,
                    isSelf = member.userId == state.viewerId,
                    canManage = state.canWrite &&
                            ManageMemberUseCase.allowed(
                                state.conversation?.myRole,
                                member.role,
                                member.userId == state.viewerId
                            ).isNotEmpty(),
                    onManage = { onIntent(ChatInfoIntent.MemberMenuClicked(member.userId)) },
                    onOpen = { onIntent(ChatInfoIntent.MemberClicked(member.userId)) },
                )
                if (index < shown.lastIndex) HorizontalDivider(color = GraphiteSlate)
            }
        }
        if (members.size > ChatInfoState.COLLAPSED_MEMBERS && !state.showAllMembers) {
            OutlinedButton(
                onClick = { onIntent(ChatInfoIntent.SeeAllToggled) },
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GraphiteSlate),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = IceWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    stringResource(R.string.chat_info_see_all, total),
                    style = ChatText.rowTitle.copy(fontSize = 15.sp)
                )
            }
        }
    }
}

@Composable
private fun MemberRow(
    member: ChatMember,
    isSelf: Boolean,
    canManage: Boolean,
    onManage: () -> Unit,
    onOpen: () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .then(
                if (isSelf) Modifier else Modifier.clickable(
                    role = androidx.compose.ui.semantics.Role.Button,
                    onClick = onOpen
                )
            )
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ChatAvatar(member.displayName, member.userId, size = 38.dp)
        Column(Modifier.weight(1f)) {
            Text(
                member.displayName ?: stringResource(R.string.chat_someone),
                style = ChatText.body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isSelf) Text(
                stringResource(R.string.chat_you),
                style = ChatText.tiny.copy(
                    fontSize = 12.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
                )
            )
        }
        if (member.role != ChatRole.MEMBER) {
            Text(
                stringResource(if (member.role == ChatRole.OWNER) R.string.chat_role_owner else R.string.chat_role_admin),
                style = ChatText.tiny.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = if (member.role == ChatRole.OWNER) CyberCyan else Color(0xFFB9C2CE)
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (member.role == ChatRole.OWNER) Teal else MidnightSlate)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
        if (canManage) {
            IconButton(onClick = onManage, modifier = Modifier.size(40.dp)) {
                Icon(
                    painterResource(R.drawable.ic_chat_more),
                    contentDescription = stringResource(
                        R.string.chat_info_manage,
                        member.displayName ?: ""
                    ),
                    tint = SteelGray,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Overlays(state: ChatInfoState, onIntent: (ChatInfoIntent) -> Unit) {
    state.memberMenu?.let { userId ->
        val member = state.member(userId)
        if (member != null) {
            ModalBottomSheet(
                onDismissRequest = { onIntent(ChatInfoIntent.MemberMenuDismissed) },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = KuroiBlack,
            ) {
                MemberMenuContent(
                    member,
                    ManageMemberUseCase.allowed(
                        state.conversation?.myRole,
                        member.role,
                        isSelf = member.userId == state.viewerId
                    ),
                    onAction = { onIntent(ChatInfoIntent.MemberActionChosen(it)) },
                )
            }
        }
    }
    state.edit?.let { edit ->
        ModalBottomSheet(
            onDismissRequest = { onIntent(ChatInfoIntent.EditDismissed) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = KuroiBlack,
        ) {
            val picker =
                rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                    uri?.let { onIntent(ChatInfoIntent.EditPicturePicked(it.toString())) }
                }
            EditContent(
                edit = edit,
                hasPicture = state.conversation?.pictureUrl != null,
                onIntent = onIntent,
                onPickPicture = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            )
        }
    }
    state.confirm?.let { confirm ->
        val name =
            (confirm as? InfoConfirm.Member)?.let { state.member(it.userId)?.displayName }.orEmpty()
        val (title, body) = when (confirm) {
            InfoConfirm.Leave -> stringResource(R.string.chat_leave_confirm_title) to stringResource(
                R.string.chat_leave_confirm_body
            )

            InfoConfirm.Archive -> stringResource(R.string.chat_archive_confirm_title) to stringResource(
                R.string.chat_archive_confirm_body
            )

            is InfoConfirm.Member -> if (confirm.action == MemberAction.TRANSFER_OWNERSHIP) {
                stringResource(
                    R.string.chat_transfer_confirm_title,
                    name
                ) to stringResource(R.string.chat_transfer_confirm_body)
            } else {
                stringResource(
                    R.string.chat_remove_confirm_title,
                    name
                ) to stringResource(R.string.chat_remove_confirm_body)
            }
        }
        AlertDialog(
            onDismissRequest = { onIntent(ChatInfoIntent.ConfirmDismissed) },
            containerColor = KuroiBlack,
            title = { Text(title, style = ChatText.header) },
            text = { Text(body, style = ChatText.body.copy(color = SteelGray)) },
            confirmButton = {
                TextButton(onClick = { onIntent(ChatInfoIntent.ConfirmAccepted) }) {
                    Text(
                        stringResource(R.string.chat_confirm),
                        style = ChatText.body.copy(color = CoralRed)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(ChatInfoIntent.ConfirmDismissed) }) {
                    Text(
                        stringResource(R.string.chat_cancel),
                        style = ChatText.body
                    )
                }
            },
        )
    }
}

@Composable
fun MemberMenuContent(
    member: ChatMember,
    actions: List<MemberAction>,
    onAction: (MemberAction) -> Unit
) {
    Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 28.dp)) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChatAvatar(member.displayName, member.userId, size = 40.dp)
            Text(member.displayName.orEmpty(), style = ChatText.rowTitle)
        }
        actions.forEach { action ->
            val danger = action == MemberAction.REMOVE
            Text(
                stringResource(
                    when (action) {
                        MemberAction.MAKE_ADMIN -> R.string.chat_member_make_admin
                        MemberAction.MAKE_MEMBER -> R.string.chat_member_make_member
                        MemberAction.TRANSFER_OWNERSHIP -> R.string.chat_member_transfer
                        MemberAction.REMOVE -> R.string.chat_member_remove
                    }
                ),
                style = ChatText.body.copy(
                    fontSize = 17.sp,
                    color = if (danger) CoralRed else IceWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) { onAction(action) }
                    .padding(horizontal = 14.dp, vertical = 15.dp),
            )
        }
    }
}

@Composable
fun EditContent(
    edit: EditState,
    hasPicture: Boolean,
    onIntent: (ChatInfoIntent) -> Unit,
    onPickPicture: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.chat_edit_title),
            style = ChatText.header.copy(fontSize = 20.sp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MidnightSlate)) {
                edit.pictureUri?.let {
                    AsyncImage(
                        it,
                        null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
            }
            Column {
                TextButton(onClick = onPickPicture) {
                    Text(
                        stringResource(R.string.chat_edit_picture),
                        style = ChatText.body.copy(color = CyberCyan)
                    )
                }
                if ((hasPicture && !edit.removePicture) || edit.pictureUri != null) {
                    TextButton(onClick = { onIntent(ChatInfoIntent.EditPictureRemoved) }) {
                        Text(
                            stringResource(R.string.chat_edit_remove_picture),
                            style = ChatText.body.copy(color = CoralRed)
                        )
                    }
                }
            }
        }
        Field(stringResource(R.string.chat_edit_name), edit.title, singleLine = true) {
            onIntent(
                ChatInfoIntent.EditTitleChanged(it)
            )
        }
        Field(
            stringResource(R.string.chat_edit_description),
            edit.description,
            singleLine = false
        ) { onIntent(ChatInfoIntent.EditDescriptionChanged(it)) }
        Button(
            onClick = { onIntent(ChatInfoIntent.EditSaveClicked) },
            enabled = !edit.isSaving && edit.title.isNotBlank(),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan, contentColor = ObsidianBlack,
                disabledContainerColor = GraphiteSlate, disabledContentColor = SteelGray,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) { Text(stringResource(R.string.chat_edit_save), style = ChatText.button) }
    }
}

@Composable
private fun Field(label: String, value: String, singleLine: Boolean, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = ChatText.label)
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianBlack)
                .border(1.dp, GraphiteSlate, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = singleLine,
                maxLines = if (singleLine) 1 else 4,
                textStyle = ChatText.body,
                cursorBrush = SolidColor(CyberCyan),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 1200)
@Composable
private fun ChatInfoOwnerPreview() {
    TheRidersTheme {
        ChatInfoScreen(
            ChatInfoState(
                conversation = ChatPreviewSamples.conversation,
                members = ChatPreviewSamples.members + ChatPreviewSamples.members.map {
                    it.copy(
                        userId = it.userId + "2",
                        role = ChatRole.MEMBER
                    )
                },
                viewerId = ChatPreviewSamples.ME,
            ),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun ChatInfoMemberPreview() {
    TheRidersTheme {
        ChatInfoScreen(
            ChatInfoState(
                conversation = ChatPreviewSamples.conversation.copy(
                    myRole = ChatRole.MEMBER,
                    pinnedMessageIds = emptyList()
                ),
                members = ChatPreviewSamples.members,
                viewerId = "u-jay",
            ),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 390)
@Composable
private fun MemberMenuPreview() {
    TheRidersTheme {
        Column(Modifier.background(KuroiBlack)) {
            MemberMenuContent(
                ChatPreviewSamples.members[2],
                ManageMemberUseCase.allowed(ChatRole.OWNER, ChatRole.MEMBER, false),
                onAction = {})
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun EditChatPreview() {
    TheRidersTheme {
        Column(Modifier.background(KuroiBlack)) {
            EditContent(
                EditState("Sunday Nandi Hills run", "Meet at the Hebbal flyover."),
                hasPicture = true,
                onIntent = {},
                onPickPicture = {})
        }
    }
}

/** "Mute notifications": silences this chat's pushes until turned back on. */
@Composable
private fun MuteRow(muted: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(KuroiBlack)
            .toggleable(
                value = muted,
                enabled = enabled,
                role = androidx.compose.ui.semantics.Role.Switch,
                onValueChange = onChange,
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.chat_info_mute), style = ChatText.body)
            Text(
                stringResource(if (muted) R.string.chat_info_mute_on else R.string.chat_info_mute_off),
                style = ChatText.small,
            )
        }
        androidx.compose.material3.Switch(
            checked = muted,
            onCheckedChange = null,
            enabled = enabled,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = CyberCyan,
                uncheckedThumbColor = SteelGray,
                uncheckedTrackColor = KuroiBlack,
                uncheckedBorderColor = GraphiteSlate,
            ),
        )
    }
}
