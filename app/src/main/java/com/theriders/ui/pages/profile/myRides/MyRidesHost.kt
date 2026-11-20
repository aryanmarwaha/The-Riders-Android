package com.theriders.ui.pages.profile.myRides

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.myRides.contract.MyRidesEffect
import com.theriders.ui.pages.profile.myRides.screen.MyRidesScreen
import com.theriders.ui.pages.profile.myRides.viewModels.MyRidesViewModel

/** `Routes.MyRides` destination. */
@Composable
fun MyRidesHost(
    onClose: () -> Unit,
    onOpenRide: (rideId: String) -> Unit,
    onOpenLogin: () -> Unit
) {
    val viewModel: MyRidesViewModel = hiltViewModel<MyRidesViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    val openRide by rememberUpdatedState(onOpenRide)
    val login by rememberUpdatedState(onOpenLogin)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is MyRidesEffect.OpenRide -> openRide(effect.rideId)
                MyRidesEffect.Close -> close()
                MyRidesEffect.OpenLogin -> login()
                is MyRidesEffect.ShowError ->
                    Toast.makeText(
                        context,
                        ProfileFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }
    MyRidesScreen(state, viewModel::handleIntent)
}
