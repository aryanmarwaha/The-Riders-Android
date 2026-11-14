package com.theriders.ui.pages.createRide

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.R
import com.theriders.domain.model.createride.RideDraft
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.DraftPickerSheet
import com.theriders.ui.pages.createRide.component.PlaceSearchSheet
import com.theriders.ui.pages.createRide.contract.CreateRideDialog
import com.theriders.ui.pages.createRide.contract.CreateRideEffect
import com.theriders.ui.pages.createRide.contract.CreateRideIntent
import com.theriders.ui.pages.createRide.contract.CreateRideScreen
import com.theriders.ui.pages.createRide.contract.CreateRideState
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.pages.createRide.screen.ChatStepScreen
import com.theriders.ui.pages.createRide.screen.DetailsStepScreen
import com.theriders.ui.pages.createRide.screen.PublishedScreen
import com.theriders.ui.pages.createRide.screen.ReviewScreen
import com.theriders.ui.pages.createRide.screen.RideDatePickerDialog
import com.theriders.ui.pages.createRide.screen.RideTimePickerDialog
import com.theriders.ui.pages.createRide.screen.RouteStepScreen
import com.theriders.ui.pages.createRide.screen.ScheduleStepScreen
import com.theriders.ui.pages.createRide.viewModels.CreateRideViewModel
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples

/**
 * Full-screen create-ride flow: Route → Details → When & crew → Crew chat → Review → "Your ride is live".
 * Connects [CreateRideViewModel] to the stateless step screens and handles one-shot effects (pickers, permission,
 * share sheet, navigation).
 */
@Composable
fun CreateRideHost(
    onClose: () -> Unit,
    onPublished: () -> Unit,
    onOpenLogin: () -> Unit,
) {
    val viewModel: CreateRideViewModel = hiltViewModel<CreateRideViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val currentOnClose by rememberUpdatedState(onClose)
    val currentOnPublished by rememberUpdatedState(onPublished)
    val currentOnOpenLogin by rememberUpdatedState(onOpenLogin)

    // System Photo Picker: no storage permission needed. The import copies the files right away.
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(RideDraft.MAX_PHOTOS)
    ) { uris -> viewModel.handleIntent(CreateRideIntent.PhotosPicked(uris.map { it.toString() })) }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants -> viewModel.handleIntent(CreateRideIntent.LocationPermissionResult(grants.values.any { it })) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                CreateRideEffect.Close -> currentOnClose()
                CreateRideEffect.CloseAfterPublish -> currentOnPublished()
                CreateRideEffect.OpenLogin -> currentOnOpenLogin()
                CreateRideEffect.RequestLocationPermission -> {
                    val granted = LOCATION_PERMISSIONS.any {
                        ContextCompat.checkSelfPermission(
                            context,
                            it
                        ) == PackageManager.PERMISSION_GRANTED
                    }
                    if (granted) viewModel.handleIntent(
                        CreateRideIntent.LocationPermissionResult(
                            true
                        )
                    )
                    else locationPermission.launch(LOCATION_PERMISSIONS)
                }

                is CreateRideEffect.LaunchPhotoPicker -> {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }

                is CreateRideEffect.Share -> {
                    val text = CreateRideUiMapper.shareText(effect.draft, context.resources, locale)
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, text)
                    context.startActivity(Intent.createChooser(send, null))
                }

                CreateRideEffect.ChatComingSoon ->
                    Toast.makeText(
                        context,
                        R.string.create_ride_chat_coming_soon,
                        Toast.LENGTH_SHORT
                    ).show()

                is CreateRideEffect.ShowRemoteError ->
                    Toast.makeText(
                        context,
                        CreateRideUiMapper.remoteErrorText(effect.error, context.resources),
                        Toast.LENGTH_LONG
                    ).show()

                is CreateRideEffect.ShowError ->
                    Toast.makeText(
                        context,
                        CreateRideUiMapper.errorText(effect.error),
                        Toast.LENGTH_SHORT
                    ).show()

                is CreateRideEffect.PhotosSkipped -> {
                    val message = buildList {
                        if (effect.failed > 0) add(
                            context.resources.getQuantityString(
                                R.plurals.create_ride_photos_failed,
                                effect.failed,
                                effect.failed
                            )
                        )
                        if (effect.overLimit > 0) add(context.getString(R.string.create_ride_photos_over_limit))
                    }.joinToString(" ")
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    BackHandler { viewModel.handleIntent(CreateRideIntent.BackClicked) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        CreateRideContent(state = state, onIntent = viewModel::handleIntent)
    }
}

@Composable
private fun CreateRideContent(state: CreateRideState, onIntent: (CreateRideIntent) -> Unit) {
    val draft = state.draft
    if (draft == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = CyberCyan, modifier = Modifier.size(32.dp))
        }
        return
    }

    AnimatedContent(
        targetState = state.screen,
        transitionSpec = {
            val forward = targetState.ordinal > initialState.ordinal
            (slideInHorizontally { width -> if (forward) width / 4 else -width / 4 } + fadeIn())
                .togetherWith(slideOutHorizontally { width -> if (forward) -width / 4 else width / 4 } + fadeOut())
        },
        label = "createRideStep",
    ) { screen ->
        when (screen) {
            CreateRideScreen.ROUTE -> RouteStepScreen(state, draft, onIntent)
            CreateRideScreen.DETAILS -> DetailsStepScreen(state, draft, onIntent)
            CreateRideScreen.SCHEDULE -> ScheduleStepScreen(state, draft, onIntent)
            CreateRideScreen.CHAT -> ChatStepScreen(state, draft, onIntent)
            CreateRideScreen.REVIEW -> ReviewScreen(state, draft, onIntent)
            CreateRideScreen.PUBLISHED -> PublishedScreen(state.publish, draft, onIntent)
        }
    }

    state.search?.let { search ->
        PlaceSearchSheet(
            search = search,
            isLocating = state.isLocating,
            onQueryChange = { onIntent(CreateRideIntent.SearchQueryChanged(it)) },
            onPick = { onIntent(CreateRideIntent.SuggestionPicked(it)) },
            onUseCurrentLocation = { onIntent(CreateRideIntent.UseCurrentLocationClicked) },
            onDismiss = { onIntent(CreateRideIntent.SearchClosed) },
        )
    }

    state.draftPicker?.let { drafts ->
        DraftPickerSheet(
            drafts = drafts,
            onResume = { onIntent(CreateRideIntent.ResumeDraftClicked(it)) },
            onDelete = { onIntent(CreateRideIntent.DeleteSavedDraftClicked(it)) },
            onStartNew = { onIntent(CreateRideIntent.StartFreshClicked) },
        )
    }

    when (state.dialog) {
        CreateRideDialog.LeaveDraft -> ConfirmDialog(
            title = stringResource(R.string.create_ride_leave_title),
            body = stringResource(R.string.create_ride_leave_body),
            confirm = stringResource(R.string.create_ride_keep_draft),
            onConfirm = { onIntent(CreateRideIntent.KeepDraftConfirmed) },
            dismiss = stringResource(R.string.create_ride_discard),
            onDismissButton = { onIntent(CreateRideIntent.DiscardDraftConfirmed) },
            dismissIsDestructive = true,
            onDismissRequest = { onIntent(CreateRideIntent.DialogDismissed) },
        )

        CreateRideDialog.LeaveWhileUploading -> ConfirmDialog(
            title = stringResource(R.string.create_ride_leave_uploading_title),
            body = stringResource(R.string.create_ride_leave_uploading_body),
            confirm = stringResource(R.string.create_ride_stay),
            onConfirm = { onIntent(CreateRideIntent.DialogDismissed) },
            dismiss = stringResource(R.string.create_ride_leave),
            onDismissButton = { onIntent(CreateRideIntent.LeaveWhileUploadingConfirmed) },
            dismissIsDestructive = true,
            onDismissRequest = { onIntent(CreateRideIntent.DialogDismissed) },
        )

        CreateRideDialog.DatePicker -> RideDatePickerDialog(
            initial = draft.date,
            onPick = { onIntent(CreateRideIntent.DatePicked(it)) },
            onDismiss = { onIntent(CreateRideIntent.DialogDismissed) },
        )

        CreateRideDialog.TimePicker -> RideTimePickerDialog(
            initial = draft.time,
            onPick = { onIntent(CreateRideIntent.TimePicked(it)) },
            onDismiss = { onIntent(CreateRideIntent.DialogDismissed) },
        )

        null -> Unit
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    onConfirm: () -> Unit,
    dismiss: String,
    onDismissButton: () -> Unit,
    dismissIsDestructive: Boolean,
    onDismissRequest: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = KuroiBlack,
        title = {
            Text(
                title,
                style = CreateRideText.bodyStrong.copy(fontSize = CreateRideText.button.fontSize)
            )
        },
        text = { Text(body, style = CreateRideText.sub.copy(color = IceWhite)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    confirm,
                    style = CreateRideText.link
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissButton) {
                Text(
                    dismiss,
                    style = CreateRideText.link.copy(color = if (dismissIsDestructive) CoralRed else IceWhite)
                )
            }
        },
    )
}

private val LOCATION_PERMISSIONS =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun CreateRideContentLoadingPreview() {
    TheRidersTheme { CreateRideContent(state = CreateRideState(), onIntent = {}) }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun CreateRideContentDetailsPreview() {
    TheRidersTheme {
        CreateRideContent(
            state = CreateRideState(
                draft = PreviewSamples.fullDraft,
                screen = CreateRideScreen.DETAILS
            ), onIntent = {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 860
)
@Composable
private fun CreateRideContentLeaveDialogPreview() {
    TheRidersTheme {
        CreateRideContent(
            state = CreateRideState(
                draft = PreviewSamples.fullDraft,
                dialog = CreateRideDialog.LeaveDraft
            ),
            onIntent = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 400
)
@Composable
private fun ConfirmDialogPreview() {
    TheRidersTheme {
        ConfirmDialog(
            title = "Photos are still uploading",
            body = "Your ride is live. If you leave now, the photos that haven't finished won't be added.",
            confirm = "Stay",
            onConfirm = {},
            dismiss = "Leave",
            onDismissButton = {},
            dismissIsDestructive = true,
            onDismissRequest = {},
        )
    }
}
