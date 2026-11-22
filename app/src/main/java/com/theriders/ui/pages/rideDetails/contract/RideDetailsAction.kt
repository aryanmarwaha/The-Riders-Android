package com.theriders.ui.pages.rideDetails.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.AdminConversation
import com.theriders.domain.model.ride.Participant
import com.theriders.domain.model.ride.RideDetails
import java.time.Instant

sealed interface RideDetailsAction

sealed interface RideDetailsIntent : RideDetailsAction {
    data class Opened(val rideId: String) : RideDetailsIntent
    data object Retry : RideDetailsIntent
    data object Refresh : RideDetailsIntent
    data object BackClicked : RideDetailsIntent
    data object ShareClicked : RideDetailsIntent
    data object BookmarkClicked : RideDetailsIntent
    data object OpenMapsClicked : RideDetailsIntent
    data object OpenChatClicked : RideDetailsIntent
    data object RidersExpandToggled : RideDetailsIntent

    /** Organizer row or a rider in the list: open their public profile. */
    data class RiderClicked(val userId: String) : RideDetailsIntent

    // Rider
    data object JoinClicked : RideDetailsIntent
    data object LeaveClicked : RideDetailsIntent
    data object CancelRequestClicked : RideDetailsIntent

    // Organizer
    data object StartClicked : RideDetailsIntent
    data object CompleteClicked : RideDetailsIntent
    data object CancelRideClicked : RideDetailsIntent
    data object EditClicked : RideDetailsIntent
    data class ApproveClicked(val userId: String) : RideDetailsIntent
    data class RejectClicked(val userId: String) : RideDetailsIntent

    /** Organizer, ride without a chat: open the "Add a crew chat" sheet. */
    data object AddChatClicked : RideDetailsIntent
    data object CreateChatOptionClicked : RideDetailsIntent
    data object AttachChatOptionClicked : RideDetailsIntent
    data class AdminChatPicked(val chat: AdminConversation) : RideDetailsIntent
    data object RetryAdminChatsClicked : RideDetailsIntent
    data object ChatLinkConfirmed : RideDetailsIntent
    data object ChatSheetDismissed : RideDetailsIntent

    /** Back from the edit screen after saving. */
    data object RideEdited : RideDetailsIntent

    // Confirm sheet
    data object ConfirmAccepted : RideDetailsIntent
    data object ConfirmDismissed : RideDetailsIntent
}

sealed interface RideDetailsResult : RideDetailsAction {
    data class SessionChanged(val isGuest: Boolean) : RideDetailsResult
    data class Ticked(val now: Instant) : RideDetailsResult
    data class RideLoaded(val ride: RideDetails) : RideDetailsResult
    data class RideLoadFailed(val error: RemoteError) : RideDetailsResult
    data class RidersLoaded(val riders: List<Participant>) : RideDetailsResult
    data class RequestsLoaded(val requests: List<Participant>) : RideDetailsResult
    data class ActionSucceeded(val action: RideAction, val ride: RideDetails) : RideDetailsResult
    data class ActionFailed(val action: RideAction, val error: RemoteError) : RideDetailsResult
    data object BookmarkSaved : RideDetailsResult
    data class BookmarkFailed(val previous: Boolean, val error: RemoteError) : RideDetailsResult
    data class RequestAnswered(val userId: String, val approved: Boolean) : RideDetailsResult
    data class RequestAnswerFailed(val userId: String, val error: RemoteError) : RideDetailsResult
    data class AdminChatsLoaded(val chats: List<AdminConversation>) : RideDetailsResult
    data class AdminChatsFailed(val error: RemoteError) : RideDetailsResult
    data class ChatLinked(val ride: RideDetails) : RideDetailsResult
    data class ChatLinkFailed(val error: RemoteError) : RideDetailsResult
}
