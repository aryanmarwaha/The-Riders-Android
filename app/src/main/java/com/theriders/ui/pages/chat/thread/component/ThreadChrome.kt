package com.theriders.ui.pages.chat.thread.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.chat.model.ConnectionState
import com.theriders.domain.chat.model.Conversation
import com.theriders.domain.chat.model.TypingUser
import com.theriders.ui.pages.chat.common.ChatAvatar
import com.theriders.ui.pages.chat.common.ChatFormat
import com.theriders.ui.pages.chat.common.ChatIconButton
import com.theriders.ui.pages.chat.common.ChatText
import com.theriders.ui.pages.chat.thread.contract.ComposerState
import com.theriders.ui.pages.chat.thread.mapper.ThreadUiMapper
import com.theriders.ui.preview.ChatPreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.MidnightSlate
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray

/** Back · logo + title + (typing… | N members) · info. Tapping the title opens chat info. */
@Composable
fun ThreadHeader(
    conversation: Conversation?,
    typing: List<TypingUser>,
    onBack: () -> Unit,
    onInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChatIconButton(
                R.drawable.ic_chevron_left,
                stringResource(R.string.chat_back),
                onClick = onBack
            )
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = conversation != null, onClick = onInfo),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (conversation != null) {
                    ChatAvatar(
                        conversation.title,
                        seed = conversation.id,
                        size = 40.dp,
                        shape = RoundedCornerShape(13.dp),
                        pictureUrl = conversation.pictureUrl
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            conversation.title,
                            style = ChatText.rowTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val typingText = ThreadUiMapper.typingText(typing, resources)
                        Text(
                            typingText ?: pluralStringResource(
                                R.plurals.chat_members_count,
                                conversation.memberCount,
                                conversation.memberCount
                            ),
                            style = ChatText.small.copy(color = if (typingText != null) CyberCyan else SteelGray),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            IconButton(onClick = onInfo, enabled = conversation != null) {
                Icon(
                    painterResource(R.drawable.ic_info),
                    contentDescription = stringResource(R.string.chat_info_open),
                    tint = IceWhite
                )
            }
        }
        HorizontalDivider(color = MidnightSlate)
    }
}

/** "PINNED · 1 OF 2" + the pinned text; tap jumps to it and cycles. */
@Composable
fun PinnedBanner(
    preview: String,
    position: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(KuroiBlack)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_chat_pin),
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(16.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    if (count > 1) stringResource(
                        R.string.chat_pinned_counter,
                        position,
                        count
                    ).uppercase() else stringResource(R.string.chat_pinned).uppercase(),
                    style = ChatText.label.copy(color = CyberCyan, letterSpacing = 1.sp),
                )
                Text(
                    preview,
                    style = ChatText.small.copy(color = Color(0xFFB9C2CE), fontSize = 14.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        HorizontalDivider(color = MidnightSlate)
    }
}

/** Yellow strip while reconnecting / offline. */
@Composable
fun ConnectionBanner(connection: ConnectionState, modifier: Modifier = Modifier) {
    if (connection == ConnectionState.LIVE) return
    Text(
        stringResource(if (connection == ConnectionState.CONNECTING) R.string.chat_banner_connecting else R.string.chat_banner_offline),
        style = ChatText.small.copy(color = Color(0xFFFFC857), fontWeight = FontWeight.SemiBold),
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF2A2410))
            .padding(8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Three pulsing dots + "Meera is typing…". */
@Composable
fun TypingIndicator(typing: List<TypingUser>, modifier: Modifier = Modifier) {
    val text = ThreadUiMapper.typingText(typing, LocalContext.current.resources) ?: return
    val transition = rememberInfiniteTransition(label = "typing")
    val pulse by transition.animateFloat(
        0.35f,
        1f,
        infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "dots"
    )
    Row(
        modifier
            .padding(start = 4.dp, top = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(MidnightSlate)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            repeat(3) { i ->
                Box(
                    Modifier
                        .size(6.dp)
                        .alpha((if (i == 1) pulse else 1.35f - pulse).coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(SteelGray)
                )
            }
        }
        Text(text, style = ChatText.small)
    }
}

/** Attach · text field · send. Shows the reply / edit chip above the field. */
@Composable
fun Composer(
    composer: ComposerState,
    enabled: Boolean,
    disabledText: String?,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onAttach: () -> Unit,
    onCancelMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    Column(modifier
        .fillMaxWidth()
        .background(ObsidianBlack)) {
        HorizontalDivider(color = MidnightSlate)
        if (!enabled) {
            Text(
                disabledText.orEmpty(),
                style = ChatText.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            )
        } else {
            ComposerInput(composer, onTextChange, onSend, onAttach, onCancelMode)
        }
    }
}

@Composable
private fun ComposerInput(
    composer: ComposerState,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onAttach: () -> Unit,
    onCancelMode: () -> Unit,
) {
    val resources = LocalContext.current.resources
    Column {
        val reply = composer.replyTo
        val editing = composer.editing
        if (reply != null || editing != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier
                    .size(width = 3.dp, height = 34.dp)
                    .background(CyberCyan))
                Column(Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)) {
                    Text(
                        if (editing != null) stringResource(R.string.chat_editing)
                        else stringResource(
                            R.string.chat_replying_to,
                            ChatFormat.name(reply!!, resources)
                        ),
                        style = ChatText.tiny.copy(color = CyberCyan),
                    )
                    Text(
                        ChatFormat.preview(editing ?: reply, resources, withSender = false),
                        style = ChatText.small,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onCancelMode) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(if (editing != null) R.string.chat_cancel_edit else R.string.chat_cancel_reply),
                        tint = SteelGray,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (editing == null) {
                IconButton(onClick = onAttach, modifier = Modifier.size(44.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_chat_paperclip),
                        contentDescription = stringResource(R.string.chat_attach),
                        tint = SteelGray
                    )
                }
            }
            val hint = stringResource(R.string.chat_composer_hint)
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(KuroiBlack)
                    .border(1.dp, GraphiteSlate, RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (composer.text.isEmpty()) Text(
                    hint,
                    style = ChatText.body.copy(color = SteelGray)
                )
                BasicTextField(
                    value = composer.text,
                    onValueChange = onTextChange,
                    textStyle = ChatText.body,
                    cursorBrush = SolidColor(CyberCyan),
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = hint },
                )
            }
            val canSend = composer.text.isNotBlank()
            IconButton(
                onClick = onSend,
                enabled = canSend,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (canSend) ElectricCyan else KuroiBlack),
            ) {
                if (editing != null) {
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = stringResource(R.string.chat_save_edit),
                        tint = if (canSend) ObsidianBlack else SteelGray,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        painterResource(R.drawable.ic_send),
                        contentDescription = stringResource(R.string.chat_send),
                        tint = if (canSend) ObsidianBlack else SteelGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun ThreadChromePreview() {
    TheRidersTheme {
        Column(Modifier.background(ObsidianBlack)) {
            ThreadHeader(
                ChatPreviewSamples.conversation,
                ChatPreviewSamples.typing,
                onBack = {},
                onInfo = {})
            PinnedBanner("Meet-up 5:15 at the Hebbal flyover petrol pump", 1, 2, onClick = {})
            ConnectionBanner(ConnectionState.CONNECTING)
            TypingIndicator(ChatPreviewSamples.typing, Modifier.padding(14.dp))
            Composer(
                ComposerState(text = "", replyTo = ChatPreviewSamples.messages[3]),
                enabled = true,
                disabledText = null,
                onTextChange = {},
                onSend = {},
                onAttach = {},
                onCancelMode = {},
            )
            Composer(
                ComposerState(),
                enabled = false,
                disabledText = "This chat is archived",
                onTextChange = {},
                onSend = {},
                onAttach = {},
                onCancelMode = {})
        }
    }
}
