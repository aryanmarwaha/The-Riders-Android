package com.theriders.ui.pages.editRide.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.ride.RideEditSaveResult
import com.theriders.domain.usecase.createride.FinishPublishedDraftUseCase
import com.theriders.domain.usecase.createride.ImportDraftPhotosUseCase
import com.theriders.domain.usecase.createride.UploadRidePhotoUseCase
import com.theriders.domain.usecase.ridedetails.GetRideDetailsUseCase
import com.theriders.domain.usecase.ridedetails.RemoveRideImageUseCase
import com.theriders.domain.usecase.ridedetails.SetRideCoverUseCase
import com.theriders.domain.usecase.ridedetails.UpdateRideUseCase
import com.theriders.domain.usecase.ridedetails.ValidateRideEditUseCase
import com.theriders.graph.Routes
import com.theriders.ui.pages.editRide.contract.EditRideAction
import com.theriders.ui.pages.editRide.contract.EditRideCommand
import com.theriders.ui.pages.editRide.contract.EditRideEffect
import com.theriders.ui.pages.editRide.contract.EditRideIntent
import com.theriders.ui.pages.editRide.contract.EditRideResult
import com.theriders.ui.pages.editRide.contract.EditRideState
import com.theriders.ui.pages.editRide.reducer.EditRideReducer
import com.theriders.ui.pages.routeEditor.reducer.RouteEditorCommandRunner
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface EditRideViewModel {
    val uiState: StateFlow<EditRideState>
    val effects: Flow<EditRideEffect>
    fun handleIntent(intent: EditRideIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: EditRideReducer,
        savedStateHandle: SavedStateHandle,
        private val getRideDetails: GetRideDetailsUseCase,
        private val updateRide: UpdateRideUseCase,
        private val routeRunner: RouteEditorCommandRunner,
        private val importDraftPhotos: ImportDraftPhotosUseCase,
        private val uploadRidePhoto: UploadRidePhotoUseCase,
        private val finishPublishedDraft: FinishPublishedDraftUseCase,
        private val removeRideImage: RemoveRideImageUseCase,
        private val setRideCover: SetRideCoverUseCase,
    ) : ViewModel(), EditRideViewModel {

        /** Pure and dependency-free, so it's created here instead of injected. */
        private val validateRideEdit = ValidateRideEditUseCase()

        private val state = MutableStateFlow(EditRideState())
        override val uiState: StateFlow<EditRideState> = state.asStateFlow()

        private val effectChannel = Channel<EditRideEffect>(Channel.BUFFERED)
        override val effects: Flow<EditRideEffect> = effectChannel.receiveAsFlow()

        init {
            dispatch(EditRideIntent.Opened(savedStateHandle.toRoute<Routes.EditRide>().rideId))
        }

        override fun handleIntent(intent: EditRideIntent) = dispatch(intent)

        /** Main thread only, so reductions run one after another. */
        private fun dispatch(action: EditRideAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: EditRideCommand) {
            when (command) {
                is EditRideCommand.LoadRide -> viewModelScope.launch {
                    dispatch(
                        when (val result = getRideDetails(command.rideId)) {
                            is DomainResult.Success -> EditRideResult.RideLoaded(result.data)
                            is DomainResult.Failure -> EditRideResult.RideLoadFailed(result.error)
                        }
                    )
                }

                is EditRideCommand.Validate -> dispatch(
                    EditRideResult.Validated(
                        validateRideEdit(command.original, command.form, command.participantCount)
                    )
                )

                is EditRideCommand.Save -> {
                    val issues =
                        validateRideEdit(command.original, command.form, command.participantCount)
                    if (issues.isNotEmpty()) {
                        dispatch(EditRideResult.SaveBlocked(issues))
                        return
                    }
                    viewModelScope.launch {
                        dispatch(
                            when (val result =
                                updateRide(
                                    command.rideId,
                                    command.original,
                                    command.form,
                                    command.route
                                )) {
                                is RideEditSaveResult.Saved -> EditRideResult.Saved(result.ride)
                                is RideEditSaveResult.RouteOnly -> EditRideResult.RouteSavedOnly(
                                    result.ride,
                                    result.error
                                )

                                is RideEditSaveResult.Failed -> EditRideResult.SaveFailed(result.error)
                            }
                        )
                    }
                }

                is EditRideCommand.Route ->
                    routeRunner.run(
                        viewModelScope,
                        command.command
                    ) { dispatch(EditRideResult.Route(it)) }

                is EditRideCommand.RemovePhoto -> viewModelScope.launch {
                    dispatch(
                        when (val result = removeRideImage(command.rideId, command.imageId)) {
                            is DomainResult.Success -> EditRideResult.PhotosUpdated(result.data)
                            is DomainResult.Failure -> EditRideResult.PhotoOpFailed(result.error)
                        }
                    )
                }

                is EditRideCommand.SetCover -> viewModelScope.launch {
                    dispatch(
                        when (val result =
                            setRideCover(command.rideId, command.imageIds, command.imageId)) {
                            is DomainResult.Success -> EditRideResult.PhotosUpdated(result.data)
                            is DomainResult.Failure -> EditRideResult.PhotoOpFailed(result.error)
                        }
                    )
                }

                is EditRideCommand.AddPhotos -> viewModelScope.launch { addPhotos(command) }
            }
        }

        /**
         * Copies the picked images into a temporary folder (compressed like a draft's), uploads them one by one,
         * deletes the copies and reloads the ride for the new image list.
         */
        private suspend fun addPhotos(command: EditRideCommand.AddPhotos) {
            val folder = PHOTO_FOLDER_PREFIX + command.rideId
            val imported = importDraftPhotos(folder, command.uris, command.alreadyAttached)
            var failed = imported.failed
            val total = imported.photos.size
            imported.photos.forEachIndexed { index, photo ->
                if (uploadRidePhoto(command.rideId, photo) is DomainResult.Failure) failed++
                dispatch(EditRideResult.PhotoUploadProgress(index + 1, total))
            }
            finishPublishedDraft(folder)
            dispatch(
                when (val result = getRideDetails(command.rideId)) {
                    is DomainResult.Success -> EditRideResult.PhotosAdded(result.data, failed)
                    is DomainResult.Failure ->
                        if (total == 0) EditRideResult.PhotoOpFailed(result.error)
                        else EditRideResult.PhotosAdded(null, failed)
                }
            )
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }

        private companion object {
            /** Temporary photo folder; the "edit-" prefix keeps it apart from draft folders. */
            const val PHOTO_FOLDER_PREFIX = "edit-"
        }
    }
}
