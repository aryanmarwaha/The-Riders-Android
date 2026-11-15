package com.theriders.ui.pages.rideDetails.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.theriders.R
import com.theriders.domain.model.ride.RideImage
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.rideDetails.mapper.RideDetailsUiMapper.ChipTone
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.ChipScrim
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.SpotsGreen
import com.theriders.ui.theme.contants.SteelGray

/**
 * Swipeable ride photos with Back / Share / Save over them and a status chip. No photos → a dark gradient.
 * [showBookmark] is false for the organizer (saving your own ride makes little sense).
 */
@Composable
fun RideCover(
    images: List<RideImage>,
    chipText: String,
    chipTone: ChipTone,
    isBookmarked: Boolean,
    showBookmark: Boolean,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onBookmark: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 280.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF1F3B52),
                        Color(0xFF12202D),
                        Color(0xFF141920)
                    )
                )
            ),
    ) {
        if (images.isNotEmpty()) {
            val pager = rememberPagerState { images.size }
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                val image = images[page]
                val description = stringResource(R.string.ride_details_photo, page + 1, images.size)
                AsyncImage(
                    // Presigned URLs change every hour: cache by the stable media key.
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(image.url)
                        .memoryCacheKey(image.mediaKey)
                        .diskCacheKey(image.mediaKey)
                        .crossfade(true)
                        .build(),
                    contentDescription = description,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (images.size > 1) {
                Text(
                    stringResource(
                        R.string.ride_details_photo_count,
                        pager.currentPage + 1,
                        images.size
                    ),
                    style = CreateRideText.label.copy(
                        color = IceWhite,
                        fontSize = 12.sp,
                        letterSpacing = 0.sp
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(ChipScrim)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverButton(
                R.drawable.ic_chevron_left,
                stringResource(R.string.ride_details_back),
                onBack
            )
            Spacer(Modifier.weight(1f))
            CoverButton(R.drawable.ic_share, stringResource(R.string.ride_details_share), onShare)
            if (showBookmark) {
                CoverButton(
                    icon = if (isBookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark,
                    description = stringResource(if (isBookmarked) R.string.ride_details_unsave else R.string.ride_details_save),
                    onClick = onBookmark,
                    tint = if (isBookmarked) CyberCyan else IceWhite,
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(ChipScrim)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier
                .size(7.dp)
                .background(chipTone.color(), CircleShape))
            Text(
                chipText,
                style = CreateRideText.label.copy(color = IceWhite, letterSpacing = 0.8.sp)
            )
        }
    }
}

@Composable
private fun CoverButton(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    tint: Color = IceWhite
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ChipScrim),
    ) {
        Icon(
            painterResource(icon),
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

fun ChipTone.color(): Color = when (this) {
    ChipTone.OK -> SpotsGreen
    ChipTone.WARN -> Color(0xFFFFC857)
    ChipTone.ACTIVE -> CyberCyan
    ChipTone.MUTED -> SteelGray
    ChipTone.ALERT -> CoralRed
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RideCoverPreview() {
    TheRidersTheme {
        RideCover(
            images = emptyList(),
            chipText = "6 SPOTS LEFT",
            chipTone = ChipTone.OK,
            isBookmarked = true,
            showBookmark = true,
            onBack = {},
            onShare = {},
            onBookmark = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RideCoverOrganizerPreview() {
    TheRidersTheme {
        RideCover(
            images = emptyList(),
            chipText = "ON THE ROAD",
            chipTone = ChipTone.ACTIVE,
            isBookmarked = false,
            showBookmark = false,
            onBack = {},
            onShare = {},
            onBookmark = {},
            height = 200.dp,
        )
    }
}
