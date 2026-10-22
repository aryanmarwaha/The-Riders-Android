package org.rider.night.ui.pages.bottomNavPage

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import org.rider.night.R
import org.rider.night.ui.component.bars.BottomNavBar
import org.rider.night.ui.component.bars.LogoActionBar
import org.rider.night.ui.component.cta.ActionableIcon
import org.rider.night.ui.pages.bottomNavPage.screen.BottomNavGraph
import org.rider.night.ui.pages.bottomNavPage.viewModels.BottomNavViewModel
import org.rider.night.ui.theme.NightRiderTheme
import org.rider.night.ui.theme.SystemBarsTheme

sealed interface BottomNavUiState {
    data object Loading : BottomNavUiState
    data class Success(val activeTabType: TabType, val actionBarState: ActionBarUiState) :
        BottomNavUiState {
        data class ActionBarUiState(
            val descriptionText: String? = null,
            @param:StringRes val fallbackDescriptionResId: Int? = null,
            @param:StringRes val titleResId: Int? = R.string.night_rider,
            val isNotificationBadgeShown: Boolean = false
        )
    }
}

enum class TabType { HOME, EXPLORE, RIDES, COMMUNITY, MY_PROFILE }

@Composable
fun BottomNavPage(onCommand: () -> Unit, navController: NavController) {
    val viewModel: BottomNavViewModel = hiltViewModel<BottomNavViewModel.Impl>()
    val bottomNavUiState by viewModel.bottomNavUiState.collectAsStateWithLifecycle()
    SystemBarsTheme()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .statusBarsPadding()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        LogoActionBar(
            modifier = Modifier.padding(horizontal = 24.dp),
            bottomNavUiState = bottomNavUiState,
            endActionableIcon = { innerModifier ->
                val successState = (bottomNavUiState as? BottomNavUiState.Success)?.actionBarState
                    ?: return@LogoActionBar
                val isNotificationBadgeShown = successState.isNotificationBadgeShown
                ActionableIcon(
                    modifier = innerModifier.size(44.dp),
                    shape = RoundedCornerShape(50),
                    contentPadding = 10.dp,
                    tint = MaterialTheme.colorScheme.secondary,
                    icon = R.drawable.ic_bell_filled,
                    isBadgeShown = isNotificationBadgeShown
                ) { }
            })

        BottomNavGraph(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f), bottomNavUiState = bottomNavUiState,
            handleOpenTab = { tabType ->
                viewModel.handleAction(BottomNavViewModel.UiAction.OpenTab(tabType))
            })

        BottomNavBar(
            bottomNavUiState = bottomNavUiState,
            modifier = Modifier
                .fillMaxWidth(),
            onAction = { tabType ->
                viewModel.handleAction(BottomNavViewModel.UiAction.OpenTab(tabType))
            },
        )
    }
}

@Preview
@Composable
private fun BottomNavPagePreview() {
    val navController = rememberNavController()
    NightRiderTheme {
        BottomNavPage({}, navController)
    }
}