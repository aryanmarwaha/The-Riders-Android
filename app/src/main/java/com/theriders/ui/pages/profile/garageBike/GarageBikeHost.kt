package com.theriders.ui.pages.profile.garageBike

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeEffect
import com.theriders.ui.pages.profile.garageBike.screen.GarageBikeScreen
import com.theriders.ui.pages.profile.garageBike.viewModels.GarageBikeViewModel

/** `Routes.GarageBike` destination. */
@Composable
fun GarageBikeHost(onClose: () -> Unit) {
    val viewModel: GarageBikeViewModel = hiltViewModel<GarageBikeViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                GarageBikeEffect.Close -> close()
                is GarageBikeEffect.ShowError ->
                    Toast.makeText(
                        context,
                        ProfileFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }
    GarageBikeScreen(state, viewModel::handleIntent)
}
