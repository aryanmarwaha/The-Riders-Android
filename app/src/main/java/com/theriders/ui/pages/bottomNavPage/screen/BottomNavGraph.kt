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
import com.theriders.ui.pages.bottomNavPage.component.HomeTabComponent
import com.theriders.ui.pages.chat.inbox.ChatInboxHost
import com.theriders.ui.theme.TheRidersTheme
import androidx.lifecycle.SavedStateHandle

@Composable
fun ColumnScope.BottomNavGraph(
    modifier: Modifier = Modifier,
    bottomNavUiState: BottomNavUiState,
    handleOpenTab: (TabType) -> Unit = {},
    onOpenLogin: () -> Unit = {},
    onOpenCreateRide: () -> Unit = {},
    onOpenRide: (rideId: String) -> Unit = {},
    onOpenChat: (conversationId: String) -> Unit = {},
    homeResults: SavedStateHandle? = null,
) {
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

    /* Back handler for maintaining 2-size stack: [HOME, <Any-Tab>] */
    BackHandler(enabled = activeTab != TabType.HOME) {
        handleOpenTab(TabType.HOME)
    }

    when (activeTab) {
        TabType.HOME -> {
            HomeTabComponent(
                modifier = modifier,
                onOpenLogin = onOpenLogin,
                onOpenCreateRide = onOpenCreateRide,
                onOpenRide = onOpenRide,
                homeResults = homeResults,
            )
        }

        // Community hosts the crew chats.
        TabType.COMMUNITY -> {
            ChatInboxHost(
                onOpenConversation = onOpenChat,
                onOpenLogin = onOpenLogin,
                modifier = modifier,
            )
        }

        else -> {}
    }
}


@Preview
@Composable
fun BottomNavGraphPreview() {
    TheRidersTheme() {
        Column {
            BottomNavGraph(
                bottomNavUiState = BottomNavUiState.Success(
                    TabType.HOME,
                    BottomNavUiState.Success.ActionBarUiState(fallbackDescriptionResId = R.string.community)
                )
            )
        }
    }
}