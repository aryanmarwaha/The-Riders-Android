package com.theriders.ui.pages.rideDetails.reducer

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.ChatChoice
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideStatus
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.createRide.contract.AdminChatsState
import com.theriders.ui.pages.rideDetails.contract.ChatSheetState
import com.theriders.ui.pages.rideDetails.contract.ConfirmKind
import com.theriders.ui.pages.rideDetails.contract.RideAction
import com.theriders.ui.pages.rideDetails.contract.RideDetailsAction
import com.theriders.ui.pages.rideDetails.contract.RideDetailsCommand
import com.theriders.ui.pages.rideDetails.contract.RideDetailsEffect
import com.theriders.ui.pages.rideDetails.contract.RideDetailsIntent
import com.theriders.ui.pages.rideDetails.contract.RideDetailsResult
import com.theriders.ui.pages.rideDetails.contract.RideDetailsState
import javax.inject.Inject

private typealias RideDetailsReduction = Reduction<RideDetailsState, RideDetailsCommand, RideDetailsEffect>

/**
 * Pure state machine of the ride details screen. Every action returns the ride as the backend now sees it, so the
 * reducer replaces [RideDetailsState.ride] instead of patching counts locally; the riders / requests lists are
 * reloaded after anything that changes them.
 */
class RideDetailsReducer @Inject constructor() :
    Reducer<RideDetailsState, RideDetailsAction, RideDetailsCommand, RideDetailsEffect> {

    override fun reduce(state: RideDetailsState, action: RideDetailsAction): RideDetailsReduction =
        when (action) {
            is RideDetailsIntent -> reduceIntent(state, action)
            is RideDetailsResult -> reduceResult(state, action)
        }

    private fun reduceIntent(
        state: RideDetailsState,
        intent: RideDetailsIntent
    ): RideDetailsReduction {
        val ride = state.ride
        return when (intent) {
            is RideDetailsIntent.Opened ->
                if (state.rideId == intent.rideId) RideDetailsReduction(state)
                else RideDetailsReduction(
                    RideDetailsState(
                        rideId = intent.rideId,
                        isGuest = state.isGuest,
                        now = state.now
                    ),
                    commands = listOf(RideDetailsCommand.LoadRide(intent.rideId)),
                )

            RideDetailsIntent.Retry -> RideDetailsReduction(
                state.copy(loadError = null),
                commands = listOf(RideDetailsCommand.LoadRide(state.rideId)),
            )

            RideDetailsIntent.Refresh ->
                if (state.isRefreshing || ride == null) RideDetailsReduction(state)
                else RideDetailsReduction(
                    state.copy(isRefreshing = true),
                    commands = listOf(RideDetailsCommand.LoadRide(state.rideId))
                )

            RideDetailsIntent.BackClicked ->
                if (state.confirm != null) RideDetailsReduction(state.copy(confirm = null))
                else if (state.chatSheet != null) RideDetailsReduction(state.copy(chatSheet = null))
                else RideDetailsReduction(state, effects = listOf(RideDetailsEffect.Close))

            RideDetailsIntent.RidersExpandToggled -> RideDetailsReduction(state.copy(ridersExpanded = !state.ridersExpanded))

            RideDetailsIntent.ShareClicked ->
                RideDetailsReduction(
                    state,
                    effects = listOfNotNull(ride?.let { RideDetailsEffect.Share(it) })
                )

            RideDetailsIntent.OpenMapsClicked ->
                RideDetailsReduction(
                    state,
                    effects = listOfNotNull(ride?.takeIf { it.route != null }
                        ?.let { RideDetailsEffect.OpenMaps(it) })
                )

            // Profiles need login.
            is RideDetailsIntent.RiderClicked -> RideDetailsReduction(
                state,
                effects = listOf(
                    if (state.isGuest) RideDetailsEffect.OpenLogin else RideDetailsEffect.OpenRider(
                        intent.userId
                    )
                ),
            )

            RideDetailsIntent.OpenChatClicked -> RideDetailsReduction(
                state,
                effects = listOfNotNull(state.ride?.conversationId?.let(RideDetailsEffect::OpenChat))
            )

            RideDetailsIntent.EditClicked -> RideDetailsReduction(
                state,
                effects = listOfNotNull(
                    ride?.takeIf { it.isOrganizer && it.status == RideStatus.SCHEDULED }
                        ?.let { RideDetailsEffect.OpenEdit(it.id) }
                ),
            )

            // Saved on the edit screen: reload quietly (the pull-to-refresh spinner shows meanwhile).
            RideDetailsIntent.RideEdited ->
                if (ride == null) RideDetailsReduction(state)
                else RideDetailsReduction(
                    state.copy(isRefreshing = true),
                    commands = listOf(RideDetailsCommand.LoadRide(state.rideId))
                )

            RideDetailsIntent.AddChatClicked ->
                if (!state.canAddChat || state.chatSheet != null) RideDetailsReduction(state)
                else RideDetailsReduction(state.copy(chatSheet = ChatSheetState()))

            RideDetailsIntent.CreateChatOptionClicked -> updateSheet(state) {
                if (it.isSaving) it else it.copy(choice = ChatChoice.CreateNew, attachOpen = false)
            }

            RideDetailsIntent.AttachChatOptionClicked -> {
                val sheet = state.chatSheet
                if (sheet == null || sheet.isSaving || sheet.attachOpen) RideDetailsReduction(state)
                else {
                    val load = sheet.chats !is AdminChatsState.Loaded
                    RideDetailsReduction(
                        state.copy(
                            chatSheet = sheet.copy(
                                choice = null,
                                attachOpen = true,
                                chats = if (load) AdminChatsState.Loading else sheet.chats,
                            )
                        ),
                        commands = if (load) listOf(RideDetailsCommand.LoadAdminChats) else emptyList(),
                    )
                }
            }

            is RideDetailsIntent.AdminChatPicked -> updateSheet(state) {
                if (it.isSaving) it else it.copy(
                    choice = ChatChoice.Attach(
                        intent.chat.id,
                        intent.chat.title
                    )
                )
            }

            RideDetailsIntent.RetryAdminChatsClicked -> {
                val sheet = state.chatSheet
                if (sheet == null || sheet.chats is AdminChatsState.Loading) RideDetailsReduction(
                    state
                )
                else RideDetailsReduction(
                    state.copy(chatSheet = sheet.copy(chats = AdminChatsState.Loading)),
                    commands = listOf(RideDetailsCommand.LoadAdminChats),
                )
            }

            RideDetailsIntent.ChatLinkConfirmed -> {
                val sheet = state.chatSheet
                val choice = sheet?.choice
                if (sheet == null || choice == null || sheet.isSaving || ride == null) RideDetailsReduction(
                    state
                )
                else RideDetailsReduction(
                    state.copy(chatSheet = sheet.copy(isSaving = true)),
                    commands = listOf(RideDetailsCommand.SetChat(ride.id, choice)),
                )
            }

            // Closing while saving is allowed; the result still lands (and toasts).
            RideDetailsIntent.ChatSheetDismissed -> RideDetailsReduction(state.copy(chatSheet = null))

            RideDetailsIntent.BookmarkClicked -> when {
                ride == null || state.isBookmarkPending -> RideDetailsReduction(state)
                state.isGuest -> RideDetailsReduction(
                    state,
                    effects = listOf(RideDetailsEffect.OpenLogin)
                )

                else -> RideDetailsReduction(
                    state.copy(
                        ride = ride.copy(isBookmarked = !ride.isBookmarked),
                        isBookmarkPending = true
                    ),
                    commands = listOf(RideDetailsCommand.SetBookmark(ride.id, !ride.isBookmarked)),
                )
            }

            RideDetailsIntent.JoinClicked ->
                if (state.isGuest) RideDetailsReduction(
                    state,
                    effects = listOf(RideDetailsEffect.OpenLogin)
                )
                else run(state, RideAction.JOIN)

            RideDetailsIntent.StartClicked -> run(state, RideAction.START)
            RideDetailsIntent.CompleteClicked -> run(state, RideAction.COMPLETE)
            RideDetailsIntent.LeaveClicked -> RideDetailsReduction(state.copy(confirm = ConfirmKind.LEAVE_RIDE))
            RideDetailsIntent.CancelRequestClicked -> RideDetailsReduction(state.copy(confirm = ConfirmKind.CANCEL_REQUEST))
            RideDetailsIntent.CancelRideClicked -> RideDetailsReduction(state.copy(confirm = ConfirmKind.CANCEL_RIDE))
            RideDetailsIntent.ConfirmDismissed -> RideDetailsReduction(state.copy(confirm = null))
            RideDetailsIntent.ConfirmAccepted -> when (state.confirm) {
                ConfirmKind.CANCEL_RIDE -> run(state.copy(confirm = null), RideAction.CANCEL)
                ConfirmKind.LEAVE_RIDE, ConfirmKind.CANCEL_REQUEST -> run(
                    state.copy(confirm = null),
                    RideAction.LEAVE
                )

                null -> RideDetailsReduction(state)
            }

            is RideDetailsIntent.ApproveClicked -> answer(state, intent.userId, approve = true)
            is RideDetailsIntent.RejectClicked -> answer(state, intent.userId, approve = false)
        }
    }

    private fun reduceResult(
        state: RideDetailsState,
        result: RideDetailsResult
    ): RideDetailsReduction {
        return when (result) {
            is RideDetailsResult.SessionChanged -> {
                val changed = state.isGuest != result.isGuest
                val updated = state.copy(isGuest = result.isGuest)
                // Viewer fields (my participation, bookmark, chat id) depend on who is looking: reload.
                if (changed && state.ride != null) {
                    RideDetailsReduction(
                        updated.copy(isRefreshing = true),
                        commands = listOf(RideDetailsCommand.LoadRide(state.rideId))
                    )
                } else {
                    RideDetailsReduction(updated)
                }
            }

            is RideDetailsResult.Ticked -> RideDetailsReduction(state.copy(now = result.now))

            is RideDetailsResult.RideLoaded -> RideDetailsReduction(
                state.copy(ride = result.ride, loadError = null, isRefreshing = false),
                commands = listsFor(state.copy(ride = result.ride)),
            )

            is RideDetailsResult.RideLoadFailed ->
                if (state.ride == null) RideDetailsReduction(
                    state.copy(
                        loadError = result.error,
                        isRefreshing = false
                    )
                )
                else RideDetailsReduction(
                    state.copy(isRefreshing = false),
                    effects = listOf(RideDetailsEffect.ShowError(result.error))
                )

            is RideDetailsResult.RidersLoaded -> RideDetailsReduction(state.copy(riders = result.riders))
            is RideDetailsResult.RequestsLoaded -> RideDetailsReduction(state.copy(requests = result.requests))

            is RideDetailsResult.ActionSucceeded -> {
                val updated = state.copy(ride = result.ride, pendingAction = null)
                RideDetailsReduction(
                    updated,
                    commands = listsFor(updated),
                    effects = listOf(
                        RideDetailsEffect.ActionDone(
                            result.action,
                            result.ride,
                            state.ride?.myStatus
                        )
                    ),
                )
            }

            is RideDetailsResult.ActionFailed -> RideDetailsReduction(
                state.copy(pendingAction = null),
                effects = listOf(errorEffect(result.error)),
            )

            RideDetailsResult.BookmarkSaved -> RideDetailsReduction(state.copy(isBookmarkPending = false))
            is RideDetailsResult.BookmarkFailed -> RideDetailsReduction(
                state.copy(
                    ride = state.ride?.copy(isBookmarked = result.previous),
                    isBookmarkPending = false
                ),
                effects = listOf(errorEffect(result.error)),
            )

            is RideDetailsResult.RequestAnswered -> {
                val updated = state.copy(
                    requests = state.requests.filterNot { it.userId == result.userId },
                    respondingTo = state.respondingTo - result.userId,
                )
                // Approving changes the rider count and spots: reload the ride (which reloads the lists).
                if (result.approved) {
                    RideDetailsReduction(
                        updated.copy(isRefreshing = true),
                        commands = listOf(RideDetailsCommand.LoadRide(state.rideId))
                    )
                } else {
                    RideDetailsReduction(updated)
                }
            }

            is RideDetailsResult.RequestAnswerFailed -> RideDetailsReduction(
                state.copy(respondingTo = state.respondingTo - result.userId),
                effects = listOf(errorEffect(result.error)),
            )

            is RideDetailsResult.AdminChatsLoaded -> updateSheet(state) {
                it.copy(chats = AdminChatsState.Loaded(result.chats))
            }

            is RideDetailsResult.AdminChatsFailed -> updateSheet(state) {
                it.copy(chats = AdminChatsState.Failed(result.error))
            }

            is RideDetailsResult.ChatLinked -> {
                val updated = state.copy(ride = result.ride, chatSheet = null)
                RideDetailsReduction(
                    updated,
                    commands = listsFor(updated),
                    effects = listOf(RideDetailsEffect.ChatLinked),
                )
            }

            is RideDetailsResult.ChatLinkFailed -> RideDetailsReduction(
                state.copy(chatSheet = state.chatSheet?.copy(isSaving = false)),
                effects = listOf(errorEffect(result.error)),
            )
        }
    }

    /** Changes the open chat sheet; ignored when it's closed. */
    private inline fun updateSheet(
        state: RideDetailsState,
        change: (ChatSheetState) -> ChatSheetState,
    ): RideDetailsReduction {
        val sheet = state.chatSheet ?: return RideDetailsReduction(state)
        return RideDetailsReduction(state.copy(chatSheet = change(sheet)))
    }

    private fun run(state: RideDetailsState, action: RideAction): RideDetailsReduction {
        if (state.ride == null || state.pendingAction != null) return RideDetailsReduction(state)
        return RideDetailsReduction(
            state.copy(pendingAction = action),
            commands = listOf(RideDetailsCommand.RunAction(state.rideId, action)),
        )
    }

    private fun answer(
        state: RideDetailsState,
        userId: String,
        approve: Boolean
    ): RideDetailsReduction {
        if (userId in state.respondingTo) return RideDetailsReduction(state)
        return RideDetailsReduction(
            state.copy(respondingTo = state.respondingTo + userId),
            commands = listOf(RideDetailsCommand.AnswerRequest(state.rideId, userId, approve)),
        )
    }

    /** Riders for logged-in viewers; pending requests for the organizer of a ride that still takes riders. */
    private fun listsFor(state: RideDetailsState): List<RideDetailsCommand> {
        val ride: RideDetails = state.ride ?: return emptyList()
        if (state.isGuest) return emptyList()
        return buildList {
            add(RideDetailsCommand.LoadRiders(ride.id))
            if (ride.isOrganizer && (ride.status == RideStatus.SCHEDULED || ride.status == RideStatus.ONGOING)) {
                add(RideDetailsCommand.LoadRequests(ride.id))
            }
        }
    }

    private fun errorEffect(error: RemoteError): RideDetailsEffect =
        if (error == RemoteError.LoginRequired || error == RemoteError.SessionExpired) RideDetailsEffect.OpenLogin
        else RideDetailsEffect.ShowError(error)

    companion object {
        /** What the rider's main button does right now. */
        fun riderState(ride: RideDetails, isGuest: Boolean): RiderButtonState = when {
            ride.status == RideStatus.CANCELLED -> RiderButtonState.CANCELLED
            ride.status == RideStatus.COMPLETED -> RiderButtonState.COMPLETED
            ride.myStatus == ParticipationStatus.JOINED -> RiderButtonState.JOINED
            ride.myStatus == ParticipationStatus.PENDING -> RiderButtonState.PENDING
            ride.myStatus == ParticipationStatus.REMOVED -> RiderButtonState.REMOVED
            isGuest -> RiderButtonState.GUEST
            ride.isFull -> RiderButtonState.FULL
            ride.joinPolicy == JoinPolicy.APPROVAL_REQUIRED -> RiderButtonState.CAN_REQUEST
            else -> RiderButtonState.CAN_JOIN
        }
    }
}

/** The rider's bottom bar, matching the design's six states (+ ride over / removed). */
enum class RiderButtonState { CAN_JOIN, CAN_REQUEST, PENDING, JOINED, FULL, GUEST, REMOVED, CANCELLED, COMPLETED }
