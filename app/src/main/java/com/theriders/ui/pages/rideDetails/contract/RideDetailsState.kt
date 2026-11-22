package com.theriders.ui.pages.rideDetails.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.ChatChoice
import com.theriders.domain.model.ride.Participant
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideStatus
import com.theriders.ui.pages.createRide.contract.AdminChatsState
import java.time.Instant

/**
 * One ride's detail screen. [ride] stays on screen while refreshing or while an action runs.
 *
 * @param now drives the "Start ride" window; ticked every minute by the ViewModel.
 * @param riders JOINED riders (logged-in viewers only; guests see [RideDetails.ridersPreview]).
 * @param requests pending join requests (organizer only).
 */
data class RideDetailsState(
    val rideId: String = "",
    val ride: RideDetails? = null,
    val loadError: RemoteError? = null,
    val isRefreshing: Boolean = false,
    val isGuest: Boolean = true,
    val now: Instant = Instant.EPOCH,
    val pendingAction: RideAction? = null,
    val isBookmarkPending: Boolean = false,
    val riders: List<Participant> = emptyList(),
    val ridersExpanded: Boolean = false,
    val requests: List<Participant> = emptyList(),
    val respondingTo: Set<String> = emptySet(),
    val confirm: ConfirmKind? = null,
    /** The organizer's "Add a crew chat" sheet; null = closed. */
    val chatSheet: ChatSheetState? = null,
) {
    val isLoading: Boolean get() = ride == null && loadError == null

    /** The organizer can still give a chat-less ride a crew chat (backend: SCHEDULED or ONGOING). */
    val canAddChat: Boolean
        get() = ride != null && ride.isOrganizer && ride.conversationId == null &&
                (ride.status == RideStatus.SCHEDULED || ride.status == RideStatus.ONGOING)
}

/**
 * @param choice [ChatChoice.CreateNew] or [ChatChoice.Attach]; null while "Use one of my chats" is open but no chat
 * is picked yet.
 * @param attachOpen "Use one of my chats" is selected (its list is shown).
 */
data class ChatSheetState(
    val choice: ChatChoice? = ChatChoice.CreateNew,
    val attachOpen: Boolean = false,
    val chats: AdminChatsState = AdminChatsState.Idle,
    val isSaving: Boolean = false,
) {
    val canConfirm: Boolean get() = choice != null && !isSaving
}

/** Buttons that call the backend and show a spinner while running. */
enum class RideAction { JOIN, LEAVE, START, COMPLETE, CANCEL }

/** Destructive actions confirmed in a bottom sheet first. */
enum class ConfirmKind { CANCEL_RIDE, LEAVE_RIDE, CANCEL_REQUEST }
