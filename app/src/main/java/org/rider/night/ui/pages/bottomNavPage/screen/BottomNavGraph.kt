package org.rider.night.ui.pages.bottomNavPage.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.rider.night.R
import org.rider.night.ui.pages.bottomNavPage.BottomNavUiState
import org.rider.night.ui.pages.bottomNavPage.TabType
import org.rider.night.ui.pages.bottomNavPage.component.HomeTabComponent
import org.rider.night.ui.theme.NightRiderTheme

@Composable
fun BottomNavGraph(modifier: Modifier = Modifier, bottomNavUiState: BottomNavUiState) {
    val isBottomNavGraphResolving = (bottomNavUiState is BottomNavUiState.Loading)
    if (isBottomNavGraphResolving) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                modifier = modifier.size(32.dp),
                color = MaterialTheme.colorScheme.secondary
            )
        }
        return
    }
    val activeTab = (bottomNavUiState as? BottomNavUiState.Success)?.activeTabType
    when (activeTab) {
        TabType.HOME -> {
            HomeTabComponent(modifier = modifier)
        }

        else -> {}
    }
}


@Preview
@Composable
fun BottomNavGraphPreview() {
    NightRiderTheme() {
        BottomNavGraph(
            bottomNavUiState = BottomNavUiState.Success(
                TabType.HOME,
                BottomNavUiState.Success.ActionBarUiState(fallbackDescriptionResId = R.string.community)
            )
        )
    }
}