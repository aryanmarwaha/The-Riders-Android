package com.theriders.ui.pages.profile.settings

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.BuildConfig
import com.theriders.R
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.settings.contract.SettingsEffect
import com.theriders.ui.pages.profile.settings.screen.SettingsScreen
import com.theriders.ui.pages.profile.settings.viewModels.SettingsViewModel

/** `Routes.Settings` destination. [onSignedOut] leaves for the login screen and clears the back stack. */
@Composable
fun SettingsHost(
    onClose: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onSignedOut: () -> Unit,
    onOpenDeveloperOptions: () -> Unit = {},
) {
    val viewModel: SettingsViewModel = hiltViewModel<SettingsViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    val notifications by rememberUpdatedState(onOpenNotifications)
    val edit by rememberUpdatedState(onOpenEditProfile)
    val signedOut by rememberUpdatedState(onSignedOut)
    val developerOptions by rememberUpdatedState(onOpenDeveloperOptions)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SettingsEffect.Close -> close()
                SettingsEffect.OpenNotifications -> notifications()
                SettingsEffect.OpenEditProfile -> edit()
                SettingsEffect.PasswordSaved ->
                    Toast.makeText(context, R.string.profile_password_saved, Toast.LENGTH_SHORT)
                        .show()

                is SettingsEffect.SignedOut -> {
                    if (effect.accountDeleted) Toast.makeText(
                        context,
                        R.string.profile_delete_done,
                        Toast.LENGTH_LONG
                    ).show()
                    signedOut()
                }

                SettingsEffect.OpenDeveloperOptions -> developerOptions()

                is SettingsEffect.ShowMessage ->
                    Toast.makeText(context, effect.messageRes, Toast.LENGTH_SHORT).show()

                is SettingsEffect.ShowError ->
                    Toast.makeText(
                        context,
                        ProfileFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }
    SettingsScreen(
        state,
        appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        onIntent = viewModel::handleIntent
    )
}
