package com.theriders.ui.pages.createRide.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.ui.pages.createRide.contract.PlaceSearchState
import com.theriders.ui.pages.createRide.contract.WaypointSlot
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.domain.model.createride.PlaceSuggestion
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import com.theriders.domain.model.createride.CreateRideError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceSearchSheet(
    search: PlaceSearchState,
    isLocating: Boolean,
    onQueryChange: (String) -> Unit,
    onPick: (PlaceSuggestion) -> Unit,
    onUseCurrentLocation: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBlack,
    ) {
        PlaceSearchContent(
            search = search,
            isLocating = isLocating,
            onQueryChange = onQueryChange,
            onPick = onPick,
            onUseCurrentLocation = onUseCurrentLocation,
            focusRequester = focus,
        )
    }
}

/** The sheet's body: query field, "Use my current location", status line and results. */
@Composable
fun PlaceSearchContent(
    search: PlaceSearchState,
    isLocating: Boolean,
    onQueryChange: (String) -> Unit,
    onPick: (PlaceSuggestion) -> Unit,
    onUseCurrentLocation: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .imePadding()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(
                when (search.slot) {
                    WaypointSlot.Start -> R.string.create_ride_search_title_start
                    WaypointSlot.End -> R.string.create_ride_search_title_finish
                    is WaypointSlot.Stop, WaypointSlot.NewStop -> R.string.create_ride_search_title_stop
                }
            ),
            style = CreateRideText.bodyStrong.copy(fontSize = 20.sp),
        )
        OutlinedTextField(
            value = search.query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            placeholder = {
                Text(
                    stringResource(R.string.create_ride_search_hint),
                    style = CreateRideText.body.copy(color = SteelGray)
                )
            },
            leadingIcon = {
                Icon(
                    painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = SteelGray,
                    modifier = Modifier.size(20.dp)
                )
            },
            singleLine = true,
            textStyle = CreateRideText.body,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = KuroiBlack,
                unfocusedContainerColor = KuroiBlack,
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = GraphiteSlate,
                cursorColor = CyberCyan,
            ),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(
                    role = Role.Button,
                    enabled = !isLocating,
                    onClick = onUseCurrentLocation
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (isLocating) CircularProgressIndicator(
                color = CyberCyan,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp)
            )
            else Icon(
                painterResource(R.drawable.ic_locate),
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(20.dp)
            )
            Text(
                stringResource(if (isLocating) R.string.create_ride_locating else R.string.create_ride_use_current_location),
                style = CreateRideText.link.copy(fontSize = 16.sp),
            )
        }
        HorizontalDivider(color = GraphiteSlate)

        val status: String? = when {
            search.error != null -> stringResource(CreateRideUiMapper.errorText(search.error))
            search.isSearching && search.suggestions.isEmpty() -> null
            search.query.isNotBlank() && search.query.trim().length < 2 -> stringResource(R.string.create_ride_search_type_more)
            search.query.trim().length >= 2 && search.suggestions.isEmpty() -> stringResource(R.string.create_ride_search_empty)
            else -> null
        }
        if (search.isSearching || search.isResolving) {
            CircularProgressIndicator(
                color = CyberCyan,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .size(22.dp)
                    .align(Alignment.CenterHorizontally),
            )
        }
        if (status != null) {
            Text(
                status,
                style = CreateRideText.small.copy(color = IceWhite),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(search.suggestions, key = { it.placeId }) { suggestion ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clickable(role = Role.Button, enabled = !search.isResolving) {
                            onPick(
                                suggestion
                            )
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_map_pin),
                        contentDescription = null,
                        tint = SteelGray,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            suggestion.primaryText,
                            style = CreateRideText.body,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        suggestion.secondaryText?.let {
                            Text(
                                it,
                                style = CreateRideText.small,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                HorizontalDivider(color = GraphiteSlate)
            }
        }
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 640
)
@Composable
private fun PlaceSearchResultsPreview() {
    TheRidersTheme {
        PlaceSearchContent(
            search = PlaceSearchState(
                WaypointSlot.End,
                query = "Nandi",
                suggestions = PreviewSamples.suggestions
            ),
            isLocating = false,
            onQueryChange = {},
            onPick = {},
            onUseCurrentLocation = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 640
)
@Composable
private fun PlaceSearchEmptyPreview() {
    TheRidersTheme {
        PlaceSearchContent(
            search = PlaceSearchState(WaypointSlot.Start, query = "zzqx"),
            isLocating = true,
            onQueryChange = {},
            onPick = {},
            onUseCurrentLocation = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 640
)
@Composable
private fun PlaceSearchErrorPreview() {
    TheRidersTheme {
        PlaceSearchContent(
            search = PlaceSearchState(
                WaypointSlot.NewStop,
                query = "Cafe",
                error = CreateRideError.Network
            ),
            isLocating = false,
            onQueryChange = {},
            onPick = {},
            onUseCurrentLocation = {},
        )
    }
}
