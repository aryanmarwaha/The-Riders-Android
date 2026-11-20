package com.theriders.ui.pages.chat.inbox

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.ui.pages.chat.common.ChatFormat
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxEffect
import com.theriders.ui.pages.chat.inbox.contract.ChatInboxIntent
import com.theriders.ui.pages.chat.inbox.screen.ChatInboxScreen
import com.theriders.ui.pages.chat.inbox.viewModels.ChatInboxViewModel

/** Chats tab content (Community tab): inbox + one-time notification permission prompt (Android 13+). */
@Composable
fun ChatInboxHost(
    onOpenConversation: (conversationId: String) -> Unit,
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ChatInboxViewModel = hiltViewModel<ChatInboxViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currentOpen by rememberUpdatedState(onOpenConversation)
    val currentLogin by rememberUpdatedState(onOpenLogin)

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    // Asked at most once per install: the ViewModel stores that the prompt was shown.
    LaunchedEffect(state.isGuest, state.notificationPromptPending) {
        if (!state.isGuest && state.notificationPromptPending && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.handleIntent(ChatInboxIntent.NotificationPromptShown)
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ChatInboxEffect.OpenConversation -> currentOpen(effect.conversationId)
                ChatInboxEffect.OpenLogin -> currentLogin()
                is ChatInboxEffect.ShowError ->
                    Toast.makeText(
                        context,
                        ChatFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }

    ChatInboxScreen(state = state, onIntent = viewModel::handleIntent, modifier = modifier)
}
