package com.theriders.ui.pages.chat.addMembers.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.theriders.R
import com.theriders.domain.chat.model.ChatCandidate
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersIntent
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersState
import com.theriders.ui.pages.chat.common.ChatAvatar
import com.theriders.ui.pages.chat.common.ChatIconButton
import com.theriders.ui.pages.chat.common.ChatText
import com.theriders.ui.preview.ChatPreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.Teal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddMembersScreen(
    state: AddMembersState,
    onIntent: (AddMembersIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChatIconButton(
                R.drawable.ic_close,
                stringResource(R.string.chat_add_close),
                onClick = { onIntent(AddMembersIntent.CloseClicked) })
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.chat_add_title), style = ChatText.header)
                if (state.chatTitle.isNotEmpty()) Text(
                    state.chatTitle,
                    style = ChatText.small,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 20.dp, end = 20.dp, top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SearchField(state.query) { onIntent(AddMembersIntent.QueryChanged(it)) }
            if (state.selected.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.selected.forEach { candidate ->
                        SelectedChip(candidate) {
                            onIntent(
                                AddMembersIntent.Toggled(candidate)
                            )
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(if (state.isSearchMode) R.string.chat_add_results else R.string.chat_add_from_rides),
                    style = ChatText.label,
                )
                if (state.isSearching) CircularProgressIndicator(
                    color = CyberCyan,
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.5.dp
                )
            }
            val visible = state.visible
            when {
                visible.isEmpty() && state.isSearchMode && state.results != null ->
                    Text(
                        stringResource(R.string.chat_add_no_results),
                        style = ChatText.body.copy(color = SteelGray)
                    )

                visible.isEmpty() && !state.isSearchMode && state.suggestionsLoaded ->
                    Text(stringResource(R.string.chat_add_no_suggestions), style = ChatText.small)

                else -> LazyColumn(Modifier.weight(1f)) {
                    items(visible, key = { it.userId }) { candidate ->
                        CandidateRow(
                            candidate,
                            checked = state.isSelected(candidate.userId)
                        ) { onIntent(AddMembersIntent.Toggled(candidate)) }
                    }
                }
            }
        }
        val count = state.selected.size
        Button(
            onClick = { onIntent(AddMembersIntent.AddClicked) },
            enabled = count > 0 && !state.isAdding,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan, contentColor = ObsidianBlack,
                disabledContainerColor = GraphiteSlate, disabledContentColor = SteelGray,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp)
                .height(56.dp),
        ) {
            Text(
                if (count == 0) stringResource(R.string.chat_add_pick) else pluralStringResource(
                    R.plurals.chat_add_cta,
                    count,
                    count
                ),
                style = ChatText.button,
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val hint = stringResource(R.string.chat_add_search_hint)
    Row(
        Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(KuroiBlack)
            .border(
                1.5.dp,
                if (query.isNotEmpty()) CyberCyan else GraphiteSlate,
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_search),
            null,
            tint = SteelGray,
            modifier = Modifier.size(18.dp)
        )
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text(hint, style = ChatText.body.copy(color = SteelGray))
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = ChatText.body,
                cursorBrush = SolidColor(CyberCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = hint },
            )
        }
    }
}

@Composable
private fun SelectedChip(candidate: ChatCandidate, onRemove: () -> Unit) {
    val label = stringResource(R.string.chat_add_remove_chip, candidate.displayName)
    Row(
        Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .background(Teal)
            .toggleable(value = true, role = Role.Button, onValueChange = { onRemove() })
            .semantics { contentDescription = label }
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            candidate.displayName.substringBefore(' '),
            style = ChatText.rowTitle.copy(color = CyberCyan, fontSize = 14.sp)
        )
        Icon(
            painterResource(R.drawable.ic_close),
            null,
            tint = CyberCyan,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
fun CandidateRow(candidate: ChatCandidate, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ChatAvatar(candidate.displayName, candidate.userId, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(
                candidate.displayName,
                style = ChatText.body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            candidate.sharedRide?.let { ride ->
                Text(
                    stringResource(
                        if (ride.isCompleted) R.string.chat_add_rode_with else R.string.chat_add_going_on,
                        ride.title
                    ),
                    style = ChatText.small,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .then(
                    if (checked) Modifier.background(CyberCyan) else Modifier.border(
                        2.dp,
                        Color(0xFF4A5361),
                        RoundedCornerShape(8.dp)
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(
                painterResource(R.drawable.ic_check),
                null,
                tint = ObsidianBlack,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun AddMembersPreview() {
    TheRidersTheme {
        AddMembersScreen(
            AddMembersState(
                chatTitle = "Sunday Nandi Hills run",
                suggestions = ChatPreviewSamples.candidates,
                suggestionsLoaded = true,
                selected = ChatPreviewSamples.candidates.take(2),
            ),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 400)
@Composable
private fun AddMembersEmptyPreview() {
    TheRidersTheme { AddMembersScreen(AddMembersState(suggestionsLoaded = true), onIntent = {}) }
}
