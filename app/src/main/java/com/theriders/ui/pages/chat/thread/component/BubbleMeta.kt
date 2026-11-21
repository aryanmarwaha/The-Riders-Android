package com.theriders.ui.pages.chat.thread.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.ui.pages.chat.common.ChatText
import com.theriders.ui.pages.chat.thread.mapper.BubbleMeta
import com.theriders.ui.pages.chat.thread.mapper.BubbleStatus
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.MidnightSlate
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import kotlin.math.ceil
import kotlin.math.max

/** Text colours for a bubble's content and its meta line. */
data class BubbleInk(val text: Color, val meta: Color, val status: Color) {
    companion object {
        val Mine = BubbleInk(
            ObsidianBlack,
            ObsidianBlack.copy(alpha = 0.62f),
            ObsidianBlack.copy(alpha = 0.8f)
        )
        val Theirs = BubbleInk(IceWhite, SteelGray, SteelGray)

        /** The viewer's message on a dark surface (ride card): seen ticks turn cyan. */
        val MineOnDark = BubbleInk(IceWhite, SteelGray, CyberCyan)
        val Failed = BubbleInk(IceWhite, SteelGray, CoralRed)
        val OnPhoto = BubbleInk(IceWhite, IceWhite, IceWhite)
    }
}

/** "edited · 6:45 ✓✓": the bottom-end corner of a bubble. */
@Composable
fun MessageMeta(
    meta: BubbleMeta,
    status: BubbleStatus?,
    ink: BubbleInk,
    modifier: Modifier = Modifier
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val text =
            if (meta.edited) "${stringResource(R.string.chat_edited)} · ${meta.time}" else meta.time
        Text(text, style = MetaStyle.copy(color = ink.meta), maxLines = 1)
        val (icon, label) = when (status) {
            BubbleStatus.Sending -> R.drawable.ic_clock to R.string.chat_status_sending
            BubbleStatus.Failed -> R.drawable.ic_alert to R.string.chat_status_not_sent
            BubbleStatus.Sent -> R.drawable.ic_tick to R.string.chat_status_sent
            BubbleStatus.Seen -> R.drawable.ic_tick_double to R.string.chat_status_seen
            null -> return@Row
        }
        val round = status == BubbleStatus.Sending || status == BubbleStatus.Failed
        Icon(
            painterResource(icon),
            contentDescription = stringResource(label),
            tint = if (status == BubbleStatus.Seen || status == BubbleStatus.Failed) ink.status else ink.meta,
            modifier = if (round) Modifier.size(12.dp) else Modifier.size(
                width = 16.dp,
                height = 11.dp
            ),
        )
    }
}

/** The meta on a dark pill, for photos without a caption. */
@Composable
fun MetaPill(meta: BubbleMeta, status: BubbleStatus?, modifier: Modifier = Modifier) {
    MessageMeta(
        meta,
        status,
        BubbleInk.OnPhoto,
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x990B0D10))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

/**
 * Message text with the [meta] tucked into its bottom-end corner: on the last line when there is room after it,
 * otherwise on a line of its own (the WhatsApp layout). Width hugs the content, up to the incoming max width.
 */
@Composable
fun TextWithMeta(
    text: String,
    style: TextStyle,
    meta: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    // Filled by Text during its own measure, read right after in ours (not state: no recomposition loop).
    val textLayout = remember { arrayOfNulls<TextLayoutResult>(1) }
    Layout(
        contents = listOf(
            header,
            { Text(text, style = style, onTextLayout = { textLayout[0] = it }) },
            meta
        ),
        modifier = modifier,
    ) { (headerMeasurables, textMeasurables, metaMeasurables), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        // Sender name / reply quote above the text: the bubble is at least as wide as they are.
        val headerPlaceables = headerMeasurables.map { it.measure(loose) }
        val headerWidth = headerPlaceables.maxOfOrNull { it.width } ?: 0
        val headerHeight = headerPlaceables.sumOf { it.height }
        val textPlaceable = textMeasurables.first().measure(loose)
        val metaPlaceable = metaMeasurables.first().measure(Constraints(maxWidth = loose.maxWidth))
        val gap = 8.dp.roundToPx()

        val result = textLayout[0]
        val lastLine = result?.let { it.lineCount - 1 }
        val rtl = result != null && lastLine != null &&
                result.getParagraphDirection(result.getLineStart(lastLine)) == ResolvedTextDirection.Rtl
        val lastLineWidth = when {
            result == null || lastLine == null -> textPlaceable.width
            else -> ceil(result.getLineRight(lastLine) - result.getLineLeft(lastLine)).toInt()
        }
        val inlineWidth = lastLineWidth + gap + metaPlaceable.width
        // RTL text ends on the left, so the meta always gets its own line there.
        val fitsInline = !rtl && inlineWidth <= loose.maxWidth

        val bodyWidth = if (fitsInline) max(textPlaceable.width, inlineWidth) else max(
            textPlaceable.width,
            metaPlaceable.width
        )
        val width = max(bodyWidth, headerWidth).coerceIn(constraints.minWidth, loose.maxWidth)
        val bodyHeight = if (fitsInline) max(textPlaceable.height, metaPlaceable.height)
        else textPlaceable.height + metaPlaceable.height
        val height = (headerHeight + bodyHeight).coerceAtLeast(constraints.minHeight)

        layout(width, height) {
            var y = 0
            headerPlaceables.forEach { it.place(0, y); y += it.height }
            textPlaceable.place(0, y)
            // Nudged down a little so the meta's baseline sits just under the text's last baseline.
            val drop = if (fitsInline) MetaDrop.roundToPx() else 0
            metaPlaceable.place(width - metaPlaceable.width, height - metaPlaceable.height + drop)
        }
    }
}

private val MetaDrop = 2.dp

private val MetaStyle =
    ChatText.tiny.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal)

@Preview(widthDp = 320)
@Composable
private fun TextWithMetaPreview() {
    TheRidersTheme {
        Column(
            Modifier
                .background(ObsidianBlack)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val meta = BubbleMeta("6:45", edited = false)
            listOf(
                "In!",
                "I'll bring the spare tube and the pump.",
                "I'll bring the spare tube and the pump. Can someone check if the café at the top opens early",
            ).forEach { text ->
                Box(
                    Modifier
                        .widthIn(max = 260.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ElectricCyan)
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                ) {
                    TextWithMeta(
                        text,
                        ChatText.body.copy(
                            color = ObsidianBlack,
                            fontSize = 15.sp,
                            lineHeight = 20.sp
                        ),
                        meta = { MessageMeta(meta, BubbleStatus.Seen, BubbleInk.Mine) },
                    )
                }
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(MidnightSlate)
                    .padding(horizontal = 11.dp, vertical = 7.dp),
            ) {
                TextWithMeta(
                    "ok",
                    ChatText.body.copy(fontSize = 15.sp, lineHeight = 20.sp),
                    meta = { MessageMeta(meta.copy(edited = true), null, BubbleInk.Theirs) },
                )
            }
            MetaPill(meta, BubbleStatus.Sent)
        }
    }
}
