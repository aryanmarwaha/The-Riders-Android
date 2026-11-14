package com.theriders.ui.pages.createRide.component

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.model.createride.RideDraftSummary
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples

/** Shown when opening Create a ride while saved drafts exist. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraftPickerSheet(
    drafts: List<RideDraftSummary>,
    onResume: (String) -> Unit,
    onDelete: (String) -> Unit,
    onStartNew: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onStartNew,
        sheetState = sheetState,
        containerColor = ObsidianBlack
    ) {
        DraftPickerContent(
            drafts = drafts,
            onResume = onResume,
            onDelete = onDelete,
            onStartNew = onStartNew
        )
    }
}

/** The sheet's body: saved drafts (newest first) and "Start a new ride". */
@Composable
fun DraftPickerContent(
    drafts: List<RideDraftSummary>,
    onResume: (String) -> Unit,
    onDelete: (String) -> Unit,
    onStartNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val untitled = stringResource(R.string.create_ride_untitled)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StepIntro(
            stringResource(R.string.create_ride_drafts_title),
            stringResource(R.string.create_ride_drafts_sub)
        )
        CardSurface {
            drafts.forEachIndexed { index, draft ->
                if (index > 0) HorizontalDivider(color = GraphiteSlate)
                val title = draft.title.ifBlank { untitled }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clickable(role = Role.Button) { onResume(draft.id) }
                        .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            title,
                            style = CreateRideText.bodyStrong,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val route =
                            listOfNotNull(draft.startName, draft.endName).joinToString(" → ")
                        val edited = stringResource(
                            R.string.create_ride_draft_edited,
                            DateUtils.getRelativeTimeSpanString(draft.updatedAt.toEpochMilli())
                                .toString(),
                        )
                        Text(
                            listOf(route, edited).filter { it.isNotBlank() }.joinToString(" · "),
                            style = CreateRideText.small,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onDelete(draft.id) }) {
                        Icon(
                            painterResource(R.drawable.ic_trash),
                            contentDescription = stringResource(
                                R.string.create_ride_draft_delete,
                                title
                            ),
                            tint = SteelGray,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        PrimaryButton(
            text = stringResource(R.string.create_ride_start_new),
            onClick = onStartNew,
            modifier = Modifier.fillMaxWidth(),
            icon = R.drawable.ic_plus,
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun DraftPickerContentPreview() {
    TheRidersTheme {
        DraftPickerContent(
            drafts = PreviewSamples.savedDrafts,
            onResume = {},
            onDelete = {},
            onStartNew = {})
    }
}
