package com.theriders.ui.pages.profile.notifications

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsEffect
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsIntent
import com.theriders.ui.pages.profile.notifications.screen.NotificationSettingsScreen
import com.theriders.ui.pages.profile.notifications.viewModels.NotificationSettingsViewModel

/** `Routes.NotificationSettings` destination. Re-checks the system permission whenever it comes back to front. */
@Composable
fun NotificationSettingsHost(onClose: () -> Unit) {
    val viewModel: NotificationSettingsViewModel =
        hiltViewModel<NotificationSettingsViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val blocked = !NotificationManagerCompat.from(context).areNotificationsEnabled()
        viewModel.handleIntent(NotificationSettingsIntent.SystemPermissionChecked(blocked))
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                NotificationSettingsEffect.Close -> close()
                NotificationSettingsEffect.OpenSystemSettings -> context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )

                is NotificationSettingsEffect.ShowError ->
                    Toast.makeText(
                        context,
                        ProfileFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }
    NotificationSettingsScreen(state, viewModel::handleIntent)
}
