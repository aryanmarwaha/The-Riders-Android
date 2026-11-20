package com.theriders.ui.pages.notifications.list

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.domain.notifications.model.NotificationDestination
import com.theriders.ui.pages.notifications.common.NotificationFormat
import com.theriders.ui.pages.notifications.list.contract.NotificationsEffect
import com.theriders.ui.pages.notifications.list.screen.NotificationsScreen
import com.theriders.ui.pages.notifications.list.viewModels.NotificationsViewModel

/** `Routes.Notifications` destination (the bell). */
@Composable
fun NotificationsHost(
    onClose: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpen: (NotificationDestination) -> Unit,
) {
    val viewModel: NotificationsViewModel = hiltViewModel<NotificationsViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    val login by rememberUpdatedState(onOpenLogin)
    val open by rememberUpdatedState(onOpen)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                NotificationsEffect.Close -> close()
                NotificationsEffect.OpenLogin -> login()
                is NotificationsEffect.Open -> open(effect.destination)
                is NotificationsEffect.ShowError ->
                    Toast.makeText(
                        context,
                        NotificationFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }
    NotificationsScreen(state, viewModel::handleIntent)
}
