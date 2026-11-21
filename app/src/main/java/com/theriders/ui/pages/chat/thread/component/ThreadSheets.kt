package com.theriders.ui.pages.chat.thread.component

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.theriders.R
import com.theriders.domain.chat.model.ChatImage
import com.theriders.domain.chat.model.Message
import com.theriders.domain.chat.model.MessageContent
import com.theriders.domain.chat.model.MessageStatus
import com.theriders.domain.chat.model.ShareableRide
import com.theriders.domain.chat.usecase.SendPhotosUseCase
import com.theriders.ui.pages.chat.common.ChatText
import com.theriders.ui.pages.chat.thread.contract.AttachState
import com.theriders.ui.pages.chat.thread.contract.AttachTab
import com.theriders.ui.preview.ChatPreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.Teal
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** What the long-press sheet offers for [message]. */
enum class MessageActionKind { REPLY, COPY, EDIT, PIN, UNPIN, PROFILE, DELETE, RETRY, DISCARD }

fun messageActions(
    message: Message,
    isAdmin: Boolean,
    isPinned: Boolean,
    canWrite: Boolean
): List<MessageActionKind> = buildList {
    if (message.status == MessageStatus.FAILED) {
        add(MessageActionKind.RETRY)
        if (message.copyableText != null) add(MessageActionKind.COPY)
        add(MessageActionKind.DISCARD)
        return@buildList
    }
    if (message.status == MessageStatus.SENDING) {
        if (message.copyableText != null) add(MessageActionKind.COPY)
        return@buildList
    }
    val system = message.content is MessageContent.System
    if (canWrite && !system) add(MessageActionKind.REPLY)
    if (message.copyableText != null) add(MessageActionKind.COPY)
    if (canWrite && message.isEditable) add(MessageActionKind.EDIT)
    if (canWrite && isAdmin) add(if (isPinned) MessageActionKind.UNPIN else MessageActionKind.PIN)
    // Someone else's message: open their rider profile (works even in an archived chat).
    if (!system && !message.isMine && message.sender != null) add(MessageActionKind.PROFILE)
    if (canWrite && (message.isMine || isAdmin)) add(MessageActionKind.DELETE)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageActionsSheet(
    actions: List<MessageActionKind>,
    deleteAsAdmin: Boolean,
    onAction: (MessageActionKind) -> Unit,
    onDismiss: () -> Unit,
    senderName: String? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = KuroiBlack
    ) {
        MessageActionsContent(actions, deleteAsAdmin, onAction, senderName)
    }
}

@Composable
fun MessageActionsContent(
    actions: List<MessageActionKind>,
    deleteAsAdmin: Boolean,
    onAction: (MessageActionKind) -> Unit,
    senderName: String? = null,
) {
    Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 28.dp)) {
        actions.forEach { action ->
            val (icon, label, hint) = when (action) {
                MessageActionKind.REPLY -> Triple(
                    R.drawable.ic_chat_reply,
                    R.string.chat_action_reply,
                    null
                )

                MessageActionKind.COPY -> Triple(
                    R.drawable.ic_chat_copy,
                    R.string.chat_action_copy,
                    null
                )

                MessageActionKind.EDIT -> Triple(
                    R.drawable.ic_chat_edit,
                    R.string.chat_action_edit,
                    R.string.chat_action_edit_hint
                )

                MessageActionKind.PIN -> Triple(
                    R.drawable.ic_chat_pin,
                    R.string.chat_action_pin,
                    null
                )

                MessageActionKind.UNPIN -> Triple(
                    R.drawable.ic_chat_pin,
                    R.string.chat_action_unpin,
                    null
                )

                MessageActionKind.PROFILE -> Triple(
                    R.drawable.ic_user,
                    R.string.chat_action_profile,
                    null
                )

                MessageActionKind.DELETE -> Triple(
                    R.drawable.ic_trash,
                    R.string.chat_action_delete,
                    if (deleteAsAdmin) R.string.chat_action_delete_admin_hint else null
                )

                MessageActionKind.RETRY -> Triple(
                    R.drawable.ic_chat_retry,
                    R.string.chat_action_retry,
                    null
                )

                MessageActionKind.DISCARD -> Triple(
                    R.drawable.ic_trash,
                    R.string.chat_action_discard,
                    null
                )
            }
            val danger = action == MessageActionKind.DELETE || action == MessageActionKind.DISCARD
            val color = if (danger) CoralRed else IceWhite
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) { onAction(action) }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
                val firstName = senderName?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }
                Text(
                    if (action == MessageActionKind.PROFILE && firstName != null) {
                        stringResource(R.string.chat_action_profile_named, firstName)
                    } else {
                        stringResource(label)
                    },
                    style = ChatText.body.copy(color = color, fontSize = 17.sp),
                    modifier = Modifier.weight(1f)
                )
                hint?.let { Text(stringResource(it), style = ChatText.small) }
            }
        }
    }
}

@Composable
fun DeleteMessageDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KuroiBlack,
        title = {
            Text(
                stringResource(R.string.chat_delete_confirm_title),
                style = ChatText.header
            )
        },
        text = {
            Text(
                stringResource(R.string.chat_delete_confirm_body),
                style = ChatText.body.copy(color = SteelGray)
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    stringResource(R.string.chat_delete_confirm),
                    style = ChatText.body.copy(color = CoralRed)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(R.string.chat_cancel),
                    style = ChatText.body
                )
            }
        },
    )
}

// ---------------------------------------------------------------- attach

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachSheet(
    attach: AttachState,
    onTab: (AttachTab) -> Unit,
    onPhotosPicked: (List<String>) -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onCaption: (String) -> Unit,
    onSendPhotos: () -> Unit,
    onRideSelected: (String) -> Unit,
    onShareRide: () -> Unit,
    onRetryRides: () -> Unit,
    onDismiss: () -> Unit,
) {
    val room =
        (SendPhotosUseCase.MAX_PHOTOS - attach.photos.size - attach.preparing).coerceAtLeast(1)
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = SendPhotosUseCase.MAX_PHOTOS),
    ) { uris -> if (uris.isNotEmpty()) onPhotosPicked(uris.take(room).map { it.toString() }) }
    val pick =
        { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = KuroiBlack
    ) {
        AttachContent(
            attach,
            onTab,
            pick,
            onRemovePhoto,
            onCaption,
            onSendPhotos,
            onRideSelected,
            onShareRide,
            onRetryRides
        )
    }
}

@Composable
fun AttachContent(
    attach: AttachState,
    onTab: (AttachTab) -> Unit,
    onPick: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onCaption: (String) -> Unit,
    onSendPhotos: () -> Unit,
    onRideSelected: (String) -> Unit,
    onShareRide: () -> Unit,
    onRetryRides: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(ObsidianBlack)
                .border(1.dp, GraphiteSlate, RoundedCornerShape(18.dp))
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AttachTab.entries.forEach { tab ->
                val selected = attach.tab == tab
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) ElectricCyan else Color.Transparent)
                        .selectable(selected = selected, role = Role.Tab) { onTab(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(if (tab == AttachTab.PHOTOS) R.string.chat_attach_photos else R.string.chat_attach_ride),
                        style = ChatText.rowTitle.copy(color = if (selected) ObsidianBlack else IceWhite),
                    )
                }
            }
        }
        when (attach.tab) {
            AttachTab.PHOTOS -> PhotosTab(attach, onPick, onRemovePhoto, onCaption, onSendPhotos)
            AttachTab.RIDE -> RideTab(attach, onRideSelected, onShareRide, onRetryRides)
        }
    }
}

@Composable
private fun PhotosTab(
    attach: AttachState,
    onPick: () -> Unit,
    onRemove: (Int) -> Unit,
    onCaption: (String) -> Unit,
    onSend: () -> Unit
) {
    val count = attach.photos.size
    Text(
        when {
            attach.preparing > 0 -> stringResource(R.string.chat_attach_preparing)
            count > 0 -> pluralStringResource(R.plurals.chat_attach_photos_ready, count, count)
            else -> stringResource(R.string.chat_attach_photos)
        },
        style = ChatText.header.copy(fontSize = 20.sp),
    )
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        attach.photos.forEachIndexed { index, photo ->
            Box(Modifier
                .size(104.dp)
                .clip(RoundedCornerShape(16.dp))) {
                ChatPhoto(
                    ChatImage(null, null, photo.localPath, photo.width, photo.height),
                    Modifier.size(104.dp)
                )
                IconButton(
                    onClick = { onRemove(index) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC0B0D10)),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        stringResource(R.string.chat_attach_remove_photo),
                        tint = IceWhite,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        repeat(attach.preparing) {
            Box(
                Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianBlack),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = CyberCyan,
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            }
        }
        if (count + attach.preparing < SendPhotosUseCase.MAX_PHOTOS) {
            Box(
                Modifier
                    .size(width = if (count == 0) 104.dp else 52.dp, height = 104.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, Color(0xFF2F3846), RoundedCornerShape(16.dp))
                    .clickable(onClick = onPick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_image_plus),
                    contentDescription = stringResource(if (count == 0) R.string.chat_attach_pick else R.string.chat_attach_add_more),
                    tint = CyberCyan,
                )
            }
        }
    }
    if (count > 0) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.chat_attach_caption), style = ChatText.label)
                Text(stringResource(R.string.chat_attach_caption_optional), style = ChatText.small)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianBlack)
                    .border(1.dp, GraphiteSlate, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    value = attach.caption,
                    onValueChange = onCaption,
                    singleLine = true,
                    textStyle = ChatText.body,
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(CyberCyan),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    Text(stringResource(R.string.chat_attach_photos_note), style = ChatText.small)
    PrimaryButton(
        text = if (count > 0) pluralStringResource(
            R.plurals.chat_attach_send_photos,
            count,
            count
        ) else stringResource(R.string.chat_attach_pick),
        enabled = attach.preparing == 0,
        onClick = if (count > 0) onSend else onPick,
    )
}

@Composable
private fun RideTab(
    attach: AttachState,
    onSelect: (String) -> Unit,
    onShare: () -> Unit,
    onRetry: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    Text(stringResource(R.string.chat_attach_ride), style = ChatText.header)
    Text(stringResource(R.string.chat_attach_rides_sub), style = ChatText.small)
    val rides = attach.rides
    when {
        attach.ridesLoading && rides == null -> Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = CyberCyan, modifier = Modifier.size(28.dp))
        }

        attach.ridesError != null && rides == null -> Column(
            verticalArrangement = Arrangement.spacedBy(
                8.dp
            )
        ) {
            Text(stringResource(R.string.chat_error_generic), style = ChatText.small)
            TextButton(onClick = onRetry) {
                Text(
                    stringResource(R.string.chat_retry),
                    style = ChatText.body.copy(color = CyberCyan)
                )
            }
        }

        rides.isNullOrEmpty() -> Text(
            stringResource(R.string.chat_attach_no_rides),
            style = ChatText.body
        )

        else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rides.forEach { ride ->
                RideChoice(
                    ride,
                    selected = ride.id == attach.selectedRideId,
                    locale = locale,
                    onClick = { onSelect(ride.id) })
            }
        }
    }
    PrimaryButton(
        stringResource(R.string.chat_attach_share_ride),
        enabled = attach.selectedRideId != null,
        onClick = onShare
    )
}

@Composable
private fun RideChoice(
    ride: ShareableRide,
    selected: Boolean,
    locale: java.util.Locale,
    onClick: () -> Unit
) {
    val zone = runCatching { ZoneId.of(ride.timeZone) }.getOrDefault(ZoneId.systemDefault())
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Teal else ObsidianBlack)
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) CyberCyan else GraphiteSlate,
                RoundedCornerShape(16.dp)
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(52.dp)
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
            ride.coverImageUrl?.let {
                coil3.compose.AsyncImage(
                    model = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a", locale)
                    .format(ride.startsAt.atZone(zone)).uppercase(locale),
                style = ChatText.tiny.copy(color = CyberCyan),
            )
            Text(
                ride.title,
                style = ChatText.rowTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                stringResource(if (ride.isOrganizer) R.string.chat_attach_you_organize else R.string.chat_attach_you_going) + " · " +
                        pluralStringResource(
                            R.plurals.chat_ride_going,
                            ride.participantCount,
                            ride.participantCount
                        ),
                style = ChatText.small,
            )
        }
    }
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ElectricCyan, contentColor = ObsidianBlack,
            disabledContainerColor = GraphiteSlate, disabledContentColor = SteelGray,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) { Text(text, style = ChatText.button) }
}

// ---------------------------------------------------------------- photo viewer

/** Full-screen swipeable photos of one message. */
@Composable
fun PhotoViewer(images: List<ChatImage>, startIndex: Int, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        PhotoViewerContent(images, startIndex, onDismiss)
    }
}

@Composable
fun PhotoViewerContent(images: List<ChatImage>, startIndex: Int, onDismiss: () -> Unit) {
    val pager = rememberPagerState(
        initialPage = startIndex.coerceIn(
            0,
            (images.size - 1).coerceAtLeast(0)
        )
    ) { images.size }
    Box(Modifier
        .fillMaxSize()
        .background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
            val description = stringResource(R.string.chat_photo_n, page + 1, images.size)
            ChatPhoto(
                images[page],
                Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = description },
                contentScale = ContentScale.Fit,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0x99000000))
            ) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    stringResource(R.string.chat_back),
                    tint = IceWhite
                )
            }
            Box(Modifier.weight(1f))
            if (images.size > 1) Text(
                "${pager.currentPage + 1} / ${images.size}",
                style = ChatText.body
            )
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun MessageActionsPreview() {
    TheRidersTheme {
        Column(Modifier.background(KuroiBlack)) {
            MessageActionsContent(
                messageActions(
                    ChatPreviewSamples.messages[6],
                    isAdmin = true,
                    isPinned = false,
                    canWrite = true
                ),
                deleteAsAdmin = false,
                onAction = {},
            )
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun AttachPhotosPreview() {
    TheRidersTheme {
        Column(Modifier
            .background(KuroiBlack)
            .padding(top = 12.dp)) {
            AttachContent(
                AttachState(
                    photos = listOf(
                        com.theriders.domain.chat.model.OutgoingPhoto(
                            "/x.jpg",
                            1080,
                            1440
                        )
                    ), preparing = 1, caption = "Sunrise from the top"
                ),
                {}, {}, {}, {}, {}, {}, {}, {},
            )
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun AttachRidePreview() {
    TheRidersTheme {
        Column(Modifier
            .background(KuroiBlack)
            .padding(top = 12.dp)) {
            AttachContent(
                AttachState(
                    tab = AttachTab.RIDE,
                    rides = ChatPreviewSamples.shareableRides,
                    selectedRideId = "r1"
                ),
                {}, {}, {}, {}, {}, {}, {}, {},
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun PhotoViewerPreview() {
    TheRidersTheme {
        PhotoViewerContent(
            (ChatPreviewSamples.messages[4].content as MessageContent.Photos).images,
            1,
            onDismiss = {})
    }
}

@Preview
@Composable
private fun DeleteDialogPreview() {
    TheRidersTheme { DeleteMessageDialog({}, {}) }
}
