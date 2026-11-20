package com.theriders.ui.pages.rides.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.ui.pages.rides.model.RideCardUiModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import androidx.compose.foundation.layout.padding

/** How close to the end (in items) the carousel asks for the next page. */
private const val LOAD_MORE_THRESHOLD = 2

/** Footer shown after the last card. */
enum class CarouselFooter { NONE, LOADING, ERROR }

/**
 * Horizontally swipeable, snapping row of ride cards. Asks for the next page when the user gets within
 * [LOAD_MORE_THRESHOLD] cards of the end; the reducer ignores repeated requests, so this can fire freely.
 */
@Composable
fun RideCarousel(
    rides: List<RideCardUiModel>,
    footer: CarouselFooter,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onRideClick: (String) -> Unit,
    onBookmarkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState) {
        snapshotFlow {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            // Pair with the item count so a new page that still ends near the edge triggers again.
            (lastVisible >= layout.totalItemsCount - 1 - LOAD_MORE_THRESHOLD) to layout.totalItemsCount
        }
            .distinctUntilChanged()
            .filter { (nearEnd, total) -> nearEnd && total > 0 }
            .collect { currentOnLoadMore() }
    }

    LazyRow(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberSnapFlingBehavior(
            lazyListState = listState,
            snapPosition = SnapPosition.Start
        ),
    ) {
        items(items = rides, key = { it.id }) { ride ->
            RideFeedCard(
                ride = ride,
                onClick = { onRideClick(ride.id) },
                onBookmarkClick = { onBookmarkClick(ride.id) },
                // One card fills the width; with more, the next one peeks in to show it can be swiped.
                modifier = Modifier.fillParentMaxWidth(if (rides.size == 1) 1f else 0.9f),
            )
        }
        when (footer) {
            CarouselFooter.NONE -> Unit
            CarouselFooter.LOADING -> item(key = "loading") {
                Box(Modifier
                    .width(96.dp)
                    .height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            CarouselFooter.ERROR -> item(key = "error") {
                Column(
                    modifier = Modifier
                        .width(160.dp)
                        .height(200.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.rides_load_more_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.rides_retry)) }
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RideCarouselPreview() {
    TheRidersTheme {
        RideCarousel(
            rides = PreviewSamples.rideCards,
            footer = CarouselFooter.LOADING,
            onLoadMore = {},
            onRetry = {},
            onRideClick = {},
            onBookmarkClick = {},
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RideCarouselSingleWithErrorPreview() {
    TheRidersTheme {
        RideCarousel(
            rides = PreviewSamples.rideCards.take(1),
            footer = CarouselFooter.ERROR,
            onLoadMore = {},
            onRetry = {},
            onRideClick = {},
            onBookmarkClick = {},
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}
