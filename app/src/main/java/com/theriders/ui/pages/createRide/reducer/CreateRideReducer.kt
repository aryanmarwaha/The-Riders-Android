package com.theriders.ui.pages.createRide.reducer

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.ChatChoice
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.CreateRideStep
import com.theriders.domain.model.createride.DraftIssue
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.RideDraft
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.createRide.contract.AdminChatsState
import com.theriders.ui.pages.createRide.contract.ChatOption
import com.theriders.ui.pages.createRide.contract.CreateRideAction
import com.theriders.ui.pages.createRide.contract.CreateRideCommand
import com.theriders.ui.pages.createRide.contract.CreateRideDialog
import com.theriders.ui.pages.createRide.contract.CreateRideEffect
import com.theriders.ui.pages.createRide.contract.CreateRideIntent
import com.theriders.ui.pages.createRide.contract.CreateRideResult
import com.theriders.ui.pages.createRide.contract.CreateRideScreen
import com.theriders.ui.pages.createRide.contract.CreateRideState
import com.theriders.ui.pages.createRide.contract.IndexedPhoto
import com.theriders.ui.pages.createRide.contract.PhotoUpload
import com.theriders.ui.pages.createRide.contract.PlaceSearchState
import com.theriders.ui.pages.createRide.contract.PublishState
import com.theriders.ui.pages.createRide.contract.RouteStatus
import com.theriders.ui.pages.createRide.contract.UploadStatus
import com.theriders.ui.pages.createRide.contract.WaypointSlot
import javax.inject.Inject

private typealias CreateRideReduction = Reduction<CreateRideState, CreateRideCommand, CreateRideEffect>

/**
 * Pure state machine of the create-ride flow. Every draft edit emits a debounced [CreateRideCommand.SaveDraft], and
 * any change to the waypoints or vehicle re-routes (results for an outdated waypoint set are ignored by key).
 * Validation needs the clock, so it runs as a command and comes back as [CreateRideResult.StepValidated].
 */
class CreateRideReducer @Inject constructor() :
    Reducer<CreateRideState, CreateRideAction, CreateRideCommand, CreateRideEffect> {

    override fun reduce(state: CreateRideState, action: CreateRideAction): CreateRideReduction =
        when (action) {
            is CreateRideIntent -> reduceIntent(state, action)
            is CreateRideResult -> reduceResult(state, action)
        }

    // ---------------------------------------------------------------- intents

    private fun reduceIntent(
        state: CreateRideState,
        intent: CreateRideIntent
    ): CreateRideReduction {
        val draft = state.draft
        if (draft == null) {
            return if (intent is CreateRideIntent.Opened) {
                CreateRideReduction(
                    state,
                    commands = listOf(CreateRideCommand.LoadInitialDraft(intent.draftId))
                )
            } else {
                CreateRideReduction(
                    state,
                    effects = if (intent == CreateRideIntent.BackClicked) listOf(CreateRideEffect.Close) else emptyList()
                )
            }
        }
        return when (intent) {
            is CreateRideIntent.Opened -> CreateRideReduction(state)

            // Draft picker
            is CreateRideIntent.ResumeDraftClicked -> CreateRideReduction(
                state.copy(draftPicker = null),
                commands = listOf(CreateRideCommand.LoadSavedDraft(intent.id)),
            )

            is CreateRideIntent.DeleteSavedDraftClicked -> CreateRideReduction(
                state.copy(draftPicker = state.draftPicker?.filterNot { it.id == intent.id }
                    ?.ifEmpty { null }),
                commands = listOf(CreateRideCommand.DiscardDraft(intent.id)),
            )

            CreateRideIntent.StartFreshClicked -> CreateRideReduction(state.copy(draftPicker = null))

            // Navigation
            CreateRideIntent.ContinueClicked -> {
                val step = state.screen.step
                if (step == null) CreateRideReduction(state)
                else CreateRideReduction(
                    state,
                    commands = listOf(CreateRideCommand.ValidateStep(step, draft))
                )
            }

            CreateRideIntent.BackClicked -> back(state, draft)
            is CreateRideIntent.EditStepClicked -> goTo(
                state.copy(returnToReview = true, issues = emptyList()),
                CreateRideScreen.of(intent.step),
            )

            CreateRideIntent.PublishClicked ->
                if (state.publish.isCreating || state.publish.rideId != null) CreateRideReduction(
                    state
                )
                else CreateRideReduction(
                    state,
                    commands = listOf(CreateRideCommand.ValidateDraft(draft))
                )

            CreateRideIntent.DiscardDraftConfirmed -> CreateRideReduction(
                state.copy(dialog = null),
                commands = listOf(CreateRideCommand.DiscardDraft(draft.id)),
                effects = listOf(CreateRideEffect.Close),
            )

            CreateRideIntent.KeepDraftConfirmed -> CreateRideReduction(
                state.copy(dialog = null),
                commands = listOf(CreateRideCommand.SaveDraftNow(draft)),
                effects = listOf(CreateRideEffect.Close),
            )

            CreateRideIntent.LeaveWhileUploadingConfirmed -> CreateRideReduction(
                state.copy(dialog = null),
                commands = listOf(CreateRideCommand.CancelUploads),
                effects = listOf(CreateRideEffect.CloseAfterPublish),
            )

            CreateRideIntent.DialogDismissed -> CreateRideReduction(state.copy(dialog = null))

            // Route
            is CreateRideIntent.SearchOpened -> CreateRideReduction(
                state.copy(
                    search = PlaceSearchState(
                        intent.slot
                    )
                )
            )

            is CreateRideIntent.SearchQueryChanged -> searchQueryChanged(state, draft, intent.query)
            is CreateRideIntent.SuggestionPicked -> {
                val search = state.search ?: return CreateRideReduction(state)
                CreateRideReduction(
                    state.copy(search = search.copy(isResolving = true, error = null)),
                    commands = listOf(
                        CreateRideCommand.ResolveSuggestion(
                            search.slot,
                            intent.suggestion
                        )
                    ),
                )
            }

            CreateRideIntent.UseCurrentLocationClicked ->
                CreateRideReduction(
                    state,
                    effects = listOf(CreateRideEffect.RequestLocationPermission)
                )

            is CreateRideIntent.LocationPermissionResult -> {
                val search = state.search
                when {
                    search == null -> CreateRideReduction(state)
                    !intent.granted -> CreateRideReduction(
                        state,
                        effects = listOf(CreateRideEffect.ShowError(CreateRideError.LocationUnavailable))
                    )

                    else -> CreateRideReduction(
                        state.copy(isLocating = true),
                        commands = listOf(CreateRideCommand.ResolveCurrentLocation(search.slot)),
                    )
                }
            }

            CreateRideIntent.SearchClosed -> CreateRideReduction(
                state.copy(
                    search = null,
                    isLocating = false
                )
            )

            is CreateRideIntent.MapLongPressed -> {
                val slot = when {
                    draft.start == null -> WaypointSlot.Start
                    draft.end == null -> WaypointSlot.End
                    draft.stops.size < RideDraft.MAX_STOPS -> WaypointSlot.NewStop
                    else -> null
                }
                if (slot == null) CreateRideReduction(state)
                else CreateRideReduction(
                    state,
                    commands = listOf(CreateRideCommand.ResolvePin(slot, intent.point))
                )
            }

            is CreateRideIntent.RemoveStopClicked ->
                edit(state) { it.copy(stops = it.stops.filterIndexed { i, _ -> i != intent.index }) }

            CreateRideIntent.RetryRouteClicked -> {
                val failed = state.route as? RouteStatus.Failed ?: return CreateRideReduction(state)
                CreateRideReduction(
                    state.copy(route = RouteStatus.Computing(failed.key)),
                    commands = listOf(
                        CreateRideCommand.ComputeRoute(
                            failed.key,
                            draft.waypoints,
                            draft.vehicleType
                        )
                    ),
                )
            }

            // Details
            CreateRideIntent.AddPhotosClicked -> {
                val remaining = RideDraft.MAX_PHOTOS - draft.photos.size
                if (remaining <= 0 || state.isImportingPhotos) CreateRideReduction(state)
                else CreateRideReduction(
                    state,
                    effects = listOf(CreateRideEffect.LaunchPhotoPicker(remaining))
                )
            }

            is CreateRideIntent.PhotosPicked ->
                if (intent.uris.isEmpty()) CreateRideReduction(state)
                else CreateRideReduction(
                    state.copy(isImportingPhotos = true),
                    commands = listOf(
                        CreateRideCommand.ImportPhotos(
                            draft.id,
                            intent.uris,
                            draft.photos.size
                        )
                    ),
                )

            is CreateRideIntent.RemovePhotoClicked -> {
                val photo =
                    draft.photos.getOrNull(intent.index) ?: return CreateRideReduction(state)
                edit(state, extraCommands = listOf(CreateRideCommand.DeletePhotoFile(photo))) {
                    it.copy(photos = it.photos - photo)
                }
            }

            is CreateRideIntent.MakeCoverClicked -> {
                val photo =
                    draft.photos.getOrNull(intent.index) ?: return CreateRideReduction(state)
                edit(state) { it.copy(photos = listOf(photo) + (it.photos - photo)) }
            }

            is CreateRideIntent.TitleChanged -> edit(state) {
                it.copy(
                    title = intent.value.take(
                        RideDraft.TITLE_MAX
                    )
                )
            }

            is CreateRideIntent.DescriptionChanged ->
                edit(state) { it.copy(description = intent.value.take(RideDraft.DESCRIPTION_MAX)) }

            is CreateRideIntent.VehicleSelected -> edit(state) { it.copy(vehicleType = intent.value) }
            is CreateRideIntent.PaceSelected -> edit(state) { it.copy(difficulty = intent.value) }

            // Schedule
            CreateRideIntent.DateFieldClicked -> CreateRideReduction(state.copy(dialog = CreateRideDialog.DatePicker))
            CreateRideIntent.TimeFieldClicked -> CreateRideReduction(state.copy(dialog = CreateRideDialog.TimePicker))
            is CreateRideIntent.DatePicked -> edit(state.copy(dialog = null)) { it.copy(date = intent.date) }
            is CreateRideIntent.TimePicked -> edit(state.copy(dialog = null)) { it.copy(time = intent.time) }
            is CreateRideIntent.DurationStepped -> edit(state) {
                val current = it.effectiveDurationMinutes ?: DEFAULT_DURATION_MINUTES
                it.copy(
                    estimatedDurationMinutes = (current + intent.deltaMinutes)
                        .coerceIn(RideDraft.MIN_DURATION_MINUTES, RideDraft.MAX_DURATION_MINUTES)
                )
            }

            is CreateRideIntent.GroupSizeStepped -> edit(state) {
                val current = it.maxParticipants ?: RideDraft.DEFAULT_MAX_PARTICIPANTS
                it.copy(
                    maxParticipants = (current + intent.delta).coerceIn(
                        RideDraft.MIN_PARTICIPANTS,
                        RideDraft.MAX_PARTICIPANTS
                    )
                )
            }

            is CreateRideIntent.NoLimitToggled ->
                edit(state) { it.copy(maxParticipants = if (intent.noLimit) null else RideDraft.DEFAULT_MAX_PARTICIPANTS) }

            is CreateRideIntent.VisibilitySelected -> edit(state) { it.copy(visibility = intent.value) }
            is CreateRideIntent.JoinPolicySelected -> edit(state) { it.copy(joinPolicy = intent.value) }

            // Chat
            is CreateRideIntent.ChatOptionSelected -> {
                val withOption = state.copy(chatOption = intent.option, issues = emptyList())
                val reduction = when (intent.option) {
                    ChatOption.CREATE -> edit(withOption) { it.copy(chat = ChatChoice.CreateNew) }
                    ChatOption.NONE -> edit(withOption) { it.copy(chat = ChatChoice.None) }
                    ChatOption.ATTACH -> CreateRideReduction(withOption)
                }
                withAdminChatsLoaded(reduction)
            }

            is CreateRideIntent.AdminChatPicked ->
                edit(state.copy(chatOption = ChatOption.ATTACH)) {
                    it.copy(
                        chat = ChatChoice.Attach(
                            intent.chat.id,
                            intent.chat.title
                        )
                    )
                }

            CreateRideIntent.RetryAdminChatsClicked -> CreateRideReduction(
                state.copy(adminChats = AdminChatsState.Loading),
                commands = listOf(CreateRideCommand.LoadAdminChats),
            )

            // Published
            CreateRideIntent.RetryFailedUploadsClicked -> {
                val rideId = state.publish.rideId ?: return CreateRideReduction(state)
                val failed = state.publish.uploads.withIndex()
                    .filter { it.value.status == UploadStatus.FAILED }
                if (failed.isEmpty()) return CreateRideReduction(state)
                CreateRideReduction(
                    state.copy(publish = state.publish.copy(uploads = state.publish.uploads.map {
                        if (it.status == UploadStatus.FAILED) it.copy(status = UploadStatus.PENDING) else it
                    })),
                    commands = listOf(
                        CreateRideCommand.UploadPhotos(
                            rideId,
                            failed.map { IndexedPhoto(it.index, it.value.photo) })
                    ),
                )
            }

            CreateRideIntent.BackToHomeClicked ->
                if (state.publish.isUploading) CreateRideReduction(state.copy(dialog = CreateRideDialog.LeaveWhileUploading))
                else CreateRideReduction(
                    state,
                    effects = listOf(CreateRideEffect.CloseAfterPublish)
                )

            CreateRideIntent.ShareClicked -> CreateRideReduction(
                state,
                effects = listOf(CreateRideEffect.Share(draft))
            )

            CreateRideIntent.ViewRideClicked -> {
                val rideId = state.publish.rideId
                if (rideId == null || state.publish.isUploading) CreateRideReduction(state)
                else CreateRideReduction(state, effects = listOf(CreateRideEffect.OpenRide(rideId)))
            }
        }
    }

    // ---------------------------------------------------------------- results

    private fun reduceResult(
        state: CreateRideState,
        result: CreateRideResult
    ): CreateRideReduction {
        return when (result) {
            is CreateRideResult.InitialDraftReady -> {
                val loaded = loadDraft(state, result.draft)
                loaded.copy(
                    state = loaded.state.copy(
                        draftPicker = result.savedDrafts.ifEmpty { null },
                        organizer = result.organizer
                    )
                )
            }

            is CreateRideResult.SavedDraftLoaded ->
                if (result.draft == null) CreateRideReduction(state) else loadDraft(
                    state,
                    result.draft
                )

            is CreateRideResult.StepValidated -> {
                if (state.screen.step != result.step) return CreateRideReduction(state)
                val issues = result.issues + chatIssues(state, result.step)
                when {
                    issues.isNotEmpty() -> CreateRideReduction(state.copy(issues = issues))
                    state.returnToReview -> goTo(
                        state.copy(issues = emptyList()),
                        CreateRideScreen.REVIEW
                    )

                    else -> goTo(state.copy(issues = emptyList()), nextScreen(state.screen))
                }
            }

            is CreateRideResult.DraftValidated -> {
                val draft = state.draft ?: return CreateRideReduction(state)
                val issues = result.issues + chatIssues(state, CreateRideStep.CHAT)
                if (issues.isNotEmpty()) {
                    val step = issues.first().step
                    goTo(state.copy(returnToReview = true), CreateRideScreen.of(step))
                        .let { it.copy(state = it.state.copy(issues = issues.filter { issue -> issue.step == step })) }
                } else {
                    CreateRideReduction(
                        state.copy(publish = state.publish.copy(isCreating = true)),
                        commands = listOf(CreateRideCommand.CreateRide(draft)),
                    )
                }
            }

            is CreateRideResult.SuggestionsLoaded -> {
                val search = state.search
                if (search == null || search.query != result.query) CreateRideReduction(state)
                else CreateRideReduction(
                    state.copy(
                        search = search.copy(
                            suggestions = result.suggestions,
                            isSearching = false,
                            error = null
                        )
                    )
                )
            }

            is CreateRideResult.SuggestionsFailed -> {
                val search = state.search
                if (search == null || search.query != result.query) CreateRideReduction(state)
                else CreateRideReduction(
                    state.copy(
                        search = search.copy(
                            isSearching = false,
                            error = result.error
                        )
                    )
                )
            }

            is CreateRideResult.PlaceResolved -> edit(
                state.copy(
                    search = null,
                    isLocating = false
                )
            ) { applyPlace(it, result.slot, result.place) }

            is CreateRideResult.PlaceFailed -> CreateRideReduction(
                state.copy(search = state.search?.copy(isResolving = false), isLocating = false),
                effects = listOf(CreateRideEffect.ShowError(result.error)),
            )

            is CreateRideResult.RouteComputed -> {
                val draft = state.draft
                if (draft == null || state.route != RouteStatus.Computing(result.key)) CreateRideReduction(
                    state
                )
                else {
                    val updated = draft.copy(route = result.route)
                    CreateRideReduction(
                        state.copy(draft = updated, route = RouteStatus.Idle),
                        commands = listOf(CreateRideCommand.SaveDraft(updated)),
                    )
                }
            }

            is CreateRideResult.RouteFailed ->
                if (state.route != RouteStatus.Computing(result.key)) CreateRideReduction(state)
                else CreateRideReduction(
                    state.copy(
                        route = RouteStatus.Failed(
                            result.key,
                            result.error
                        )
                    )
                )

            is CreateRideResult.PhotosImported -> {
                val imported = result.result
                val skipped = if (imported.failed > 0 || imported.skippedOverLimit > 0) {
                    listOf(
                        CreateRideEffect.PhotosSkipped(
                            imported.failed,
                            imported.skippedOverLimit
                        )
                    )
                } else {
                    emptyList()
                }
                val reduction = edit(state.copy(isImportingPhotos = false)) {
                    it.copy(photos = (it.photos + imported.photos).take(RideDraft.MAX_PHOTOS))
                }
                reduction.copy(effects = reduction.effects + skipped)
            }

            is CreateRideResult.AdminChatsLoaded -> CreateRideReduction(
                state.copy(
                    adminChats = AdminChatsState.Loaded(
                        result.chats
                    )
                )
            )

            is CreateRideResult.AdminChatsFailed -> CreateRideReduction(
                state.copy(
                    adminChats = AdminChatsState.Failed(
                        result.error
                    )
                )
            )

            is CreateRideResult.RideCreated -> {
                val draft = state.draft ?: return CreateRideReduction(state)
                val uploads = draft.photos.map { PhotoUpload(it, UploadStatus.PENDING) }
                CreateRideReduction(
                    state.copy(
                        screen = CreateRideScreen.PUBLISHED,
                        issues = emptyList(),
                        publish = PublishState(
                            isCreating = false,
                            rideId = result.rideId,
                            uploads = uploads
                        ),
                    ),
                    commands = if (uploads.isEmpty()) {
                        listOf(CreateRideCommand.FinishDraft(draft.id))
                    } else {
                        listOf(
                            CreateRideCommand.UploadPhotos(
                                result.rideId,
                                draft.photos.mapIndexed { i, photo -> IndexedPhoto(i, photo) })
                        )
                    },
                )
            }

            is CreateRideResult.CreateFailed -> {
                val unpublished = state.copy(publish = state.publish.copy(isCreating = false))
                val draft = state.draft
                if ((result.error == RemoteError.LoginRequired || result.error == RemoteError.SessionExpired) && draft != null) {
                    // Keep the work: the draft is offered again after logging in.
                    CreateRideReduction(
                        unpublished,
                        commands = listOf(CreateRideCommand.SaveDraftNow(draft)),
                        effects = listOf(CreateRideEffect.OpenLogin),
                    )
                } else {
                    CreateRideReduction(
                        unpublished,
                        effects = listOf(CreateRideEffect.ShowRemoteError(result.error))
                    )
                }
            }

            is CreateRideResult.UploadStarted -> CreateRideReduction(
                updateUpload(
                    state,
                    result.index,
                    UploadStatus.UPLOADING
                )
            )

            is CreateRideResult.UploadFinished -> {
                val updated = updateUpload(
                    state,
                    result.index,
                    if (result.success) UploadStatus.DONE else UploadStatus.FAILED
                )
                val draft = updated.draft
                val allDone = !updated.publish.isUploading && updated.publish.failedCount == 0
                CreateRideReduction(
                    updated,
                    commands = if (allDone && draft != null) listOf(
                        CreateRideCommand.FinishDraft(
                            draft.id
                        )
                    ) else emptyList(),
                )
            }
        }
    }

    // ---------------------------------------------------------------- helpers

    /** Applies an edit to the draft: autosave, clear shown issues, re-route if the waypoints or vehicle changed. */
    private fun edit(
        state: CreateRideState,
        extraCommands: List<CreateRideCommand> = emptyList(),
        transform: (RideDraft) -> RideDraft,
    ): CreateRideReduction {
        val old = state.draft ?: return CreateRideReduction(state)
        var updated = transform(old)
        var route = state.route
        val commands = extraCommands.toMutableList()
        if (routeKey(updated) != routeKey(old)) {
            updated = updated.copy(route = null)
            route = if (updated.start != null && updated.end != null) {
                val key = routeKey(updated)
                commands += CreateRideCommand.ComputeRoute(
                    key,
                    updated.waypoints,
                    updated.vehicleType
                )
                RouteStatus.Computing(key)
            } else {
                RouteStatus.Idle
            }
        }
        commands += CreateRideCommand.SaveDraft(updated)
        return CreateRideReduction(
            state.copy(draft = updated, route = route, issues = emptyList()),
            commands = commands
        )
    }

    private fun loadDraft(state: CreateRideState, draft: RideDraft): CreateRideReduction {
        val chatOption = when (draft.chat) {
            ChatChoice.CreateNew -> ChatOption.CREATE
            is ChatChoice.Attach -> ChatOption.ATTACH
            ChatChoice.None -> ChatOption.NONE
        }
        val needsRoute = draft.start != null && draft.end != null && draft.route == null
        val key = routeKey(draft)
        return CreateRideReduction(
            state.copy(
                draft = draft,
                screen = CreateRideScreen.ROUTE,
                issues = emptyList(),
                returnToReview = false,
                chatOption = chatOption,
                route = if (needsRoute) RouteStatus.Computing(key) else RouteStatus.Idle,
            ),
            commands = if (needsRoute) listOf(
                CreateRideCommand.ComputeRoute(
                    key,
                    draft.waypoints,
                    draft.vehicleType
                )
            ) else emptyList(),
        )
    }

    private fun back(state: CreateRideState, draft: RideDraft): CreateRideReduction = when {
        state.dialog != null -> CreateRideReduction(state.copy(dialog = null))
        state.search != null -> CreateRideReduction(state.copy(search = null, isLocating = false))
        state.draftPicker != null -> CreateRideReduction(
            state,
            effects = listOf(CreateRideEffect.Close)
        )

        else -> when (state.screen) {
            CreateRideScreen.ROUTE ->
                if (draft.hasContent) CreateRideReduction(state.copy(dialog = CreateRideDialog.LeaveDraft))
                else CreateRideReduction(state, effects = listOf(CreateRideEffect.Close))

            CreateRideScreen.DETAILS -> goTo(
                state.copy(
                    issues = emptyList(),
                    returnToReview = false
                ), CreateRideScreen.ROUTE
            )

            CreateRideScreen.SCHEDULE -> goTo(
                state.copy(
                    issues = emptyList(),
                    returnToReview = false
                ), CreateRideScreen.DETAILS
            )

            CreateRideScreen.CHAT -> goTo(
                state.copy(issues = emptyList(), returnToReview = false),
                CreateRideScreen.SCHEDULE
            )

            CreateRideScreen.REVIEW -> goTo(
                state.copy(
                    issues = emptyList(),
                    returnToReview = false
                ), CreateRideScreen.CHAT
            )

            CreateRideScreen.PUBLISHED -> reduceIntent(state, CreateRideIntent.BackToHomeClicked)
        }
    }

    private fun goTo(state: CreateRideState, screen: CreateRideScreen): CreateRideReduction {
        val moved = CreateRideReduction(state.copy(screen = screen))
        return if (screen == CreateRideScreen.CHAT) withAdminChatsLoaded(moved) else moved
    }

    /** Starts loading the admin chats when "Use one of my chats" is selected and they aren't loaded yet. */
    private fun withAdminChatsLoaded(reduction: CreateRideReduction): CreateRideReduction {
        val state = reduction.state
        val needsLoad = state.chatOption == ChatOption.ATTACH &&
                (state.adminChats == AdminChatsState.Idle || state.adminChats is AdminChatsState.Failed)
        return if (!needsLoad) reduction
        else reduction.copy(
            state = state.copy(adminChats = AdminChatsState.Loading),
            commands = reduction.commands + CreateRideCommand.LoadAdminChats,
        )
    }

    private fun chatIssues(state: CreateRideState, step: CreateRideStep): List<DraftIssue> =
        if (step == CreateRideStep.CHAT && state.chatOption == ChatOption.ATTACH && state.draft?.chat !is ChatChoice.Attach) {
            listOf(DraftIssue.CHAT_NOT_PICKED)
        } else {
            emptyList()
        }

    private fun searchQueryChanged(
        state: CreateRideState,
        draft: RideDraft,
        query: String
    ): CreateRideReduction {
        val search = state.search ?: return CreateRideReduction(state)
        val searchable = query.trim().length >= MIN_QUERY_LENGTH
        return CreateRideReduction(
            state.copy(
                search = search.copy(
                    query = query,
                    isSearching = searchable,
                    suggestions = if (searchable) search.suggestions else emptyList(),
                    error = null,
                )
            ),
            commands = listOf(
                CreateRideCommand.SearchPlaces(
                    query,
                    near = (draft.start ?: draft.end)?.location
                )
            ),
        )
    }

    private fun updateUpload(
        state: CreateRideState,
        index: Int,
        status: UploadStatus
    ): CreateRideState =
        state.copy(publish = state.publish.copy(uploads = state.publish.uploads.mapIndexed { i, upload ->
            if (i == index) upload.copy(status = status) else upload
        }))

    private fun nextScreen(screen: CreateRideScreen): CreateRideScreen = when (screen) {
        CreateRideScreen.ROUTE -> CreateRideScreen.DETAILS
        CreateRideScreen.DETAILS -> CreateRideScreen.SCHEDULE
        CreateRideScreen.SCHEDULE -> CreateRideScreen.CHAT
        CreateRideScreen.CHAT, CreateRideScreen.REVIEW -> CreateRideScreen.REVIEW
        CreateRideScreen.PUBLISHED -> CreateRideScreen.PUBLISHED
    }

    companion object {
        private const val DEFAULT_DURATION_MINUTES = 60
        private const val MIN_QUERY_LENGTH = 2

        /** Identifies what a route was computed for. */
        fun routeKey(draft: RideDraft): String =
            draft.vehicleType.name + "|" + draft.waypoints.joinToString(";") { "${it.location.lat},${it.location.lng}" }

        fun applyPlace(draft: RideDraft, slot: WaypointSlot, place: Place): RideDraft =
            when (slot) {
                WaypointSlot.Start -> draft.copy(start = place)
                WaypointSlot.End -> draft.copy(end = place)
                is WaypointSlot.Stop ->
                    if (slot.index in draft.stops.indices) draft.copy(
                        stops = draft.stops.toMutableList().also { it[slot.index] = place })
                    else draft

                WaypointSlot.NewStop ->
                    if (draft.stops.size < RideDraft.MAX_STOPS) draft.copy(stops = draft.stops + place) else draft
            }
    }
}
