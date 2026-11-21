package com.theriders.ui.pages.exploreRides.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.explore.model.RideModeFilter
import com.theriders.domain.explore.model.RideSearchFilters
import com.theriders.domain.explore.model.WhenFilter
import com.theriders.domain.model.common.RemoteError
import com.theriders.ui.pages.exploreRides.component.ExploreChip
import com.theriders.ui.pages.exploreRides.component.FiltersSheet
import com.theriders.ui.pages.exploreRides.component.RideResultCard
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesIntent
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesState
import com.theriders.ui.pages.exploreRides.contract.SearchStatus
import com.theriders.ui.pages.exploreRides.mapper.ExploreRidesUiMapper
import com.theriders.ui.pages.rides.component.FeedMessageCard
import com.theriders.ui.pages.rides.mapper.RidesUiMapper
import com.theriders.ui.pages.rides.screen.errorMessageRes
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import java.text.DecimalFormat

/** Stateless Explore routes screen. [autoFocus] puts the cursor in the search field on open. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreRidesScreen(
    state: ExploreRidesState,
    onIntent: (ExploreRidesIntent) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = true,
) {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    val focusManager = LocalFocusManager.current
    val chips = remember(state.filters, locale) {
        ExploreRidesUiMapper.chips(
            state.filters,
            resources,
            locale
        )
    }
    val cards = remember(state.results, state.pendingBookmarks, locale) {
        state.results.map { ride ->
            val card =
                RidesUiMapper.rideCard(ride, ride.id in state.pendingBookmarks, resources, locale)
            val tags = listOfNotNull(
                ExploreRidesUiMapper.vehicleLabel(ride.vehicleType)
                    ?.let { resources.getString(it) },
                card.distanceText,
                card.durationText,
                card.paceText,
                card.spotsText,
                ride.distanceKm?.let {
                    resources.getString(
                        R.string.explore_away_km,
                        DecimalFormat("#,##0.#").format(it)
                    )
                },
            )
            card to tags
        }
    }
    val listState = rememberLazyListState()
    // Paging: ask for more when the last 5 items come into view.
    LaunchedEffect(listState, cards.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last ->
                if (cards.isNotEmpty() && last >= listState.layoutInfo.totalItemsCount - 5) onIntent(
                    ExploreRidesIntent.LoadMore
                )
            }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Header(state, onIntent, autoFocus, onSearch = { focusManager.clearFocus() })
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(RideModeFilter.entries, key = { it.name }) { mode ->
                ExploreChip(
                    label = stringResource(ExploreRidesUiMapper.modeLabel(mode)),
                    selected = state.filters.mode == mode,
                    onClick = { onIntent(ExploreRidesIntent.ModeSelected(mode)) },
                    role = Role.RadioButton,
                )
            }
            item(key = "divider") {
                Box(
                    Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(GraphiteSlate)
                )
            }
            items(chips, key = { it.section.name }) { chip ->
                ExploreChip(
                    label = chip.label,
                    selected = chip.active,
                    onClick = { onIntent(ExploreRidesIntent.FiltersOpened(chip.section)) },
                    role = Role.Button,
                    dropdown = true,
                )
            }
        }
        PullToRefreshBox(
            isRefreshing = false,
            onRefresh = { onIntent(ExploreRidesIntent.Refresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    // Old results stay visible (dimmed) while a new search runs.
                    .alpha(if (state.status == SearchStatus.Refreshing) 0.5f else 1f),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 6.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.query.isBlank() && state.recentSearches.isNotEmpty()) {
                    item(key = "recent") { RecentSearches(state.recentSearches, onIntent) }
                }
                val status = state.status
                if (cards.isNotEmpty()) {
                    item(key = "summary") {
                        Text(
                            if (state.endReached) pluralStringResource(
                                R.plurals.explore_results_count,
                                cards.size,
                                cards.size
                            )
                            else stringResource(R.string.explore_results_soonest),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                    if (status is SearchStatus.Error && status.isFirstPage) {
                        item(key = "refresh-error") {
                            InlineError(stringResource(R.string.explore_refresh_failed)) {
                                onIntent(
                                    ExploreRidesIntent.Retry
                                )
                            }
                        }
                    }
                    items(cards, key = { it.first.id }) { (card, tags) ->
                        RideResultCard(
                            ride = card,
                            tags = tags,
                            onClick = { onIntent(ExploreRidesIntent.RideClicked(card.id)) },
                            onBookmarkClick = { onIntent(ExploreRidesIntent.BookmarkClicked(card.id)) },
                        )
                    }
                    when {
                        status == SearchStatus.LoadingMore -> item(key = "more") {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = ElectricCyan,
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }

                        status is SearchStatus.Error && !status.isFirstPage -> item(key = "more-error") {
                            InlineError(stringResource(R.string.rides_load_more_failed)) {
                                onIntent(
                                    ExploreRidesIntent.Retry
                                )
                            }
                        }
                    }
                } else when {
                    status is SearchStatus.Error -> item(key = "error") {
                        FeedMessageCard(
                            title = stringResource(R.string.explore_error_title),
                            body = stringResource(errorMessageRes(status.error)),
                            actionLabel = stringResource(R.string.rides_retry),
                            onAction = { onIntent(ExploreRidesIntent.Retry) },
                        )
                    }

                    state.isEmpty -> item(key = "empty") {
                        FeedMessageCard(
                            title = stringResource(R.string.explore_empty_title),
                            body = stringResource(R.string.explore_empty_body),
                            actionLabel = if (state.query.isNotBlank() || state.filters != RideSearchFilters()) {
                                stringResource(R.string.explore_clear_all)
                            } else null,
                            onAction = { onIntent(ExploreRidesIntent.ClearAllClicked) },
                        )
                    }

                    else -> items(3, key = { "shimmer-$it" }) { ResultShimmer() }
                }
            }
        }
    }
    state.sheet?.let { FiltersSheet(it, onIntent) }
}

@Composable
private fun Header(
    state: ExploreRidesState,
    onIntent: (ExploreRidesIntent) -> Unit,
    autoFocus: Boolean,
    onSearch: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(autoFocus) { if (autoFocus) focus.requestFocus() }
    Column(
        Modifier.padding(start = 12.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onIntent(ExploreRidesIntent.BackClicked) }) {
                Icon(
                    painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.explore_back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                stringResource(R.string.explore_routes),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
        }
        val hint = stringResource(R.string.explore_search_cd)
        Row(
            Modifier
                .padding(start = 8.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(KuroiBlack)
                .border(1.dp, GraphiteSlate, RoundedCornerShape(16.dp))
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(18.dp),
            )
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (state.query.isEmpty()) {
                    Text(
                        stringResource(R.string.explore_search_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                BasicTextField(
                    value = state.query,
                    onValueChange = { onIntent(ExploreRidesIntent.QueryChanged(it.take(MAX_QUERY))) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                    cursorBrush = SolidColor(ElectricCyan),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        onIntent(ExploreRidesIntent.SearchSubmitted)
                        onSearch()
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus)
                        .semantics { contentDescription = hint },
                )
            }
            if (state.query.isNotEmpty()) {
                IconButton(
                    onClick = { onIntent(ExploreRidesIntent.QueryChanged("")) },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.explore_clear_search),
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            FiltersButton(state.filters.activeCount) {
                onIntent(
                    ExploreRidesIntent.FiltersOpened(
                        null
                    )
                )
            }
        }
    }
}

@Composable
private fun FiltersButton(activeCount: Int, onClick: () -> Unit) {
    val description = if (activeCount > 0) {
        pluralStringResource(R.plurals.explore_filters_on_cd, activeCount, activeCount)
    } else stringResource(R.string.explore_filters)
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Box {
            Icon(
                painterResource(R.drawable.ic_tune),
                contentDescription = description,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(20.dp),
            )
            if (activeCount > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 7.dp, y = (-5).dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        activeCount.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianBlack
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentSearches(texts: List<String>, onIntent: (ExploreRidesIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.explore_recent),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            TextButton(onClick = { onIntent(ExploreRidesIntent.ClearRecentSearchesClicked) }) {
                Text(stringResource(R.string.explore_recent_clear))
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            texts.forEach { text ->
                ExploreChip(
                    label = text,
                    selected = false,
                    onClick = { onIntent(ExploreRidesIntent.RecentSearchClicked(text)) },
                    role = Role.Button,
                )
            }
        }
    }
}

@Composable
private fun InlineError(message: String, onRetry: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KuroiBlack)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry) { Text(stringResource(R.string.rides_retry)) }
    }
}

@Composable
private fun ResultShimmer() {
    Row(
        Modifier
            .fillMaxWidth()
            .height(116.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(KuroiBlack)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .width(76.dp)
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(GraphiteSlate)
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.4f, 0.8f, 0.6f).forEach { fraction ->
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(GraphiteSlate)
                )
            }
        }
    }
}

private const val MAX_QUERY = 100

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ExploreRidesScreenPreview() {
    TheRidersTheme {
        ExploreRidesScreen(
            state = ExploreRidesState(
                query = "nandi",
                filters = RideSearchFilters(
                    mode = RideModeFilter.MOTORCYCLE,
                    whenFilter = WhenFilter.ThisWeekend
                ),
                filtersReady = true,
                results = PreviewSamples.rideSummaries,
                endReached = true,
                status = SearchStatus.Idle,
                isGuest = false,
            ),
            onIntent = {},
            autoFocus = false,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun ExploreRidesEmptyPreview() {
    TheRidersTheme {
        ExploreRidesScreen(
            state = ExploreRidesState(
                filtersReady = true,
                endReached = true,
                status = SearchStatus.Idle,
                recentSearches = listOf("Nandi Hills", "Coorg", "Sunrise"),
                filters = RideSearchFilters(mode = RideModeFilter.BICYCLE),
            ),
            onIntent = {},
            autoFocus = false,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun ExploreRidesErrorPreview() {
    TheRidersTheme {
        ExploreRidesScreen(
            state = ExploreRidesState(
                filtersReady = true,
                status = SearchStatus.Error(RemoteError.Network, true)
            ),
            onIntent = {},
            autoFocus = false,
        )
    }
}
