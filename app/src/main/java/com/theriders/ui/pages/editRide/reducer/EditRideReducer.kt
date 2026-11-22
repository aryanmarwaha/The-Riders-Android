package com.theriders.ui.pages.editRide.reducer

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideEditForm
import com.theriders.domain.model.ride.RideStatus
import com.theriders.domain.model.ride.VehicleType
import com.theriders.domain.model.ride.toRouteEdit
import com.theriders.ui.pages.editRide.contract.PhotoOp
import com.theriders.ui.pages.editRide.contract.UploadProgress
import com.theriders.ui.pages.routeEditor.contract.RouteEditorState
import com.theriders.ui.pages.routeEditor.reducer.RouteEditorReducer
import com.theriders.ui.pages.routeEditor.reducer.RouteEditorReduction
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.editRide.contract.EditRideAction
import com.theriders.ui.pages.editRide.contract.EditRideCommand
import com.theriders.ui.pages.editRide.contract.EditRideDialog
import com.theriders.ui.pages.editRide.contract.EditRideEffect
import com.theriders.ui.pages.editRide.contract.EditRideIntent
import com.theriders.ui.pages.editRide.contract.EditRideResult
import com.theriders.ui.pages.editRide.contract.EditRideState
import javax.inject.Inject

private typealias EditRideReduction = Reduction<EditRideState, EditRideCommand, EditRideEffect>

/** Pure state machine of the edit-ride screen. Validation runs in the ViewModel (it needs the clock). */
class EditRideReducer @Inject constructor(
    private val routeEditor: RouteEditorReducer,
) :
    Reducer<EditRideState, EditRideAction, EditRideCommand, EditRideEffect> {

    override fun reduce(state: EditRideState, action: EditRideAction): EditRideReduction =
        when (action) {
            is EditRideIntent -> reduceIntent(state, action)
            is EditRideResult -> reduceResult(state, action)
        }

    private fun reduceIntent(state: EditRideState, intent: EditRideIntent): EditRideReduction =
        when (intent) {
            is EditRideIntent.Opened ->
                if (state.rideId == intent.rideId) EditRideReduction(state)
                else EditRideReduction(
                    EditRideState(rideId = intent.rideId),
                    commands = listOf(EditRideCommand.LoadRide(intent.rideId)),
                )

            EditRideIntent.Retry -> EditRideReduction(
                state.copy(loadError = null),
                commands = listOf(EditRideCommand.LoadRide(state.rideId)),
            )

            EditRideIntent.BackClicked -> when {
                state.dialog != null && state.dialog != EditRideDialog.DISCARD ->
                    EditRideReduction(state.copy(dialog = null))

                state.routeEditor?.search != null ->
                    EditRideReduction(
                        state.copy(
                            routeEditor = state.routeEditor?.copy(
                                search = null,
                                isLocating = false
                            )
                        )
                    )

                state.routeEditor != null -> closeRouteEditor(state)
                state.ridersWarning -> EditRideReduction(state.copy(ridersWarning = false))

                state.isDirty && state.dialog == null ->
                    EditRideReduction(state.copy(dialog = EditRideDialog.DISCARD))

                else -> EditRideReduction(
                    state.copy(dialog = null),
                    effects = listOf(EditRideEffect.Close(state.changedOnServer))
                )
            }

            EditRideIntent.DiscardConfirmed ->
                if (state.dialog == EditRideDialog.DISCARD_ROUTE) {
                    EditRideReduction(state.copy(dialog = null, routeEditor = null))
                } else {
                    EditRideReduction(
                        state.copy(dialog = null),
                        effects = listOf(EditRideEffect.Close(state.changedOnServer))
                    )
                }

            EditRideIntent.DialogDismissed -> EditRideReduction(state.copy(dialog = null))

            EditRideIntent.SaveClicked -> when {
                state.original == null || state.form == null || state.isSaving || state.photoOp != null ->
                    EditRideReduction(state)

                // Nothing changed: just leave.
                !state.isDirty -> EditRideReduction(
                    state,
                    effects = listOf(EditRideEffect.Close(state.changedOnServer))
                )

                state.affectsRiders -> EditRideReduction(state.copy(ridersWarning = true))
                else -> startSave(state.copy(openChatAfterSave = false))
            }

            is EditRideIntent.RidersWarningConfirmed ->
                if (!state.ridersWarning) EditRideReduction(state)
                else startSave(
                    state.copy(
                        ridersWarning = false,
                        openChatAfterSave = intent.tellCrew && state.ride?.conversationId != null,
                    )
                )

            EditRideIntent.RidersWarningDismissed -> EditRideReduction(state.copy(ridersWarning = false))

            // ------------------------------------------------ route
            EditRideIntent.EditRouteClicked -> openRouteEditor(state, recheck = false)
            EditRideIntent.RecheckRouteClicked -> openRouteEditor(state, recheck = true)

            EditRideIntent.UndoRouteClicked ->
                if (state.routeEdit == null || state.isSaving) EditRideReduction(state)
                else EditRideReduction(
                    state.copy(
                        routeEdit = null,
                        routeVehicle = state.ride?.vehicleType
                    )
                )

            is EditRideIntent.Route -> state.routeEditor
                ?.let { embed(state, routeEditor.reduce(it, intent.intent)) }
                ?: EditRideReduction(state)

            EditRideIntent.RouteDoneClicked -> {
                val editor = state.routeEditor
                val edit = editor?.toRouteEdit()
                if (editor == null || edit == null || !editor.isReady) EditRideReduction(state)
                else {
                    val ride = state.ride
                    val published = ride?.toRouteEdit()
                    val publishedKey = if (ride != null && published != null) {
                        RouteEditorState.keyOf(
                            published.start,
                            published.stops,
                            published.end,
                            ride.vehicleType
                        )
                    } else null
                    // Back to exactly what's published: nothing to send.
                    if (ride != null && editor.key == publishedKey) EditRideReduction(
                        state.copy(
                            routeEditor = null,
                            routeEdit = null,
                            routeVehicle = ride.vehicleType
                        )
                    )
                    else EditRideReduction(
                        state.copy(
                            routeEditor = null,
                            routeEdit = edit,
                            routeVehicle = editor.vehicleType
                        )
                    )
                }
            }

            EditRideIntent.RouteCloseClicked -> closeRouteEditor(state)

            // ------------------------------------------------ photos
            EditRideIntent.AddPhotosClicked ->
                if (state.photoOp != null || state.photoSlotsLeft <= 0 || state.ride == null) EditRideReduction(
                    state
                )
                else EditRideReduction(
                    state,
                    effects = listOf(EditRideEffect.LaunchPhotoPicker(state.photoSlotsLeft))
                )

            is EditRideIntent.PhotosPicked -> {
                val count = minOf(intent.uris.size, state.photoSlotsLeft)
                if (count <= 0 || state.photoOp != null) EditRideReduction(state)
                else EditRideReduction(
                    state.copy(photoOp = PhotoOp.ADDING, uploadProgress = UploadProgress(0, count)),
                    commands = listOf(
                        EditRideCommand.AddPhotos(
                            state.rideId,
                            intent.uris,
                            state.images.size
                        )
                    ),
                )
            }

            is EditRideIntent.RemovePhotoClicked ->
                if (state.photoOp != null) EditRideReduction(state)
                else EditRideReduction(
                    state.copy(photoOp = PhotoOp.REMOVING),
                    commands = listOf(EditRideCommand.RemovePhoto(state.rideId, intent.imageId)),
                )

            is EditRideIntent.MakeCoverClicked -> {
                val ids = state.images.mapNotNull { it.id }
                if (state.photoOp != null || ids.firstOrNull() == intent.imageId || intent.imageId !in ids) {
                    EditRideReduction(state)
                } else EditRideReduction(
                    state.copy(photoOp = PhotoOp.COVER),
                    commands = listOf(EditRideCommand.SetCover(state.rideId, ids, intent.imageId)),
                )
            }

            is EditRideIntent.TitleChanged -> edit(state) { it.copy(title = intent.value) }
            is EditRideIntent.DescriptionChanged -> edit(state) { it.copy(description = intent.value) }
            is EditRideIntent.VehicleSelected -> edit(state) { it.copy(vehicleType = intent.value) }
            is EditRideIntent.PaceSelected -> edit(state) { it.copy(difficulty = intent.value) }

            EditRideIntent.DateFieldClicked ->
                if (state.form == null || state.isSaving) EditRideReduction(state)
                else EditRideReduction(state.copy(dialog = EditRideDialog.DATE))

            EditRideIntent.TimeFieldClicked ->
                if (state.form == null || state.isSaving) EditRideReduction(state)
                else EditRideReduction(state.copy(dialog = EditRideDialog.TIME))

            is EditRideIntent.DatePicked ->
                edit(state.copy(dialog = null)) { it.copy(date = intent.date) }

            is EditRideIntent.TimePicked ->
                edit(state.copy(dialog = null)) { it.copy(time = intent.time) }

            is EditRideIntent.DurationStepped -> edit(state) { form ->
                val base = form.durationMinutes ?: suggestedDuration(state.ride)
                val next = (base + intent.deltaMinutes)
                    .coerceIn(RideDraft.MIN_DURATION_MINUTES, RideDraft.MAX_DURATION_MINUTES)
                form.copy(durationMinutes = next)
            }

            is EditRideIntent.GroupSizeStepped -> edit(state) { form ->
                val current = form.maxParticipants ?: return@edit form
                form.copy(
                    maxParticipants = (current + intent.delta).coerceIn(
                        minGroup(state),
                        RideDraft.MAX_PARTICIPANTS
                    )
                )
            }

            is EditRideIntent.NoLimitToggled -> edit(state) { form ->
                if (intent.noLimit) form.copy(maxParticipants = null)
                else form.copy(
                    maxParticipants = (state.original?.maxParticipants
                        ?: RideDraft.DEFAULT_MAX_PARTICIPANTS)
                        .coerceIn(minGroup(state), RideDraft.MAX_PARTICIPANTS)
                )
            }

            is EditRideIntent.VisibilitySelected -> edit(state) { it.copy(visibility = intent.value) }
            is EditRideIntent.JoinPolicySelected -> edit(state) { it.copy(joinPolicy = intent.value) }
        }

    private fun reduceResult(state: EditRideState, result: EditRideResult): EditRideReduction =
        when (result) {
            is EditRideResult.RideLoaded -> {
                val ride = result.ride
                if (!ride.isOrganizer || ride.status != RideStatus.SCHEDULED) {
                    EditRideReduction(state, effects = listOf(EditRideEffect.NotEditable))
                } else {
                    val form = RideEditForm.from(ride)
                    EditRideReduction(
                        state.copy(
                            ride = ride,
                            original = form,
                            form = form,
                            loadError = null,
                            routeVehicle = ride.vehicleType,
                        )
                    )
                }
            }

            is EditRideResult.RideLoadFailed ->
                if (result.error.needsLogin()) EditRideReduction(
                    state,
                    effects = listOf(EditRideEffect.OpenLogin)
                )
                else EditRideReduction(state.copy(loadError = result.error))

            is EditRideResult.Validated ->
                if (!state.showIssues) EditRideReduction(state)
                else EditRideReduction(state.copy(issues = result.issues))

            is EditRideResult.SaveBlocked -> EditRideReduction(
                state.copy(isSaving = false, issues = result.issues, showIssues = true)
            )

            is EditRideResult.Saved -> EditRideReduction(
                state.copy(
                    isSaving = false,
                    ride = result.ride,
                    routeEdit = null,
                    changedOnServer = true
                ),
                effects = listOf(
                    EditRideEffect.Saved(
                        openChatId = result.ride.conversationId.takeIf { state.openChatAfterSave }
                    )
                ),
            )

            // The new route is published now; the form keeps its unsaved changes for a retry.
            is EditRideResult.RouteSavedOnly -> EditRideReduction(
                state.copy(
                    isSaving = false,
                    ride = result.ride,
                    routeEdit = null,
                    changedOnServer = true,
                ),
                effects = listOf(
                    if (result.error.needsLogin()) EditRideEffect.OpenLogin
                    else EditRideEffect.RouteSavedOnly(result.error)
                ),
            )

            is EditRideResult.Route -> state.routeEditor
                ?.let { embed(state, routeEditor.reduce(it, result.result)) }
                ?: EditRideReduction(state)

            is EditRideResult.PhotosUpdated -> EditRideReduction(
                state.copy(
                    ride = result.ride,
                    photoOp = null,
                    uploadProgress = null,
                    changedOnServer = true
                )
            )

            is EditRideResult.PhotoUploadProgress -> EditRideReduction(
                state.copy(uploadProgress = UploadProgress(result.done, result.total))
            )

            is EditRideResult.PhotosAdded -> EditRideReduction(
                state.copy(
                    ride = result.ride ?: state.ride,
                    photoOp = null,
                    uploadProgress = null,
                    changedOnServer = true,
                ),
                effects = if (result.failed > 0) listOf(EditRideEffect.PhotosFailed(result.failed)) else emptyList(),
            )

            is EditRideResult.PhotoOpFailed -> EditRideReduction(
                state.copy(photoOp = null, uploadProgress = null),
                effects = listOf(
                    if (result.error.needsLogin()) EditRideEffect.OpenLogin
                    else EditRideEffect.ShowError(result.error)
                ),
            )

            is EditRideResult.SaveFailed -> EditRideReduction(
                state.copy(isSaving = false),
                effects = listOf(
                    if (result.error.needsLogin()) EditRideEffect.OpenLogin
                    else EditRideEffect.ShowError(result.error)
                ),
            )
        }

    /** Applies a form change; once problems are on screen, re-checks them. */
    private inline fun edit(
        state: EditRideState,
        change: (RideEditForm) -> RideEditForm,
    ): EditRideReduction {
        val form = state.form ?: return EditRideReduction(state)
        val original = state.original ?: return EditRideReduction(state)
        if (state.isSaving) return EditRideReduction(state)
        val updated = change(form)
        if (updated == form) return EditRideReduction(state)
        return EditRideReduction(
            state.copy(form = updated),
            commands = if (state.showIssues) listOf(
                EditRideCommand.Validate(original, updated, state.participantCount)
            ) else emptyList(),
        )
    }

    private fun startSave(state: EditRideState): EditRideReduction {
        val original = state.original ?: return EditRideReduction(state)
        val form = state.form ?: return EditRideReduction(state)
        return EditRideReduction(
            state.copy(isSaving = true),
            commands = listOf(
                EditRideCommand.Save(
                    state.rideId,
                    original,
                    form,
                    state.participantCount,
                    state.routeEdit
                )
            ),
        )
    }

    /** Opens the route editor on the current route; [recheck] recomputes it for the form's vehicle. */
    private fun openRouteEditor(state: EditRideState, recheck: Boolean): EditRideReduction {
        val form = state.form ?: return EditRideReduction(state)
        if (state.isSaving || state.routeEditor != null) return EditRideReduction(state)
        val vehicle =
            form.vehicleType.takeIf { it != VehicleType.UNKNOWN } ?: VehicleType.MOTORCYCLE
        val current = state.currentRoute
        val editor = if (current != null) RouteEditorState.of(current, vehicle)
        else RouteEditorState(
            start = null,
            stops = emptyList(),
            end = null,
            route = null,
            vehicleType = vehicle
        )
        val vehicleChanged = state.routeVehicle != null && state.routeVehicle != vehicle
        return embed(state, routeEditor.open(editor, forceRecompute = recheck || vehicleChanged))
    }

    /** Closing the editor: ask first when its points changed. */
    private fun closeRouteEditor(state: EditRideState): EditRideReduction {
        val editor = state.routeEditor ?: return EditRideReduction(state)
        return if (editor.isChanged) EditRideReduction(state.copy(dialog = EditRideDialog.DISCARD_ROUTE))
        else EditRideReduction(state.copy(routeEditor = null))
    }

    /** Wraps the route editor's reduction into this screen's. */
    private fun embed(state: EditRideState, reduction: RouteEditorReduction): EditRideReduction =
        EditRideReduction(
            state.copy(routeEditor = reduction.state),
            commands = reduction.commands.map { EditRideCommand.Route(it) },
            effects = reduction.effects.map { EditRideEffect.Route(it) },
        )

    private fun minGroup(state: EditRideState): Int =
        maxOf(RideDraft.MIN_PARTICIPANTS, state.participantCount)

    private fun suggestedDuration(ride: RideDetails?): Int =
        ride?.route?.durationSeconds?.let(RideDraft::suggestedDurationMinutes)
            ?: DEFAULT_DURATION_MINUTES

    private fun RemoteError.needsLogin(): Boolean =
        this == RemoteError.LoginRequired || this == RemoteError.SessionExpired

    private companion object {
        const val DEFAULT_DURATION_MINUTES = 60
    }
}
