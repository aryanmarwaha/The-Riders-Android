package com.theriders.ui.pages.profile.rider

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.ui.pages.profile.rider.contract.RiderProfileEffect
import com.theriders.ui.pages.profile.rider.screen.RiderProfileScreen
import com.theriders.ui.pages.profile.rider.viewModels.RiderProfileViewModel

/** `Routes.RiderProfile` destination. */
@Composable
fun RiderProfileHost(onClose: () -> Unit, onOpenRide: (rideId: String) -> Unit) {
    val viewModel: RiderProfileViewModel = hiltViewModel<RiderProfileViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val close by rememberUpdatedState(onClose)
    val openRide by rememberUpdatedState(onOpenRide)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is RiderProfileEffect.OpenRide -> openRide(effect.rideId)
                RiderProfileEffect.Close -> close()
            }
        }
    }
    RiderProfileScreen(state, viewModel::handleIntent)
}
