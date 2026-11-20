package com.theriders.ui.pages.rides.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.theriders.R
import com.theriders.ui.pages.rides.model.AvatarUiModel
import com.theriders.ui.theme.contants.AvatarPalette
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement

/** Overlapping initials bubbles ("JR MK AS +8"). */
@Composable
fun RiderAvatarStack(
    avatars: List<AvatarUiModel>,
    extraRiders: Int,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    overlap: Dp = 8.dp,
) {
    val ringColor = MaterialTheme.colorScheme.surfaceContainer
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        avatars.forEachIndexed { index, avatar ->
            Bubble(
                text = avatar.initials,
                background = AvatarPalette[avatar.colorIndex % AvatarPalette.size],
                ringColor = ringColor,
                size = size,
                modifier = Modifier
                    .offset(x = -overlap * index)
                    .zIndex((avatars.size - index).toFloat()),
            )
        }
        if (extraRiders > 0) {
            Bubble(
                text = stringResource(R.string.ride_more_riders, extraRiders),
                background = MaterialTheme.colorScheme.secondaryContainer,
                ringColor = ringColor,
                size = size,
                modifier = Modifier.offset(x = -overlap * avatars.size),
            )
        }
    }
}

@Composable
private fun Bubble(
    text: String,
    background: Color,
    ringColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(2.dp, ringColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND)
@Composable
private fun RiderAvatarStackPreview() {
    TheRidersTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RiderAvatarStack(avatars = PreviewSamples.rideCard.avatars, extraRiders = 8)
            RiderAvatarStack(
                avatars = PreviewSamples.rideCard.avatars.take(1),
                extraRiders = 0,
                size = 36.dp
            )
        }
    }
}
