package org.rider.night.ui.component.common.shimmers

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.rider.night.ui.theme.NightRiderTheme

@Composable
fun Bone(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(12.dp)) {
    val transition = rememberInfiniteTransition(label = "shimmer-bone")
    val translateX by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 5000,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmer-bone-translate",
    )
    val startColor = MaterialTheme.colorScheme.secondaryContainer
    val endColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val width = size.width
                val y = size.height / 2
                onDrawBehind {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                startColor, endColor
                            ),
                            start = Offset(
                                x = 0f,
                                y = y,
                            ),
                            end = Offset(
                                x = translateX * width,
                                y = y,
                            ),
                        ),
                    )
                }
            },
    )
}

@Preview
@Composable
fun BonePreview() {
    NightRiderTheme() {
        Bone(
            modifier = Modifier
                .size(300.dp)
                .background(MaterialTheme.colorScheme.secondary)
                .padding(horizontal = 10.dp, vertical = 20.dp)
                .fillMaxWidth()
        )
    }
}