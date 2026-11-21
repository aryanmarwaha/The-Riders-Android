package com.theriders.ui.pages.chat.thread.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.theriders.R
import com.theriders.domain.chat.model.ChatImage
import com.theriders.domain.chat.model.ChatRide
import com.theriders.domain.chat.model.MessageContent
import com.theriders.domain.model.ride.RideStatus
import com.theriders.ui.pages.chat.common.ChatAvatar
import com.theriders.ui.pages.chat.common.ChatText
import com.theriders.ui.pages.chat.common.avatarColor
import com.theriders.ui.pages.chat.thread.mapper.BubbleStatus
import com.theriders.ui.pages.chat.thread.mapper.ReplyPreview
import com.theriders.ui.pages.chat.thread.mapper.ThreadItem
import com.theriders.ui.pages.chat.thread.mapper.ThreadUiMapper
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
import com.theriders.ui.theme.contants.SpotsGreen
import com.theriders.ui.theme.contants.SteelGray
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Bubbles never get wider than this share of the screen. */
private const val BubbleMaxFraction = 0.78f
private val AvatarSize = 28.dp
private val PhotoWidth = 240.dp
private val RideCardWidth = 260.dp
private val MediaInset = 3.dp
private val BodyStyle = ChatText.body.copy(fontSize = 15.sp, lineHeight = 20.sp)

/**
 * One message row: avatar (others), the bubble with its name / reply quote / content and the time + ticks inside,
 * and (only for the viewer's own messages) "Not sent · Tap to retry" or "Seen by N" underneath.
 *
 * The whole row is the touch target: long-press anywhere opens the message options, tap retries a failed send.
 * Photos, ride cards and reply quotes keep their own tap and forward long-press to the row.
 *
 * @param highlighted the row's options sheet is open.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    item: ThreadItem.Bubble,
    onLongPress: () -> Unit,
    onFailedClick: () -> Unit,
    onRideClick: (rideId: String) -> Unit,
    onPhotoClick: (index: Int) -> Unit,
    onReplyClick: (messageId: String) -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val message = item.message
    val mine = message.isMine
    val failed = item.status == BubbleStatus.Failed
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val highlight by animateColorAsState(
        if (pressed || highlighted) CyberCyan.copy(alpha = 0.12f) else Color.Transparent,
        label = "rowHighlight",
    )
    val maxBubble = LocalConfiguration.current.screenWidthDp.dp * BubbleMaxFraction
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = if (item.isFirstInGroup) 6.dp else 0.dp)
            .background(highlight)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = if (failed) stringResource(R.string.chat_action_retry) else null,
                onLongClickLabel = stringResource(R.string.chat_message_options),
                onClick = { if (failed) onFailedClick() },
                onLongClick = onLongPress,
            )
            .padding(horizontal = 12.dp, vertical = 1.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!mine) {
            if (item.showAvatar) {
                ChatAvatar(
                    message.sender?.displayName,
                    seed = message.sender?.userId.orEmpty(),
                    size = AvatarSize
                )
            } else {
                Spacer(Modifier.width(AvatarSize))
            }
            Spacer(Modifier.width(8.dp))
        }
        Column(
            Modifier.widthIn(max = maxBubble),
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            BubbleContent(item, onLongPress, onRideClick, onPhotoClick, onReplyClick)
            if (failed) {
                Text(
                    stringResource(R.string.chat_status_failed),
                    style = ChatText.tiny.copy(color = CoralRed, fontWeight = FontWeight.Normal),
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
            item.seenBy?.let { count ->
                Text(
                    pluralStringResource(R.plurals.chat_status_seen_by, count, count),
                    style = ChatText.tiny.copy(
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun BubbleContent(
    item: ThreadItem.Bubble,
    onLongPress: () -> Unit,
    onRideClick: (String) -> Unit,
    onPhotoClick: (Int) -> Unit,
    onReplyClick: (String) -> Unit,
) {
    val mine = item.message.isMine
    val failed = item.status == BubbleStatus.Failed
    val shape = bubbleShape(mine, item.isFirstInGroup, item.isLastInGroup)
    val ink = when {
        failed -> BubbleInk.Failed
        mine -> BubbleInk.Mine
        else -> BubbleInk.Theirs
    }
    val surface = Modifier
        .clip(shape)
        .background(if (mine && !failed) ElectricCyan else MidnightSlate)
        .then(if (failed) Modifier.border(1.dp, CoralRed, shape) else Modifier)
    val header: @Composable () -> Unit = {
        if (item.showName || item.reply != null) {
            Column {
                SenderName(item)
                item.reply?.let { ReplyQuote(it, mine && !failed, onReplyClick, onLongPress) }
            }
        }
    }
    val meta: @Composable () -> Unit = { MessageMeta(item.meta, item.status, ink) }

    when (val content = item.message.content) {
        is MessageContent.Text -> TextWithMeta(
            text = content.text,
            style = BodyStyle.copy(color = ink.text),
            meta = meta,
            header = header,
            modifier = surface.padding(start = 11.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
        )

        is MessageContent.Photos -> {
            val caption = content.caption?.takeIf { it.isNotBlank() }
            if (caption == null && !item.showName && item.reply == null) {
                Box {
                    PhotoGrid(content.images, shape, onPhotoClick, onLongPress = onLongPress)
                    MetaPill(
                        item.meta,
                        item.status,
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    )
                }
            } else {
                MediaBubble(surface, PhotoWidth, header, caption, ink, meta) { inner ->
                    PhotoGrid(content.images, inner, onPhotoClick, onLongPress = onLongPress)
                }
            }
        }

        is MessageContent.Ride -> {
            val comment = content.comment?.takeIf { it.isNotBlank() }
            val open: () -> Unit = { content.ride?.let { onRideClick(it.id) } }
            if (comment == null && !item.showName && item.reply == null) {
                RideMessageCard(
                    ride = content.ride,
                    shape = shape,
                    onClick = open,
                    onLongPress = onLongPress,
                    footerEnd = {
                        MessageMeta(
                            item.meta,
                            item.status,
                            if (mine && !failed) BubbleInk.MineOnDark else ink
                        )
                    },
                )
            } else {
                MediaBubble(surface, RideCardWidth, header, comment, ink, meta) { inner ->
                    RideMessageCard(content.ride, inner, open, onLongPress = onLongPress)
                }
            }
        }

        MessageContent.Deleted -> TextWithMeta(
            text = stringResource(R.string.chat_message_deleted),
            style = BodyStyle.copy(
                color = SteelGray,
                fontStyle = FontStyle.Italic,
                fontSize = 14.sp
            ),
            meta = { MessageMeta(item.meta, null, BubbleInk.Theirs) },
            header = { if (item.showName) SenderName(item) },
            modifier = Modifier
                .clip(shape)
                .border(1.dp, GraphiteSlate, shape)
                .padding(start = 11.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
        )

        is MessageContent.System -> Unit // rendered as SystemLine
    }
}

/** Photos / ride card inside a bubble, with the name or reply above and the caption + meta below. */
@Composable
private fun MediaBubble(
    surface: Modifier,
    mediaWidth: Dp,
    header: @Composable () -> Unit,
    caption: String?,
    ink: BubbleInk,
    meta: @Composable () -> Unit,
    media: @Composable (inner: Shape) -> Unit,
) {
    Column(surface
        .width(mediaWidth + MediaInset * 2)
        .padding(MediaInset)) {
        Box(Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp)) { header() }
        val inner = if (caption == null) RoundedCornerShape(13.dp)
        else RoundedCornerShape(
            topStart = 13.dp,
            topEnd = 13.dp,
            bottomStart = 4.dp,
            bottomEnd = 4.dp
        )
        media(inner)
        if (caption != null) {
            TextWithMeta(
                caption,
                BodyStyle.copy(color = ink.text),
                meta,
                Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 7.dp, top = 5.dp, bottom = 4.dp),
            )
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(end = 7.dp, top = 4.dp, bottom = 3.dp),
                contentAlignment = Alignment.CenterEnd,
            ) { meta() }
        }
    }
}

@Composable
private fun SenderName(item: ThreadItem.Bubble) {
    if (!item.showName) return
    val sender = item.message.sender
    Text(
        sender?.displayName?.substringBefore(' ') ?: stringResource(R.string.chat_someone),
        style = ChatText.tiny.copy(
            color = avatarColor(sender?.userId.orEmpty()).lighten(),
            fontWeight = FontWeight.Bold,
            lineHeight = 16.sp,
        ),
        modifier = Modifier.padding(bottom = 1.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReplyQuote(
    reply: ReplyPreview,
    onCyan: Boolean,
    onReplyClick: (String) -> Unit,
    onLongPress: () -> Unit,
) {
    val accent = if (onCyan) ObsidianBlack else CyberCyan
    val body = if (onCyan) ObsidianBlack.copy(alpha = 0.8f) else IceWhite.copy(alpha = 0.8f)
    Row(
        Modifier
            .padding(top = 2.dp, bottom = 5.dp)
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(8.dp))
            .background(if (onCyan) Color(0x1F0B0D10) else Color(0x47000000))
            .combinedClickable(
                onClick = { onReplyClick(reply.messageId) },
                onLongClick = onLongPress
            ),
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(accent)
        )
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            if (reply.author.isNotEmpty()) {
                Text(
                    reply.author,
                    style = ChatText.tiny.copy(color = accent, fontWeight = FontWeight.Bold)
                )
            }
            Text(
                reply.text,
                style = ChatText.small.copy(color = body),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Rounded bubble; the corner next to the sender's side is tight inside a group. */
fun bubbleShape(mine: Boolean, first: Boolean, last: Boolean): Shape {
    val big = 16.dp
    val small = 5.dp
    return if (mine) {
        RoundedCornerShape(
            topStart = big,
            topEnd = if (first) big else small,
            bottomEnd = small,
            bottomStart = big,
        )
    } else {
        RoundedCornerShape(
            topStart = if (first) big else small,
            topEnd = big,
            bottomEnd = big,
            bottomStart = small,
        )
    }
}

/** Up to 4 thumbnails in a grid ("+N" on the last one); tap opens the viewer, long-press goes to [onLongPress]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoGrid(
    images: List<ChatImage>,
    shape: Shape,
    onPhotoClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
) {
    val label = pluralStringResource(R.plurals.chat_attach_photos_ready, images.size, images.size)
    Column(
        modifier
            .width(PhotoWidth)
            .clip(shape)
            .semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val shown = images.take(4)
        val rows = when (shown.size) {
            1 -> listOf(listOf(0))
            2 -> listOf(listOf(0, 1))
            3 -> listOf(listOf(0, 1), listOf(2))
            else -> listOf(listOf(0, 1), listOf(2, 3))
        }
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { index ->
                    val image = shown[index]
                    val height =
                        if (shown.size == 1) PhotoWidth * ((image.height
                            ?: 3).toFloat() / (image.width
                            ?: 4)).coerceIn(0.6f, 1.3f)
                        else 118.dp
                    Box(
                        Modifier
                            .weight(1f)
                            .height(height)
                            .background(KuroiBlack)
                            .combinedClickable(
                                onClick = { onPhotoClick(index) },
                                onLongClick = onLongPress
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        ChatPhoto(image, Modifier.matchParentSize())
                        if (index == 3 && images.size > 4) {
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .background(Color(0x99000000)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+${images.size - 4}", style = ChatText.header)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A chat photo: the local JPEG while sending, else the (presigned) URL. */
@Composable
fun ChatPhoto(
    image: ChatImage,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val model: Any? = image.localPath?.let { java.io.File(it) } ?: image.url
    if (model == null) {
        Box(modifier.background(Brush.linearGradient(listOf(Color(0xFF1F3B52), Color(0xFF12202D)))))
    } else {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

/** Live ride card inside a message (tap → ride details); [footerEnd] sits at the end of its bottom row. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RideMessageCard(
    ride: ChatRide?,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    footerEnd: (@Composable () -> Unit)? = null,
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(
        modifier
            .width(RideCardWidth)
            .clip(shape)
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, shape)
            .combinedClickable(
                onClickLabel = if (ride != null) stringResource(R.string.chat_ride_view) else null,
                onClick = { if (ride != null) onClick() },
                onLongClick = onLongPress,
            ),
    ) {
        if (ride == null) {
            Row(
                Modifier.padding(14.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.chat_ride_unavailable),
                    style = ChatText.small,
                    modifier = Modifier.weight(1f),
                )
                footerEnd?.invoke()
            }
        } else {
            RideCardBody(ride, locale, footerEnd)
        }
    }
}

@Composable
private fun RideCardBody(
    ride: ChatRide,
    locale: java.util.Locale,
    footerEnd: (@Composable () -> Unit)?
) {
    Column {
        Box(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .background(Brush.linearGradient(listOf(Color(0xFF1F3B52), Color(0xFF12202D))))
        ) {
            ride.coverImageUrl?.let {
                AsyncImage(
                    model = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            val spots = ride.maxParticipants?.let { (it - ride.participantCount).coerceAtLeast(0) }
            if (spots != null && ride.status == RideStatus.SCHEDULED) {
                Row(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xD90B0D10))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (spots > 0) SpotsGreen else CoralRed)
                    )
                    Text(
                        pluralStringResource(
                            R.plurals.chat_ride_spots_left,
                            spots,
                            spots
                        ).uppercase(locale),
                        style = ChatText.tiny.copy(
                            color = IceWhite,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        ),
                    )
                }
            }
        }
        Column(
            Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            ride.startsAt?.let {
                Text(
                    DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a", locale)
                        .format(it.atZone(ZoneId.systemDefault())).uppercase(locale),
                    style = ChatText.tiny.copy(
                        color = CyberCyan,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    ),
                )
            }
            Text(
                ride.title,
                style = ChatText.rowTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    pluralStringResource(
                        R.plurals.chat_ride_going,
                        ride.participantCount,
                        ride.participantCount
                    ),
                    style = ChatText.small,
                    modifier = Modifier.weight(1f),
                )
                footerEnd?.invoke()
            }
        }
    }
}

/** Centered server line: "**Aryan** added the ride **Sunday Nandi Hills run**". */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SystemLine(
    item: ThreadItem.System,
    onLongPress: () -> Unit,
    onRideClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val content = item.message.content as? MessageContent.System
    Box(modifier
        .fillMaxWidth()
        .padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(
            buildAnnotatedString {
                val actor = content?.actor?.displayName
                val rideTitle = content?.ride?.title
                val text = item.text
                var cursor = 0
                listOfNotNull(actor, rideTitle).forEach { bold ->
                    val at = text.indexOf(bold, cursor)
                    if (at >= 0) {
                        append(text.substring(cursor, at))
                        withStyle(
                            SpanStyle(
                                color = IceWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) { append(bold) }
                        cursor = at + bold.length
                    }
                }
                append(text.substring(cursor))
            },
            style = ChatText.small,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .combinedClickable(
                    onClick = { content?.ride?.let { onRideClick(it.id) } },
                    onLongClick = onLongPress,
                ),
        )
    }
}

@Composable
fun DayChip(label: String, modifier: Modifier = Modifier) {
    Box(modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(
            label,
            style = ChatText.tiny,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(KuroiBlack)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

private fun Color.lighten(): Color = Color(
    red = red + (1f - red) * 0.45f,
    green = green + (1f - green) * 0.45f,
    blue = blue + (1f - blue) * 0.45f,
    alpha = alpha,
)

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun MessageBubblesPreview() {
    TheRidersTheme {
        val resources = LocalContext.current.resources
        val items = ThreadUiMapper.items(
            ChatPreviewSamples.messages, ChatPreviewSamples.members, null, resources,
            java.util.Locale.US, ChatPreviewSamples.now,
        )
        Column(
            Modifier
                .background(ObsidianBlack)
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items.forEach { item ->
                when (item) {
                    is ThreadItem.Day -> DayChip(item.label)
                    is ThreadItem.System -> SystemLine(item, onLongPress = {}, onRideClick = {})
                    is ThreadItem.Bubble -> MessageBubble(item, {}, {}, {}, {}, {})
                }
            }
        }
    }
}
