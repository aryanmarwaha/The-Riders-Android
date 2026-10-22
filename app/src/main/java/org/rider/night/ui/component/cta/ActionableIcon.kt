package org.rider.night.ui.component.cta


import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.rider.night.R
import org.rider.night.ui.theme.NightRiderTheme

@Composable
fun ActionableIcon(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(4.dp),
    contentPadding: Dp = 4.dp,
    tint: Color? = null,
    @DrawableRes icon: Int,
    backgroundColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
    isBadgeShown: Boolean = false,
    borderStrokeWidth: Dp = 1.dp,
    isHighLightBorderShown: Boolean = false,
    onClick: () -> Unit
) {
    val badgeColor = MaterialTheme.colorScheme.primary
    Image(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .then(
                if (borderStrokeWidth > 0.dp) {
                    Modifier.border(
                        width = 1.dp, color = if (isHighLightBorderShown) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        }, shape = shape
                    )
                } else Modifier
            )
            .padding(contentPadding)
            .clickable {
                onClick()
            }
            .then(
                if (isBadgeShown) {
                    Modifier.drawWithContent {
                        drawContent()
                        drawCircle(
                            color = badgeColor,
                            radius = 4.dp.toPx(),
                            center = Offset(x = size.width - 4.dp.toPx(), y = 4.dp.toPx()),
                        )
                    }
                } else {
                    Modifier
                }
            ),
        alignment = Alignment.Center,
        contentScale = ContentScale.FillBounds,
        colorFilter = tint?.let { ColorFilter.tint(tint) })
}

@Preview
@Composable
fun ActionableIconPreview() {
    NightRiderTheme() {
        ActionableIcon(
            tint = MaterialTheme.colorScheme.secondary,
            icon = R.drawable.ic_bell_filled
        ) {}
    }
}

@Preview
@Composable
fun ActionableIconPreview2() {
    NightRiderTheme() {
        ActionableIcon(
            tint = MaterialTheme.colorScheme.secondary,
            icon = R.drawable.ic_bell_filled,
            isBadgeShown = true
        ) {}
    }
}

@Preview
@Composable
fun ActionableIconPreview3() {
    NightRiderTheme() {
        ActionableIcon(
            tint = MaterialTheme.colorScheme.secondary,
            icon = R.drawable.ic_bell_filled,
            isHighLightBorderShown = true
        ) {}
    }
}