package com.theriders.ui.pages.chat.info

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.R
import com.theriders.ui.pages.chat.common.ChatFormat
import com.theriders.ui.pages.chat.info.contract.ChatInfoEffect
import com.theriders.ui.pages.chat.info.contract.ChatInfoIntent
import com.theriders.ui.pages.chat.info.screen.ChatInfoScreen
import com.theriders.ui.pages.chat.info.viewModels.ChatInfoViewModel

/** `Routes.ChatInfo` destination. */
@Composable
fun ChatInfoHost(
    onClose: () -> Unit,
    onLeftChat: () -> Unit,
    onOpenRide: (rideId: String) -> Unit,
    onOpenAddMembers: (conversationId: String) -> Unit,
    onOpenRider: (userId: String) -> Unit = {},
) {
    val viewModel: ChatInfoViewModel = hiltViewModel<ChatInfoViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    val left by rememberUpdatedState(onLeftChat)
    val ride by rememberUpdatedState(onOpenRide)
    val add by rememberUpdatedState(onOpenAddMembers)
    val rider by rememberUpdatedState(onOpenRider)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ChatInfoEffect.Close -> close()
                ChatInfoEffect.LeftChat -> left()
                is ChatInfoEffect.OpenRide -> ride(effect.rideId)
                is ChatInfoEffect.OpenAddMembers -> add(effect.conversationId)
                is ChatInfoEffect.OpenRider -> rider(effect.userId)
                ChatInfoEffect.Saved -> Toast.makeText(
                    context,
                    R.string.chat_info_saved,
                    Toast.LENGTH_SHORT
                ).show()

                is ChatInfoEffect.ShowError ->
                    Toast.makeText(
                        context,
                        ChatFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }
    BackHandler { viewModel.handleIntent(ChatInfoIntent.BackClicked) }
    ChatInfoScreen(state, viewModel::handleIntent)
}
