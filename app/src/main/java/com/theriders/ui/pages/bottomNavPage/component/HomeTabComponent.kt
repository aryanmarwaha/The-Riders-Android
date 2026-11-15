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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.SavedStateHandle
import com.theriders.R
import com.theriders.graph.RIDE_CREATED_RESULT_KEY
import com.theriders.ui.pages.home.contract.HomeEffect
import com.theriders.ui.pages.home.contract.HomeIntent
import com.theriders.ui.pages.home.screen.HomeScreen
import com.theriders.ui.pages.home.screen.errorMessageRes
import com.theriders.ui.pages.home.viewModels.HomeViewModel

/**
 * Home tab host: connects [HomeViewModel] to the stateless [HomeScreen] and handles one-shot effects.
 * Destinations that don't exist yet (explore, all rides) show "Coming soon".
 * When a ride was just published, [homeResults] carries [RIDE_CREATED_RESULT_KEY] and the feed reloads.
 */
@Composable
fun ColumnScope.HomeTabComponent(
    modifier: Modifier = Modifier,
    onOpenLogin: () -> Unit = {},
    onOpenCreateRide: () -> Unit = {},
    onOpenRide: (rideId: String) -> Unit = {},
    homeResults: SavedStateHandle? = null,
) {
    val viewModel: HomeViewModel = hiltViewModel<HomeViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currentOnOpenLogin by rememberUpdatedState(onOpenLogin)
    val currentOnOpenCreateRide by rememberUpdatedState(onOpenCreateRide)
    val currentOnOpenRide by rememberUpdatedState(onOpenRide)

    LaunchedEffect(homeResults) {
        homeResults?.getStateFlow(RIDE_CREATED_RESULT_KEY, false)?.collect { created ->
            if (created) {
                homeResults[RIDE_CREATED_RESULT_KEY] = false
                viewModel.handleIntent(HomeIntent.Refresh)
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                HomeEffect.OpenLogin -> currentOnOpenLogin()
                HomeEffect.OpenCreateRide -> currentOnOpenCreateRide()
                is HomeEffect.OpenRide -> currentOnOpenRide(effect.rideId)
                is HomeEffect.ShowError ->
                    Toast.makeText(context, errorMessageRes(effect.error), Toast.LENGTH_SHORT)
                        .show()
                // TODO(navigation): route once these screens exist.
                HomeEffect.OpenExploreRoutes, HomeEffect.OpenAllRides ->
                    Toast.makeText(context, R.string.home_coming_soon, Toast.LENGTH_SHORT).show()
            }
        }
    }

    HomeScreen(
        state = state,
        onIntent = viewModel::handleIntent,
        // The caller's modifier already carries the Column weight.
        modifier = modifier.background(MaterialTheme.colorScheme.background),
    )
}
