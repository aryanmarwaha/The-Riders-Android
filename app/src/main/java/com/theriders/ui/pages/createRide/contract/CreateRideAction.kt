package com.theriders.ui.pages.createRide.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.AdminConversation
import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.CreateRideStep
import com.theriders.domain.model.createride.DraftIssue
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.PlaceSuggestion
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideDraftSummary
import com.theriders.domain.model.createride.RideVisibility
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.Rider
import com.theriders.domain.model.ride.VehicleType
import com.theriders.domain.usecase.createride.ImportedPhotos
import java.time.LocalDate
import java.time.LocalTime

sealed interface CreateRideAction

/** From the UI. */
sealed interface CreateRideIntent : CreateRideAction {
    /** Screen opened; [draftId] resumes that saved draft, null starts fresh (offering saved drafts if any). */
    data class Opened(val draftId: String?) : CreateRideIntent

    // Draft picker
    data class ResumeDraftClicked(val id: String) : CreateRideIntent
    data class DeleteSavedDraftClicked(val id: String) : CreateRideIntent
    data object StartFreshClicked : CreateRideIntent

    // Navigation
    data object ContinueClicked : CreateRideIntent
    data object BackClicked : CreateRideIntent
    data class EditStepClicked(val step: CreateRideStep) : CreateRideIntent
    data object PublishClicked : CreateRideIntent
    data object DiscardDraftConfirmed : CreateRideIntent
    data object KeepDraftConfirmed : CreateRideIntent
    data object LeaveWhileUploadingConfirmed : CreateRideIntent
    data object DialogDismissed : CreateRideIntent

    // Route
    data class SearchOpened(val slot: WaypointSlot) : CreateRideIntent
    data class SearchQueryChanged(val query: String) : CreateRideIntent
    data class SuggestionPicked(val suggestion: PlaceSuggestion) : CreateRideIntent
    data object UseCurrentLocationClicked : CreateRideIntent
    data class LocationPermissionResult(val granted: Boolean) : CreateRideIntent
    data object SearchClosed : CreateRideIntent
    data class MapLongPressed(val point: GeoPoint) : CreateRideIntent
    data class RemoveStopClicked(val index: Int) : CreateRideIntent
    data object RetryRouteClicked : CreateRideIntent

    // Details
    data object AddPhotosClicked : CreateRideIntent
    data class PhotosPicked(val uris: List<String>) : CreateRideIntent
    data class RemovePhotoClicked(val index: Int) : CreateRideIntent
    data class MakeCoverClicked(val index: Int) : CreateRideIntent
    data class TitleChanged(val value: String) : CreateRideIntent
    data class DescriptionChanged(val value: String) : CreateRideIntent
    data class VehicleSelected(val value: VehicleType) : CreateRideIntent
    data class PaceSelected(val value: RideDifficulty) : CreateRideIntent

    // Schedule
    data object DateFieldClicked : CreateRideIntent
    data object TimeFieldClicked : CreateRideIntent
    data class DatePicked(val date: LocalDate) : CreateRideIntent
    data class TimePicked(val time: LocalTime) : CreateRideIntent
    data class DurationStepped(val deltaMinutes: Int) : CreateRideIntent
    data class GroupSizeStepped(val delta: Int) : CreateRideIntent
    data class NoLimitToggled(val noLimit: Boolean) : CreateRideIntent
    data class VisibilitySelected(val value: RideVisibility) : CreateRideIntent
    data class JoinPolicySelected(val value: JoinPolicy) : CreateRideIntent

    // Chat
    data class ChatOptionSelected(val option: ChatOption) : CreateRideIntent
    data class AdminChatPicked(val chat: AdminConversation) : CreateRideIntent
    data object RetryAdminChatsClicked : CreateRideIntent

    // Published
    data object RetryFailedUploadsClicked : CreateRideIntent
    data object BackToHomeClicked : CreateRideIntent
    data object ShareClicked : CreateRideIntent

    /** Opens the new ride's details screen (only offered once photo uploads are done). */
    data object ViewRideClicked : CreateRideIntent
}

/** Outcomes of [CreateRideCommand]s. */
sealed interface CreateRideResult : CreateRideAction {
    data class InitialDraftReady(
        val draft: RideDraft,
        val savedDrafts: List<RideDraftSummary>,
        /** The logged-in user, for the Review card preview; null for guests. */
        val organizer: Rider?,
    ) : CreateRideResult

    data class SavedDraftLoaded(val draft: RideDraft?) : CreateRideResult
    data class StepValidated(val step: CreateRideStep, val issues: List<DraftIssue>) :
        CreateRideResult

    data class DraftValidated(val issues: List<DraftIssue>) : CreateRideResult

    data class SuggestionsLoaded(val query: String, val suggestions: List<PlaceSuggestion>) :
        CreateRideResult

    data class SuggestionsFailed(val query: String, val error: CreateRideError) : CreateRideResult
    data class PlaceResolved(val slot: WaypointSlot, val place: Place) : CreateRideResult
    data class PlaceFailed(val error: CreateRideError) : CreateRideResult
    data class RouteComputed(val key: String, val route: ComputedRoute) : CreateRideResult
    data class RouteFailed(val key: String, val error: CreateRideError) : CreateRideResult

    data class PhotosImported(val result: ImportedPhotos) : CreateRideResult
    data class AdminChatsLoaded(val chats: List<AdminConversation>) : CreateRideResult
    data class AdminChatsFailed(val error: RemoteError) : CreateRideResult

    data class RideCreated(val rideId: String) : CreateRideResult
    data class CreateFailed(val error: RemoteError) : CreateRideResult
    data class UploadStarted(val index: Int) : CreateRideResult
    data class UploadFinished(val index: Int, val success: Boolean) : CreateRideResult
}
