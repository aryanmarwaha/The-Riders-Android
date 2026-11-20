package com.theriders.ui.pages.rides.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.theriders.ui.component.common.shimmers.Bone
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples

/** Skeleton of [RideFeedCard] while the first page loads. */
@Composable
fun RideCardShimmer(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.onTertiaryContainer, shape),
    ) {
        Bone(Modifier
            .fillMaxWidth()
            .height(200.dp), shape = RoundedCornerShape(0.dp))
        Column(Modifier.padding(22.dp)) {
            Bone(Modifier
                .width(110.dp)
                .height(12.dp))
            Spacer(Modifier.height(12.dp))
            Bone(Modifier
                .width(220.dp)
                .height(26.dp))
            Spacer(Modifier.height(12.dp))
            Bone(Modifier
                .width(160.dp)
                .height(14.dp))
            Spacer(Modifier.height(20.dp))
            Bone(Modifier
                .fillMaxWidth()
                .height(40.dp))
            Spacer(Modifier.height(16.dp))
            Row {
                repeat(3) {
                    Bone(Modifier.size(28.dp), shape = CircleShape)
                    Spacer(Modifier.width(4.dp))
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RideCardShimmerPreview() {
    TheRidersTheme { RideCardShimmer(Modifier
        .padding(24.dp)
        .fillMaxWidth()) }
}
