package com.theriders

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.graph.MainNavGraph
import com.theriders.ui.pages.chat.push.ChatNotifications
import com.theriders.ui.pages.notifications.push.UpdateNotifications
import kotlinx.coroutines.flow.MutableStateFlow
import com.theriders.ui.theme.TheRidersTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    /** Chat to open from a notification tap (cold start or while running). */
    private val pendingChatId = MutableStateFlow<String?>(null)

    /** `theriders://…` link from an "Updates" notification tap. */
    private val pendingDeepLink = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition {
            mainViewModel.startDestination.value == null
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleChatIntent(intent)
        setContent {
            TheRidersTheme {
                val startDestination by mainViewModel.startDestination.collectAsStateWithLifecycle()
                startDestination?.let { start ->
                    val chatId by pendingChatId.collectAsStateWithLifecycle()
                    val deepLink by pendingDeepLink.collectAsStateWithLifecycle()
                    MainNavGraph(
                        startDestination = start,
                        onCommand = {},
                        pendingChatId = chatId,
                        onChatOpened = { pendingChatId.value = null },
                        pendingDeepLink = deepLink,
                        onDeepLinkOpened = { pendingDeepLink.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleChatIntent(intent)
    }

    private fun handleChatIntent(intent: Intent?) {
        intent?.getStringExtra(ChatNotifications.EXTRA_CONVERSATION_ID)
            ?.let { pendingChatId.value = it }
        intent?.getStringExtra(UpdateNotifications.EXTRA_DEEP_LINK)
            ?.let { pendingDeepLink.value = it }
    }
}
