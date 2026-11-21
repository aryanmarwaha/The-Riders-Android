package com.theriders.ui.pages.chat.inbox.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.ui.pages.chat.common.ChatText
import com.theriders.ui.pages.chat.inbox.contract.InboxFilter
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.ObsidianBlack

/**
 * Single-choice chips under the inbox search: All · Unread (count of chats) · Crews · Direct · Ended rides
 * (only when [showEnded]). Scrolls edge to edge; [contentPadding] lines the first chip up with the header.
 */
@Composable
fun InboxFilterChips(
    selected: InboxFilter,
    unreadChats: Int,
    showEnded: Boolean,
    onSelect: (InboxFilter) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
) {
    val filters = InboxFilter.entries.filter { it != InboxFilter.ENDED || showEnded }
    LazyRow(
        modifier.selectableGroup(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(filters, key = { it.name }) { filter ->
            FilterChip(
                label = stringResource(filter.labelRes()),
                count = if (filter == InboxFilter.UNREAD) unreadChats else 0,
                selected = filter == selected,
                onClick = { onSelect(filter) },
            )
        }
    }
}

@Composable
private fun FilterChip(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val fill by animateColorAsState(
        if (selected) ElectricCyan else Color.Transparent,
        label = "chipFill"
    )
    val ink by animateColorAsState(if (selected) ObsidianBlack else ChipText, label = "chipInk")
    val description = if (count > 0) pluralStringResource(
        R.plurals.chat_filter_unread_cd,
        count,
        label,
        count
    ) else label
    // 48dp touch target around a 36dp chip.
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .height(36.dp)
                .clip(shape)
                .background(fill)
                .border(1.dp, if (selected) ElectricCyan else GraphiteSlate, shape)
                .padding(horizontal = 14.dp)
                .clearAndSetSemantics { },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                label,
                style = ChatText.body.copy(
                    color = ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )
            if (count > 0) {
                Box(
                    Modifier
                        .heightIn(min = 20.dp)
                        .widthIn(min = 20.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) ObsidianBlack else ElectricCyan)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (count > 99) "99+" else count.toString(),
                        style = ChatText.tiny.copy(
                            color = if (selected) ElectricCyan else ObsidianBlack,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

private val ChipText = Color(0xFFC9D0DA)

private fun InboxFilter.labelRes(): Int = when (this) {
    InboxFilter.ALL -> R.string.chat_filter_all
    InboxFilter.UNREAD -> R.string.chat_filter_unread
    InboxFilter.CREWS -> R.string.chat_filter_crews
    InboxFilter.DIRECT -> R.string.chat_filter_direct
    InboxFilter.ENDED -> R.string.chat_filter_ended
}

@Preview(widthDp = 390)
@Composable
private fun InboxFilterChipsPreview() {
    TheRidersTheme {
        Box(Modifier
            .background(ObsidianBlack)
            .padding(vertical = 8.dp)) {
            InboxFilterChips(InboxFilter.UNREAD, unreadChats = 3, showEnded = true, onSelect = {})
        }
    }
}
