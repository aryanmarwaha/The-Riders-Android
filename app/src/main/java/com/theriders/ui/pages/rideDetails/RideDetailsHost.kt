package com.theriders.ui.pages.rideDetails

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.R
import com.theriders.ui.pages.rideDetails.contract.RideDetailsEffect
import com.theriders.ui.pages.rideDetails.contract.RideDetailsIntent
import com.theriders.ui.pages.rideDetails.mapper.RideDetailsUiMapper
import com.theriders.ui.pages.rideDetails.screen.RideDetailsScreen
import com.theriders.ui.pages.rideDetails.viewModels.RideDetailsViewModel

/**
 * `Routes.RideDetails` destination: connects [RideDetailsViewModel] to the stateless [RideDetailsScreen] and
 * handles one-shot effects (share sheet, Maps, toasts, navigation).
 */
@Composable
fun RideDetailsHost(
    onClose: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenChat: (conversationId: String) -> Unit,
    onOpenRider: (userId: String) -> Unit = {},
    onOpenEdit: (rideId: String) -> Unit = {},
    /** True once after the edit screen saved; the host reloads the ride and calls [onRideEditedHandled]. */
    rideEdited: Boolean = false,
    onRideEditedHandled: () -> Unit = {},
) {
    val viewModel: RideDetailsViewModel = hiltViewModel<RideDetailsViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val currentOnClose by rememberUpdatedState(onClose)
    val currentOnOpenLogin by rememberUpdatedState(onOpenLogin)
    val currentOnOpenChat by rememberUpdatedState(onOpenChat)
    val currentOnOpenRider by rememberUpdatedState(onOpenRider)
    val currentOnOpenEdit by rememberUpdatedState(onOpenEdit)

    LaunchedEffect(rideEdited) {
        if (rideEdited) {
            viewModel.handleIntent(RideDetailsIntent.RideEdited)
            onRideEditedHandled()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            val resources = context.resources
            when (effect) {
                RideDetailsEffect.Close -> currentOnClose()
                RideDetailsEffect.OpenLogin -> currentOnOpenLogin()
                is RideDetailsEffect.Share -> {
                    val send = Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(
                            Intent.EXTRA_TEXT,
                            RideDetailsUiMapper.shareText(effect.ride, resources, locale)
                        )
                    context.startActivity(Intent.createChooser(send, null))
                }

                is RideDetailsEffect.OpenMaps -> RideDetailsUiMapper.mapsUri(effect.ride)
                    ?.let { uri ->
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        } catch (e: ActivityNotFoundException) {
                            Toast.makeText(
                                context,
                                R.string.ride_details_error_generic,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                is RideDetailsEffect.OpenChat -> currentOnOpenChat(effect.conversationId)
                is RideDetailsEffect.OpenRider -> currentOnOpenRider(effect.userId)

                is RideDetailsEffect.OpenEdit -> currentOnOpenEdit(effect.rideId)

                RideDetailsEffect.ChatLinked ->
                    Toast.makeText(context, R.string.ride_details_chat_linked, Toast.LENGTH_SHORT)
                        .show()

                is RideDetailsEffect.ActionDone -> Toast.makeText(
                    context,
                    RideDetailsUiMapper.actionDoneText(
                        effect.action,
                        effect.ride,
                        effect.previousStatus,
                        resources
                    ),
                    Toast.LENGTH_SHORT,
                ).show()

                is RideDetailsEffect.ShowError ->
                    Toast.makeText(
                        context,
                        RideDetailsUiMapper.errorText(effect.error, resources),
                        Toast.LENGTH_LONG
                    ).show()
            }
        }
    }

    BackHandler { viewModel.handleIntent(RideDetailsIntent.BackClicked) }

    RideDetailsScreen(state = state, onIntent = viewModel::handleIntent)
}
