package com.theriders.ui.pages.bottomNavPage.component

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.SavedStateHandle
import com.theriders.graph.RIDE_CREATED_RESULT_KEY
import com.theriders.ui.pages.rides.contract.RidesEffect
import com.theriders.ui.pages.rides.contract.RidesIntent
import com.theriders.ui.pages.rides.screen.RidesScreen
import com.theriders.ui.pages.rides.screen.errorMessageRes
import com.theriders.ui.pages.rides.viewModels.RidesViewModel

/**
 * Rides tab host: connects [RidesViewModel] to the stateless [RidesScreen] and handles one-shot effects.
 * When a ride was just published, [ridesResults] carries [RIDE_CREATED_RESULT_KEY] and the feed reloads. Coming back
 * to the tab (from ride details, another screen or the app) reloads quietly, so joined / started rides show up.
 */
@Composable
fun ColumnScope.RidesTabComponent(
    modifier: Modifier = Modifier,
    onOpenLogin: () -> Unit = {},
    onOpenCreateRide: () -> Unit = {},
    onOpenRide: (rideId: String) -> Unit = {},
    onOpenExploreRoutes: () -> Unit = {},
    onOpenMyRides: (tab: String) -> Unit = {},
    onOpenChat: (conversationId: String) -> Unit = {},
    ridesResults: SavedStateHandle? = null,
) {
    val viewModel: RidesViewModel = hiltViewModel<RidesViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currentOnOpenLogin by rememberUpdatedState(onOpenLogin)
    val currentOnOpenCreateRide by rememberUpdatedState(onOpenCreateRide)
    val currentOnOpenRide by rememberUpdatedState(onOpenRide)
    val currentOnOpenExplore by rememberUpdatedState(onOpenExploreRoutes)
    val currentOnOpenMyRides by rememberUpdatedState(onOpenMyRides)
    val currentOnOpenChat by rememberUpdatedState(onOpenChat)

    // Quiet reload when the tab comes back; ignored while the first load (from the ViewModel) is still running.
    LifecycleResumeEffect(viewModel) {
        viewModel.handleIntent(RidesIntent.Resumed)
        onPauseOrDispose { }
    }

    LaunchedEffect(ridesResults) {
        ridesResults?.getStateFlow(RIDE_CREATED_RESULT_KEY, false)?.collect { created ->
            if (created) {
                ridesResults[RIDE_CREATED_RESULT_KEY] = false
                viewModel.handleIntent(RidesIntent.Refresh)
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RidesEffect.OpenLogin -> currentOnOpenLogin()
                RidesEffect.OpenCreateRide -> currentOnOpenCreateRide()
                is RidesEffect.OpenRide -> currentOnOpenRide(effect.rideId)
                is RidesEffect.ShowError ->
                    Toast.makeText(context, errorMessageRes(effect.error), Toast.LENGTH_SHORT)
                        .show()
                RidesEffect.OpenExploreRoutes -> currentOnOpenExplore()
                is RidesEffect.OpenMyRides -> currentOnOpenMyRides(effect.tab)
                is RidesEffect.OpenChat -> currentOnOpenChat(effect.conversationId)
            }
        }
    }

    RidesScreen(
        state = state,
        onIntent = viewModel::handleIntent,
        // The caller's modifier already carries the Column weight.
        modifier = modifier.background(MaterialTheme.colorScheme.background),
    )
}
