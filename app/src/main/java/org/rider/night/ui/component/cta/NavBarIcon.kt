package org.rider.night.ui.component.cta

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.rider.night.R
import org.rider.night.ui.pages.bottomNavPage.TabType
import org.rider.night.ui.theme.NightRiderTheme

@Composable
fun NavBarIcon(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    contentPadding: Dp = 8.dp,
    @DrawableRes iconResId: Int,
    @StringRes labelResId: Int,
    isSelected: () -> Boolean,
    isBadgeShown: Boolean = false,
    onClick: (TabType) -> Unit,
    iconSize: Dp = 36.dp,
    tabType: TabType
) {
    val badgeColor = MaterialTheme.colorScheme.primary
    val isSelected = isSelected()
    val tint = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.tertiary
    }
    val background = if (isSelected) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        Color.Transparent
    }
    val textColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.tertiary
    }

    Column(
        modifier = modifier.clickable {
            onClick(tabType)
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(iconResId),
            contentDescription = null,
            modifier = modifier
                .size(iconSize)
                .clip(shape)
                .background(background)
                .padding(contentPadding)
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
                    }),
            alignment = Alignment.Center,
            contentScale = ContentScale.FillBounds,
            colorFilter = tint?.let { ColorFilter.tint(tint) })

        Text(
            text = stringResource(labelResId),
            color = textColor,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFF)
@Composable
private fun NavBarIconPreview() {
    NightRiderTheme() {
        NavBarIcon(
            iconResId = R.drawable.ic_home,
            labelResId = R.string.home,
            onClick = {},
            isSelected = { false },
            tabType = TabType.HOME
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFF)
@Composable
private fun NavBarIconPreview2() {
    NightRiderTheme() {
        NavBarIcon(
            iconResId = R.drawable.ic_home,
            labelResId = R.string.home,
            isSelected = { true },
            onClick = {},
            tabType = TabType.HOME
        )
    }
}