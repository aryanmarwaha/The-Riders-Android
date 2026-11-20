package com.theriders.ui.pages.profile.garage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.ui.pages.profile.garage.contract.GarageEffect
import com.theriders.ui.pages.profile.garage.contract.GarageIntent
import com.theriders.ui.pages.profile.garage.screen.GarageScreen
import com.theriders.ui.pages.profile.garage.viewModels.GarageViewModel

/** `Routes.Garage` destination. */
@Composable
fun GarageHost(
    onClose: () -> Unit,
    onOpenBike: (bikeId: String?) -> Unit,
    onOpenLogin: () -> Unit
) {
    val viewModel: GarageViewModel = hiltViewModel<GarageViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val close by rememberUpdatedState(onClose)
    val openBike by rememberUpdatedState(onOpenBike)
    val login by rememberUpdatedState(onOpenLogin)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.handleIntent(GarageIntent.Resumed) }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is GarageEffect.OpenBike -> openBike(effect.bikeId)
                GarageEffect.Close -> close()
                GarageEffect.OpenLogin -> login()
            }
        }
    }
    GarageScreen(state, viewModel::handleIntent)
}
