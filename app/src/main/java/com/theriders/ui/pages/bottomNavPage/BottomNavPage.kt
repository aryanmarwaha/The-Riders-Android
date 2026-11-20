package com.theriders.ui.pages.bottomNavPage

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.theriders.domain.notifications.model.BadgeTarget
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.theriders.R
import com.theriders.graph.Routes
import com.theriders.ui.component.bars.BottomNavBar
import com.theriders.ui.component.bars.LogoActionBar
import com.theriders.ui.component.cta.ActionableIcon
import com.theriders.ui.pages.bottomNavPage.screen.BottomNavGraph
import com.theriders.ui.pages.bottomNavPage.viewModels.BottomNavViewModel
import com.theriders.ui.theme.SystemBarsTheme
import com.theriders.ui.theme.TheRidersTheme

sealed interface BottomNavUiState {
    data object Loading : BottomNavUiState
    data class Success(val activeTabType: TabType, val actionBarState: ActionBarUiState) :
        BottomNavUiState {
        data class ActionBarUiState(
            val descriptionText: String? = null,
            @param:StringRes val fallbackDescriptionResId: Int? = null,
            @param:StringRes val titleResId: Int? = R.string.the_riders,
            val isNotificationBadgeShown: Boolean = false
        )
    }
}

enum class TabType { HOME, EXPLORE, RIDES, COMMUNITY, MY_PROFILE }

@Composable
fun BottomNavPage(
    onCommand: () -> Unit,
    navController: NavController,
    /** This destination's SavedStateHandle: screens opened from here post results into it (e.g. ride created). */
    ridesResults: SavedStateHandle? = null,
) {
    val viewModel: BottomNavViewModel = hiltViewModel<BottomNavViewModel.Impl>()
    val bottomNavUiState by viewModel.bottomNavUiState.collectAsStateWithLifecycle()
    val notifications by viewModel.notificationSummary.collectAsStateWithLifecycle()
    val bellDescription = stringResource(
        if (notifications.hasDot(BadgeTarget.BELL)) R.string.notifications_bell_new else R.string.notifications_bell
    )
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
                val isNotificationBadgeShown =
                    successState.isNotificationBadgeShown || notifications.hasDot(BadgeTarget.BELL)
                ActionableIcon(
                    modifier = innerModifier
                        .size(44.dp)
                        .semantics { contentDescription = bellDescription },
                    shape = RoundedCornerShape(50),
                    contentPadding = 10.dp,
                    tint = MaterialTheme.colorScheme.secondary,
                    icon = R.drawable.ic_bell_filled,
                    isBadgeShown = isNotificationBadgeShown
                ) { navController.navigate(Routes.Notifications) { launchSingleTop = true } }
            })

        BottomNavGraph(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            bottomNavUiState = bottomNavUiState,
            handleOpenTab = { tabType ->
                viewModel.handleAction(BottomNavViewModel.UiAction.OpenTab(tabType))
            },
            onOpenLogin = { navController.navigate(Routes.Login) { launchSingleTop = true } },
            onOpenCreateRide = {
                navController.navigate(Routes.CreateRide()) {
                    launchSingleTop = true
                }
            },
            onOpenRide = { rideId ->
                navController.navigate(Routes.RideDetails(rideId)) { launchSingleTop = true }
            },
            onOpenChat = { conversationId ->
                navController.navigate(Routes.ChatThread(conversationId)) { launchSingleTop = true }
            },
            onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
            ridesResults = ridesResults,
        )

        BottomNavBar(
            bottomNavUiState = bottomNavUiState,
            dots = TabType.entries.filterTo(mutableSetOf()) { tab ->
                notifications.hasDot(
                    when (tab) {
                        TabType.HOME -> BadgeTarget.HOME
                        TabType.EXPLORE -> BadgeTarget.EXPLORE
                        TabType.RIDES -> BadgeTarget.RIDES
                        TabType.COMMUNITY -> BadgeTarget.CHAT
                        TabType.MY_PROFILE -> BadgeTarget.PROFILE
                    }
                )
            },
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
    TheRidersTheme {
        BottomNavPage({}, navController)
    }
}