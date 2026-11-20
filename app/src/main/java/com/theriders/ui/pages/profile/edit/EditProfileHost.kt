package com.theriders.ui.pages.profile.edit

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.R
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.edit.contract.EditProfileEffect
import com.theriders.ui.pages.profile.edit.screen.EditProfileScreen
import com.theriders.ui.pages.profile.edit.viewModels.EditProfileViewModel

/** `Routes.EditProfile` destination. */
@Composable
fun EditProfileHost(onClose: () -> Unit) {
    val viewModel: EditProfileViewModel = hiltViewModel<EditProfileViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                EditProfileEffect.Close -> close()
                EditProfileEffect.Saved -> {
                    Toast.makeText(context, R.string.profile_edit_saved, Toast.LENGTH_SHORT).show()
                    close()
                }

                is EditProfileEffect.ShowError ->
                    Toast.makeText(
                        context,
                        ProfileFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }
    EditProfileScreen(state, viewModel::handleIntent)
}
