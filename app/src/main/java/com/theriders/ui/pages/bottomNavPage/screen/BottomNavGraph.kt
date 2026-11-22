package com.theriders.ui.pages.bottomNavPage.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.ui.pages.bottomNavPage.BottomNavUiState
import com.theriders.ui.pages.bottomNavPage.TabType
import com.theriders.ui.pages.bottomNavPage.component.ComingSoonTab
import com.theriders.ui.pages.bottomNavPage.component.RidesTabComponent
import com.theriders.graph.Routes
import com.theriders.ui.pages.chat.inbox.ChatInboxHost
import com.theriders.ui.pages.profile.me.ProfileMeHost
import com.theriders.ui.theme.TheRidersTheme
import androidx.lifecycle.SavedStateHandle
import com.theriders.graph.Routes.*

@Composable
fun ColumnScope.BottomNavGraph(
    modifier: Modifier = Modifier,
    bottomNavUiState: BottomNavUiState,
    handleOpenTab: (TabType) -> Unit = {},
    onOpenLogin: () -> Unit = {},
    onOpenCreateRide: () -> Unit = {},
    onOpenRide: (rideId: String) -> Unit = {},
    onOpenChat: (conversationId: String) -> Unit = {},
    onNavigate: (Routes) -> Unit = {},
    ridesResults: SavedStateHandle? = null,
) {
    val isBottomNavGraphResolving = (bottomNavUiState is BottomNavUiState.Loading)
    if (isBottomNavGraphResolving) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = MaterialTheme.colorScheme.secondary
            )
        }
        return
    }
    val activeTab = (bottomNavUiState as? BottomNavUiState.Success)?.activeTabType

    /* Back handler for maintaining 2-size stack: [RIDES, <Any-Tab>] (Rides is where the app opens) */
    BackHandler(enabled = activeTab != TabType.RIDES) {
        handleOpenTab(TabType.RIDES)
    }

    when (activeTab) {
        // Greeting, Explore routes, the viewer's active and upcoming rides, and the Create ride button.
        TabType.RIDES -> {
            RidesTabComponent(
                modifier = modifier,
                onOpenLogin = onOpenLogin,
                onOpenCreateRide = onOpenCreateRide,
                onOpenRide = onOpenRide,
                onOpenExploreRoutes = { onNavigate(ExploreRides) },
                onOpenMyRides = { tab -> onNavigate(MyRides(tab)) },
                onOpenChat = onOpenChat,
                ridesResults = ridesResults,
            )
        }

        TabType.HOME -> ComingSoonTab(modifier)

        TabType.EXPLORE -> ComingSoonTab(modifier)

        // Community hosts the crew chats.
        TabType.COMMUNITY -> {
            ChatInboxHost(
                onOpenConversation = onOpenChat,
                onOpenLogin = onOpenLogin,
                modifier = modifier,
            )
        }

        TabType.MY_PROFILE -> {
            ProfileMeHost(
                onOpenLogin = onOpenLogin,
                onOpenEdit = { onNavigate(Routes.EditProfile) },
                onOpenSettings = { onNavigate(Routes.Settings) },
                onOpenFeedback = { onNavigate(Routes.Feedback) },
                onOpenGarage = { onNavigate(Routes.Garage) },
                onOpenMyRides = { tab -> onNavigate(MyRides(tab.name)) },
                onOpenRider = { userId -> onNavigate(RiderProfile(userId)) },
                modifier = modifier,
            )
        }

        else -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}


@Preview
@Composable
fun BottomNavGraphPreview() {
    TheRidersTheme() {
        Column {
            BottomNavGraph(
                bottomNavUiState = BottomNavUiState.Success(
                    TabType.RIDES,
                    BottomNavUiState.Success.ActionBarUiState(fallbackDescriptionResId = R.string.community)
                )
            )
        }
    }
}