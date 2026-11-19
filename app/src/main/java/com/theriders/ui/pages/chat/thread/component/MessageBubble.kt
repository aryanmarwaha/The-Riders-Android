package com.theriders.ui.pages.chat.thread.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.theriders.R
import com.theriders.domain.chat.model.ChatImage
import com.theriders.domain.chat.model.ChatRide
import com.theriders.domain.chat.model.MessageContent
import com.theriders.domain.model.ride.RideStatus
import com.theriders.ui.pages.chat.common.ChatAvatar
import com.theriders.ui.pages.chat.common.ChatFormat
import com.theriders.ui.pages.chat.common.ChatText
import com.theriders.ui.pages.chat.common.avatarColor
import com.theriders.ui.pages.chat.thread.mapper.BubbleStatus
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

private val BubbleMaxWidth = 280.dp

/** One message (text / photos / ride / deleted) with its sender name, avatar, reply quote, time and status. */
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
) {
    val message = item.message
    val mine = message.isMine
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = if (item.isFirstInGroup) 6.dp else 0.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!mine) {
            if (item.showAvatar) {
                ChatAvatar(
                    message.sender?.displayName,
                    seed = message.sender?.userId.orEmpty(),
                    size = 30.dp
                )
            } else {
                Spacer(Modifier.width(30.dp))
            }
            Spacer(Modifier.width(8.dp))
        }
        Column(
            Modifier.widthIn(max = BubbleMaxWidth),
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (item.showName) {
                Text(
                    message.sender?.displayName?.substringBefore(' ')
                        ?: stringResource(R.string.chat_someone),
                    style = ChatText.tiny.copy(color = avatarColor(message.sender?.userId.orEmpty()).lighten()),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            val press = Modifier.combinedClickable(
                onClick = { if (item.status == BubbleStatus.Failed) onFailedClick() },
                onLongClick = onLongPress,
                onLongClickLabel = stringResource(R.string.chat_action_reply),
            )
            when (val content = message.content) {
                is MessageContent.Text -> TextBubble(content.text, item, press, onReplyClick)
                is MessageContent.Photos -> {
                    PhotoGrid(
                        images = content.images,
                        shape = bubbleShape(mine, item.isFirstInGroup, item.isLastInGroup),
                        onPhotoClick = onPhotoClick,
                        modifier = press,
                    )
                    if (!content.caption.isNullOrBlank()) CaptionText(content.caption!!)
                }

                is MessageContent.Ride -> {
                    RideMessageCard(
                        ride = content.ride,
                        shape = bubbleShape(mine, item.isFirstInGroup, item.isLastInGroup),
                        onClick = { content.ride?.let { onRideClick(it.id) } },
                        modifier = press,
                    )
                    if (!content.comment.isNullOrBlank()) CaptionText(content.comment!!)
                }

                MessageContent.Deleted -> Text(
                    stringResource(R.string.chat_message_deleted),
                    style = ChatText.small.copy(fontStyle = FontStyle.Italic, fontSize = 14.sp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color(0xFF2F3846), RoundedCornerShape(18.dp))
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                )

                is MessageContent.System -> Unit // rendered as SystemLine
            }
            if (item.footer != null || item.status != null) Footer(item, onFailedClick)
        }
    }
}

@Composable
private fun TextBubble(
    text: String,
    item: ThreadItem.Bubble,
    press: Modifier,
    onReplyClick: (String) -> Unit
) {
    val mine = item.message.isMine
    val failed = item.status == BubbleStatus.Failed
    val background = when {
        failed -> MidnightSlate
        mine -> ElectricCyan
        else -> MidnightSlate
    }
    val color = if (mine && !failed) ObsidianBlack else IceWhite
    Column(
        Modifier
            .clip(bubbleShape(mine, item.isFirstInGroup, item.isLastInGroup))
            .background(background)
            .then(
                if (failed) Modifier.border(
                    1.dp,
                    CoralRed,
                    bubbleShape(mine, item.isFirstInGroup, item.isLastInGroup)
                ) else Modifier
            )
            .then(press)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item.reply?.let { reply ->
            Column(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (mine) Color(0x1F0B0D10) else Color(0x33000000))
                    .clickable { onReplyClick(reply.messageId) }
                    .padding(start = 0.dp)
            ) {
                Row {
                    Box(
                        Modifier
                            .width(3.dp)
                            .height(38.dp)
                            .background(if (mine) ObsidianBlack else CyberCyan)
                    )
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        if (reply.author.isNotEmpty()) {
                            Text(
                                reply.author,
                                style = ChatText.tiny.copy(
                                    color = color,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Text(
                            reply.text,
                            style = ChatText.small.copy(color = color.copy(alpha = 0.85f)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Text(text, style = ChatText.body.copy(color = color, fontSize = 15.sp, lineHeight = 20.sp))
    }
}

@Composable
private fun CaptionText(text: String) {
    Text(
        text,
        style = ChatText.body.copy(fontSize = 15.sp),
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun Footer(item: ThreadItem.Bubble, onRetry: () -> Unit) {
    Row(
        Modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (val status = item.status) {
            BubbleStatus.Failed -> Text(
                stringResource(R.string.chat_status_failed),
                style = ChatText.tiny.copy(color = CoralRed, fontSize = 11.sp),
                modifier = Modifier.clickable(role = Role.Button, onClick = onRetry),
            )

            BubbleStatus.Sending -> Text(
                stringResource(R.string.chat_status_sending),
                style = ChatText.tiny.copy(fontSize = 11.sp)
            )

            else -> {
                item.footer?.let {
                    Text(
                        it,
                        style = ChatText.tiny.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal)
                    )
                }
                when (status) {
                    BubbleStatus.Sent -> Text(
                        stringResource(R.string.chat_status_sent),
                        style = ChatText.tiny.copy(fontSize = 11.sp)
                    )

                    BubbleStatus.Seen -> Text(
                        stringResource(R.string.chat_status_seen),
                        style = ChatText.tiny.copy(fontSize = 11.sp, color = CyberCyan)
                    )

                    is BubbleStatus.SeenBy -> Text(
                        pluralStringResource(
                            R.plurals.chat_status_seen_by,
                            status.count,
                            status.count
                        ),
                        style = ChatText.tiny.copy(fontSize = 11.sp, color = CyberCyan),
                    )

                    else -> Unit
                }
            }
        }
    }
}

/** Rounded bubble; the corner next to the sender's side is tight inside a group. */
fun bubbleShape(mine: Boolean, first: Boolean, last: Boolean): Shape {
    val big = 18.dp
    val small = 6.dp
    return if (mine) {
        RoundedCornerShape(
            topStart = big,
            topEnd = if (first) big else small,
            bottomEnd = small,
            bottomStart = big
        )
    } else {
        RoundedCornerShape(
            topStart = if (first) big else small,
            topEnd = big,
            bottomEnd = big,
            bottomStart = small
        )
    }
}

/** Up to 4 thumbnails in a grid ("+N" on the last one); tap opens the viewer. */
@Composable
fun PhotoGrid(
    images: List<ChatImage>,
    shape: Shape,
    onPhotoClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = pluralStringResource(R.plurals.chat_attach_photos_ready, images.size, images.size)
    Column(
        modifier
            .width(240.dp)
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
                        if (shown.size == 1) 240.dp * ((image.height ?: 3).toFloat() / (image.width
                            ?: 4)).coerceIn(0.6f, 1.3f)
                        else 118.dp
                    Box(
                        Modifier
                            .weight(1f)
                            .height(height)
                            .background(KuroiBlack)
                            .clickable { onPhotoClick(index) },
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

/** Live ride card inside a message (tap → ride details). */
@Composable
fun RideMessageCard(
    ride: ChatRide?,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(
        modifier
            .width(260.dp)
            .clip(shape)
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, shape)
            .clickable(
                enabled = ride != null,
                onClickLabel = stringResource(R.string.chat_ride_view),
                onClick = onClick
            ),
    ) {
        if (ride == null) {
            Text(
                stringResource(R.string.chat_ride_unavailable),
                style = ChatText.small,
                modifier = Modifier.padding(14.dp),
            )
        } else {
            RideCardBody(ride, locale)
        }
    }
}

@Composable
private fun RideCardBody(ride: ChatRide, locale: java.util.Locale) {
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
            Text(
                pluralStringResource(
                    R.plurals.chat_ride_going,
                    ride.participantCount,
                    ride.participantCount
                ), style = ChatText.small
            )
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
        Column(Modifier
            .background(ObsidianBlack)
            .padding(14.dp)) {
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
