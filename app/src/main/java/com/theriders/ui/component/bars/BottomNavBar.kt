package com.theriders.ui.component.bars

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.ui.component.cta.NavBarIcon
import com.theriders.ui.pages.bottomNavPage.BottomNavUiState
import com.theriders.ui.pages.bottomNavPage.TabType
import com.theriders.ui.theme.TheRidersTheme

@Composable
fun BottomNavBar(
    modifier: Modifier = Modifier,
    verticalPadding: Dp = 24.dp,
    bottomNavUiState: BottomNavUiState,
    /** Tabs that show a notification dot. */
    dots: Set<TabType> = emptySet(),
    onAction: (TabType) -> Unit
) {
    val iconSize = 48.dp
    val topBorderColor = MaterialTheme.colorScheme.tertiaryContainer

    if (bottomNavUiState is BottomNavUiState.Loading) {
        return
    }

    val activeTab = (bottomNavUiState as? BottomNavUiState.Success)?.activeTabType
    Row(
        modifier = modifier
            .drawWithContent {
                drawContent()
                drawLine(
                    color = topBorderColor,
                    strokeWidth = 1.dp.toPx(),
                    start = Offset(x = 0f, y = 0f),
                    end = Offset(x = size.width, y = 0f)
                )
            }
            .padding(start = verticalPadding, end = verticalPadding, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        NavBarIcon(
            tabType = TabType.HOME,
            iconResId = R.drawable.ic_home,
            labelResId = R.string.home,
            isBadgeShown = TabType.HOME in dots,
            isSelected = {
                activeTab == TabType.HOME
            },
            onClick = {
                onAction(it)
            },
            iconSize = iconSize
        )
        NavBarIcon(
            tabType = TabType.EXPLORE,
            iconResId = R.drawable.ic_explore,
            labelResId = R.string.explore,
            isBadgeShown = TabType.EXPLORE in dots,
            isSelected = {
                activeTab == TabType.EXPLORE
            },
            onClick = {
                onAction(it)
            },
            iconSize = iconSize
        )
        NavBarIcon(
            tabType = TabType.RIDES,
            iconResId = R.drawable.ic_bike,
            labelResId = R.string.rides,
            isBadgeShown = TabType.RIDES in dots,
            isSelected = {
                activeTab == TabType.RIDES
            },
            onClick = {
                onAction(it)
            },
            iconSize = iconSize
        )
        NavBarIcon(
            tabType = TabType.COMMUNITY,
            iconResId = R.drawable.ic_group,
            labelResId = R.string.community,
            isBadgeShown = TabType.COMMUNITY in dots,
            isSelected = {
                activeTab == TabType.COMMUNITY
            },
            onClick = {
                onAction(it)
            },
            iconSize = iconSize
        )
        NavBarIcon(
            tabType = TabType.MY_PROFILE,
            iconResId = R.drawable.ic_user,
            labelResId = R.string.profile,
            isBadgeShown = TabType.MY_PROFILE in dots,
            isSelected = {
                activeTab == TabType.MY_PROFILE
            },
            onClick = {
                onAction(it)
            },
            iconSize = iconSize
        )
    }
}

@Preview
@Composable
private fun BottomNavBarPreview() {
    TheRidersTheme() {
        BottomNavBar(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            bottomNavUiState = BottomNavUiState.Success(
                TabType.HOME,
                BottomNavUiState.Success.ActionBarUiState(fallbackDescriptionResId = R.string.community)
            ),
            onAction = {},
        )
    }
}