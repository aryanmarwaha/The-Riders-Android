package com.theriders.ui.pages.profile.me

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.domain.profile.model.MyRidesTab
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.me.contract.ProfileMeEffect
import com.theriders.ui.pages.profile.me.contract.ProfileMeIntent
import com.theriders.ui.pages.profile.me.screen.ProfileMeScreen
import com.theriders.ui.pages.profile.me.viewModels.ProfileMeViewModel

/** The Profile tab (`TabType.MY_PROFILE`). */
@Composable
fun ProfileMeHost(
    onOpenLogin: () -> Unit,
    onOpenEdit: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFeedback: () -> Unit = {},
    onOpenGarage: () -> Unit,
    onOpenMyRides: (MyRidesTab) -> Unit,
    onOpenRider: (userId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ProfileMeViewModel = hiltViewModel<ProfileMeViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val login by rememberUpdatedState(onOpenLogin)
    val edit by rememberUpdatedState(onOpenEdit)
    val settings by rememberUpdatedState(onOpenSettings)
    val feedback by rememberUpdatedState(onOpenFeedback)
    val garage by rememberUpdatedState(onOpenGarage)
    val myRides by rememberUpdatedState(onOpenMyRides)
    val rider by rememberUpdatedState(onOpenRider)

    // Back from Edit / Garage / a ride: numbers and bike may have changed.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.handleIntent(ProfileMeIntent.Resumed) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ProfileMeEffect.OpenLogin -> login()
                ProfileMeEffect.OpenEdit -> edit()
                ProfileMeEffect.OpenSettings -> settings()
                ProfileMeEffect.OpenFeedback -> feedback()
                ProfileMeEffect.OpenGarage -> garage()
                is ProfileMeEffect.OpenMyRides -> myRides(effect.tab)
                is ProfileMeEffect.OpenRider -> rider(effect.userId)
                is ProfileMeEffect.ShowError ->
                    Toast.makeText(
                        context,
                        ProfileFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }
    ProfileMeScreen(state, viewModel::handleIntent, modifier)
}
