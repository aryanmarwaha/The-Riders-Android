package com.theriders.ui.pages.editRide

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.R
import com.theriders.domain.model.createride.RideDraft
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.pages.editRide.contract.EditRideEffect
import com.theriders.ui.pages.editRide.contract.EditRideIntent
import com.theriders.ui.pages.editRide.mapper.EditRideUiMapper
import com.theriders.ui.pages.editRide.screen.EditRideScreen
import com.theriders.ui.pages.editRide.viewModels.EditRideViewModel
import com.theriders.ui.pages.routeEditor.contract.RouteEditorEffect
import com.theriders.ui.pages.routeEditor.contract.RouteEditorIntent

/**
 * `Routes.EditRide` destination.
 *
 * @param onClose leaving; `changed` = photos or the route were already saved, so ride details should reload.
 * @param onSaved saved; ride details reload. `openChatId` = open the crew chat to tell riders.
 */
@Composable
fun EditRideHost(
    onClose: (changed: Boolean) -> Unit,
    onSaved: (openChatId: String?) -> Unit,
    onOpenLogin: () -> Unit,
) {
    val viewModel: EditRideViewModel = hiltViewModel<EditRideViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currentOnClose by rememberUpdatedState(onClose)
    val currentOnSaved by rememberUpdatedState(onSaved)
    val currentOnOpenLogin by rememberUpdatedState(onOpenLogin)

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(RideDraft.MAX_PHOTOS)
    ) { uris -> viewModel.handleIntent(EditRideIntent.PhotosPicked(uris.map { it.toString() })) }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        viewModel.handleIntent(
            EditRideIntent.Route(RouteEditorIntent.LocationPermissionResult(grants.values.any { it }))
        )
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is EditRideEffect.Close -> currentOnClose(effect.changed)
                is EditRideEffect.Saved -> {
                    Toast.makeText(context, R.string.edit_ride_saved, Toast.LENGTH_SHORT).show()
                    currentOnSaved(effect.openChatId)
                }

                EditRideEffect.NotEditable -> {
                    Toast.makeText(context, R.string.edit_ride_not_editable, Toast.LENGTH_LONG)
                        .show()
                    currentOnClose(false)
                }

                EditRideEffect.OpenLogin -> currentOnOpenLogin()
                is EditRideEffect.ShowError -> Toast.makeText(
                    context,
                    EditRideUiMapper.errorText(effect.error, context.resources),
                    Toast.LENGTH_LONG,
                ).show()

                is EditRideEffect.RouteSavedOnly -> Toast.makeText(
                    context,
                    context.getString(
                        R.string.edit_ride_route_saved_only,
                        EditRideUiMapper.errorText(effect.error, context.resources)
                    ),
                    Toast.LENGTH_LONG,
                ).show()

                is EditRideEffect.LaunchPhotoPicker ->
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

                is EditRideEffect.PhotosFailed -> Toast.makeText(
                    context,
                    context.resources.getQuantityString(
                        R.plurals.edit_ride_photos_failed,
                        effect.count,
                        effect.count
                    ),
                    Toast.LENGTH_LONG,
                ).show()

                is EditRideEffect.Route -> when (val routeEffect = effect.effect) {
                    RouteEditorEffect.RequestLocationPermission -> {
                        val granted = LOCATION_PERMISSIONS.any {
                            ContextCompat.checkSelfPermission(
                                context,
                                it
                            ) == PackageManager.PERMISSION_GRANTED
                        }
                        if (granted) viewModel.handleIntent(
                            EditRideIntent.Route(RouteEditorIntent.LocationPermissionResult(true))
                        )
                        else locationPermission.launch(LOCATION_PERMISSIONS)
                    }

                    is RouteEditorEffect.ShowError -> Toast.makeText(
                        context,
                        CreateRideUiMapper.errorText(routeEffect.error),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    BackHandler { viewModel.handleIntent(EditRideIntent.BackClicked) }

    EditRideScreen(state = state, onIntent = viewModel::handleIntent)
}

private val LOCATION_PERMISSIONS =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
