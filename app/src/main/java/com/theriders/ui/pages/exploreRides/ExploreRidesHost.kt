package com.theriders.ui.pages.exploreRides

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesEffect
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesIntent
import com.theriders.ui.pages.exploreRides.screen.ExploreRidesScreen
import com.theriders.ui.pages.exploreRides.viewModels.ExploreRidesViewModel
import com.theriders.ui.pages.rides.screen.errorMessageRes

/** `Routes.ExploreRides`: ride search, opened from the Rides tab's "Explore routes". */
@Composable
fun ExploreRidesHost(
    onClose: () -> Unit,
    onOpenRide: (rideId: String) -> Unit,
    onOpenLogin: () -> Unit,
) {
    val viewModel: ExploreRidesViewModel = hiltViewModel<ExploreRidesViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    val openRide by rememberUpdatedState(onOpenRide)
    val login by rememberUpdatedState(onOpenLogin)

    // "Near me": coarse location is enough; fine is offered too so Android shows its usual choice.
    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants -> viewModel.handleIntent(ExploreRidesIntent.LocationPermissionResult(grants.values.any { it })) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ExploreRidesEffect.Close -> close()
                is ExploreRidesEffect.OpenRide -> openRide(effect.rideId)
                ExploreRidesEffect.OpenLogin -> login()
                ExploreRidesEffect.RequestLocationPermission -> {
                    val granted = LOCATION_PERMISSIONS.any {
                        ContextCompat.checkSelfPermission(
                            context,
                            it
                        ) == PackageManager.PERMISSION_GRANTED
                    }
                    if (granted) viewModel.handleIntent(
                        ExploreRidesIntent.LocationPermissionResult(
                            true
                        )
                    )
                    else locationPermission.launch(LOCATION_PERMISSIONS)
                }

                is ExploreRidesEffect.ShowError ->
                    Toast.makeText(context, errorMessageRes(effect.error), Toast.LENGTH_SHORT)
                        .show()

                is ExploreRidesEffect.ShowMessage ->
                    Toast.makeText(context, effect.messageRes, Toast.LENGTH_SHORT).show()
            }
        }
    }

    ExploreRidesScreen(state = state, onIntent = viewModel::handleIntent)
}

private val LOCATION_PERMISSIONS =
    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
