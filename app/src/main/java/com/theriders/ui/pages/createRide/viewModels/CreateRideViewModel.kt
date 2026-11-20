package com.theriders.ui.pages.createRide.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.profile.Viewer
import com.theriders.domain.model.ride.Rider
import com.theriders.domain.usecase.createride.CleanUpDraftPhotosUseCase
import com.theriders.domain.usecase.createride.ComputeRouteUseCase
import com.theriders.domain.usecase.createride.CreateRideFromDraftUseCase
import com.theriders.domain.usecase.createride.DeleteRideDraftUseCase
import com.theriders.domain.usecase.createride.FinishPublishedDraftUseCase
import com.theriders.domain.usecase.createride.GetAdminConversationsUseCase
import com.theriders.domain.usecase.createride.GetCurrentLocationPlaceUseCase
import com.theriders.domain.usecase.createride.GetPlaceAtUseCase
import com.theriders.domain.usecase.createride.GetRideDraftUseCase
import com.theriders.domain.usecase.createride.ImportDraftPhotosUseCase
import com.theriders.domain.usecase.createride.NewRideDraftUseCase
import com.theriders.domain.usecase.createride.ObserveRideDraftsUseCase
import com.theriders.domain.usecase.createride.RemoveDraftPhotoUseCase
import com.theriders.domain.usecase.createride.ResolvePlaceUseCase
import com.theriders.domain.usecase.createride.SaveRideDraftUseCase
import com.theriders.domain.usecase.createride.SearchPlacesUseCase
import com.theriders.domain.usecase.createride.UploadRidePhotoUseCase
import com.theriders.domain.usecase.createride.ValidateRideDraftUseCase
import com.theriders.domain.profile.usecase.ObserveViewerUseCase
import com.theriders.graph.Routes
import com.theriders.ui.pages.createRide.contract.CreateRideAction
import com.theriders.ui.pages.createRide.contract.CreateRideCommand
import com.theriders.ui.pages.createRide.contract.CreateRideEffect
import com.theriders.ui.pages.createRide.contract.CreateRideIntent
import com.theriders.ui.pages.createRide.contract.CreateRideResult
import com.theriders.ui.pages.createRide.contract.CreateRideState
import com.theriders.ui.pages.createRide.reducer.CreateRideReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

interface CreateRideViewModel {
    val uiState: StateFlow<CreateRideState>
    val effects: Flow<CreateRideEffect>
    fun handleIntent(intent: CreateRideIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: CreateRideReducer,
        private val savedStateHandle: SavedStateHandle,
        private val newRideDraft: NewRideDraftUseCase,
        private val getRideDraft: GetRideDraftUseCase,
        private val observeRideDrafts: ObserveRideDraftsUseCase,
        private val saveRideDraft: SaveRideDraftUseCase,
        private val deleteRideDraft: DeleteRideDraftUseCase,
        private val cleanUpDraftPhotos: CleanUpDraftPhotosUseCase,
        private val validateRideDraft: ValidateRideDraftUseCase,
        private val searchPlaces: SearchPlacesUseCase,
        private val resolvePlace: ResolvePlaceUseCase,
        private val getCurrentLocationPlace: GetCurrentLocationPlaceUseCase,
        private val getPlaceAt: GetPlaceAtUseCase,
        private val computeRoute: ComputeRouteUseCase,
        private val importDraftPhotos: ImportDraftPhotosUseCase,
        private val removeDraftPhoto: RemoveDraftPhotoUseCase,
        private val getAdminConversations: GetAdminConversationsUseCase,
        private val createRideFromDraft: CreateRideFromDraftUseCase,
        private val uploadRidePhoto: UploadRidePhotoUseCase,
        private val finishPublishedDraft: FinishPublishedDraftUseCase,
        private val observeViewer: ObserveViewerUseCase,
    ) : ViewModel(),
        CreateRideViewModel {

        private val state = MutableStateFlow(CreateRideState())
        override val uiState: StateFlow<CreateRideState> = state.asStateFlow()

        private val effectChannel = Channel<CreateRideEffect>(Channel.BUFFERED)
        override val effects: Flow<CreateRideEffect> = effectChannel.receiveAsFlow()

        private var saveJob: Job? = null
        private var searchJob: Job? = null
        private var routeJob: Job? = null
        private var uploadJob: Job? = null

        /** Once the ride exists, no more draft saves (the draft row was deleted on purpose). */
        private var published = false

        init {
            // After process death the draft id we were editing wins over the navigation argument.
            val restoredId = savedStateHandle.get<String>(KEY_DRAFT_ID)
            val routeDraftId =
                runCatching { savedStateHandle.toRoute<Routes.CreateRide>().draftId }.getOrNull()
            dispatch(CreateRideIntent.Opened(restoredId ?: routeDraftId))
        }

        override fun handleIntent(intent: CreateRideIntent) = dispatch(intent)

        /**
         * One step of the MVI loop: reducer → new state, one-shot effects, then side-effect commands (whose results
         * come back here as actions). Called on the main thread only (Compose callbacks, viewModelScope), so
         * reductions run strictly one after another.
         */
        private fun dispatch(action: CreateRideAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach { execute(it) }
        }

        /** Runs a side effect; its outcome is reported by calling [dispatch] with a result action. */
        private fun execute(command: CreateRideCommand) {
            when (command) {
                is CreateRideCommand.LoadInitialDraft -> launchAndDispatch {
                    val existing = command.draftId?.let { getRideDraft(it) }
                    val draft = existing ?: newRideDraft()
                    savedStateHandle[KEY_DRAFT_ID] = draft.id
                    // Offer saved drafts only when starting from scratch.
                    val saved =
                        if (command.draftId == null) observeRideDrafts().first() else emptyList()
                    cleanUpDraftPhotos(keepDraftId = draft.id)
                    val organizer = (observeViewer().first() as? Viewer.Member)?.profile?.let {
                        Rider(
                            it.id,
                            it.displayName ?: it.firstName
                        )
                    }
                    CreateRideResult.InitialDraftReady(draft, saved, organizer)
                }

                is CreateRideCommand.LoadSavedDraft -> launchAndDispatch {
                    val draft = getRideDraft(command.id)
                    if (draft != null) savedStateHandle[KEY_DRAFT_ID] = draft.id
                    CreateRideResult.SavedDraftLoaded(draft)
                }

                is CreateRideCommand.DeleteSavedDraft, is CreateRideCommand.DiscardDraft -> {
                    val id = (command as? CreateRideCommand.DeleteSavedDraft)?.id
                        ?: (command as CreateRideCommand.DiscardDraft).draftId
                    if (id == state.value.draft?.id) saveJob?.cancel()
                    // The screen may close right away: finish the delete anyway.
                    viewModelScope.launch { withContext(NonCancellable) { deleteRideDraft(id) } }
                }

                is CreateRideCommand.SaveDraft -> {
                    if (published) return
                    saveJob?.cancel()
                    saveJob = viewModelScope.launch {
                        delay(AUTOSAVE_DEBOUNCE_MS.milliseconds)
                        saveRideDraft(command.draft)
                    }
                }

                is CreateRideCommand.SaveDraftNow -> {
                    saveJob?.cancel()
                    if (!published) viewModelScope.launch {
                        withContext(NonCancellable) {
                            saveRideDraft(
                                command.draft
                            )
                        }
                    }
                }

                is CreateRideCommand.ValidateStep -> launchAndDispatch {
                    CreateRideResult.StepValidated(
                        command.step,
                        validateRideDraft.forStep(command.draft, command.step)
                    )
                }

                is CreateRideCommand.ValidateDraft -> launchAndDispatch {
                    CreateRideResult.DraftValidated(validateRideDraft(command.draft))
                }

                is CreateRideCommand.SearchPlaces -> {
                    searchJob?.cancel()
                    searchJob = viewModelScope.launch {
                        delay(SEARCH_DEBOUNCE_MS)
                        dispatch(
                            when (val result = searchPlaces(command.query, command.near)) {
                                is DomainResult.Success -> CreateRideResult.SuggestionsLoaded(
                                    command.query,
                                    result.data
                                )

                                is DomainResult.Failure -> CreateRideResult.SuggestionsFailed(
                                    command.query,
                                    result.error
                                )
                            }
                        )
                    }
                }

                is CreateRideCommand.ResolveSuggestion -> launchAndDispatch {
                    when (val result = resolvePlace(command.suggestion)) {
                        is DomainResult.Success -> CreateRideResult.PlaceResolved(
                            command.slot,
                            result.data
                        )

                        is DomainResult.Failure -> CreateRideResult.PlaceFailed(result.error)
                    }
                }

                is CreateRideCommand.ResolveCurrentLocation -> launchAndDispatch {
                    when (val result = getCurrentLocationPlace()) {
                        is DomainResult.Success -> CreateRideResult.PlaceResolved(
                            command.slot,
                            result.data
                        )

                        is DomainResult.Failure -> CreateRideResult.PlaceFailed(result.error)
                    }
                }

                is CreateRideCommand.ResolvePin -> launchAndDispatch {
                    when (val result = getPlaceAt(command.point)) {
                        is DomainResult.Success -> CreateRideResult.PlaceResolved(
                            command.slot,
                            result.data
                        )

                        is DomainResult.Failure -> CreateRideResult.PlaceFailed(result.error)
                    }
                }

                is CreateRideCommand.ComputeRoute -> {
                    routeJob?.cancel()
                    routeJob = viewModelScope.launch {
                        dispatch(
                            when (val result =
                                computeRoute(command.waypoints, command.vehicleType)) {
                                is DomainResult.Success -> CreateRideResult.RouteComputed(
                                    command.key,
                                    result.data
                                )

                                is DomainResult.Failure -> CreateRideResult.RouteFailed(
                                    command.key,
                                    result.error
                                )
                            }
                        )
                    }
                }

                is CreateRideCommand.ImportPhotos -> launchAndDispatch {
                    CreateRideResult.PhotosImported(
                        importDraftPhotos(
                            command.draftId,
                            command.uris,
                            command.alreadyAttached
                        )
                    )
                }

                is CreateRideCommand.DeletePhotoFile -> viewModelScope.launch {
                    removeDraftPhoto(
                        command.photo
                    )
                }

                CreateRideCommand.LoadAdminChats -> launchAndDispatch {
                    when (val result = getAdminConversations()) {
                        is DomainResult.Success -> CreateRideResult.AdminChatsLoaded(result.data.items)
                        is DomainResult.Failure -> CreateRideResult.AdminChatsFailed(result.error)
                    }
                }

                is CreateRideCommand.CreateRide -> {
                    // A pending autosave must not bring the draft row back after the ride exists.
                    saveJob?.cancel()
                    launchAndDispatch {
                        when (val result = createRideFromDraft(command.draft)) {
                            is DomainResult.Success -> {
                                published = true
                                CreateRideResult.RideCreated(result.data)
                            }

                            is DomainResult.Failure -> CreateRideResult.CreateFailed(result.error)
                        }
                    }
                }

                is CreateRideCommand.UploadPhotos -> {
                    uploadJob = viewModelScope.launch {
                        for (item in command.photos) {
                            dispatch(CreateRideResult.UploadStarted(item.index))
                            val result = uploadRidePhoto(command.rideId, item.photo)
                            dispatch(
                                CreateRideResult.UploadFinished(
                                    item.index,
                                    success = result is DomainResult.Success
                                )
                            )
                        }
                    }
                }

                is CreateRideCommand.FinishDraft ->
                    viewModelScope.launch {
                        withContext(NonCancellable) {
                            finishPublishedDraft(
                                command.draftId
                            )
                        }
                    }

                CreateRideCommand.CancelUploads -> uploadJob?.cancel()
            }
        }

        /** viewModelScope runs on the main thread, so [dispatch] stays sequential; use cases switch threads themselves. */
        private inline fun launchAndDispatch(crossinline block: suspend () -> CreateRideResult) {
            viewModelScope.launch { dispatch(block()) }
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }

        private companion object {
            const val KEY_DRAFT_ID = "createRide.draftId"
            const val AUTOSAVE_DEBOUNCE_MS = 500L
            const val SEARCH_DEBOUNCE_MS = 300L
        }
    }
}
