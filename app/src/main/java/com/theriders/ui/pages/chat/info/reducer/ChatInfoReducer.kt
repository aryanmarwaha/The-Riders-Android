package com.theriders.ui.pages.chat.info.reducer

import com.theriders.domain.chat.usecase.MemberAction
import com.theriders.domain.chat.usecase.UpdateChatUseCase
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.chat.info.contract.ChatInfoAction
import com.theriders.ui.pages.chat.info.contract.ChatInfoCommand
import com.theriders.ui.pages.chat.info.contract.ChatInfoEffect
import com.theriders.ui.pages.chat.info.contract.ChatInfoIntent
import com.theriders.ui.pages.chat.info.contract.ChatInfoResult
import com.theriders.ui.pages.chat.info.contract.ChatInfoState
import com.theriders.ui.pages.chat.info.contract.EditState
import com.theriders.ui.pages.chat.info.contract.InfoConfirm
import javax.inject.Inject

private typealias InfoReduction = Reduction<ChatInfoState, ChatInfoCommand, ChatInfoEffect>

class ChatInfoReducer @Inject constructor() :
    Reducer<ChatInfoState, ChatInfoAction, ChatInfoCommand, ChatInfoEffect> {

    override fun reduce(state: ChatInfoState, action: ChatInfoAction): InfoReduction {
        val id = state.conversationId
        return when (action) {
            is ChatInfoIntent.Opened -> InfoReduction(
                state.copy(conversationId = action.conversationId),
                commands = listOf(ChatInfoCommand.Refresh(action.conversationId)),
            )

            ChatInfoIntent.BackClicked, ChatInfoIntent.PinnedClicked -> InfoReduction(
                state,
                effects = listOf(ChatInfoEffect.Close)
            )

            ChatInfoIntent.SeeAllToggled -> InfoReduction(state.copy(showAllMembers = !state.showAllMembers))
            is ChatInfoIntent.MuteToggled ->
                if (state.conversation == null || state.isBusy) InfoReduction(state)
                else InfoReduction(
                    state.copy(isBusy = true),
                    commands = listOf(ChatInfoCommand.SetMuted(state.conversationId, action.muted)),
                )

            is ChatInfoIntent.MemberClicked ->
                if (action.userId == state.viewerId) InfoReduction(state)
                else InfoReduction(state, effects = listOf(ChatInfoEffect.OpenRider(action.userId)))

            is ChatInfoIntent.RideClicked -> InfoReduction(
                state,
                effects = listOf(ChatInfoEffect.OpenRide(action.rideId))
            )

            ChatInfoIntent.AddMembersClicked ->
                if (!state.isAdmin || !state.canWrite) InfoReduction(state)
                else InfoReduction(state, effects = listOf(ChatInfoEffect.OpenAddMembers(id)))

            // ---------------------------------------------------------------- edit
            ChatInfoIntent.EditClicked -> {
                val conversation = state.conversation
                if (conversation == null || !state.isAdmin || !state.canWrite) InfoReduction(state)
                else InfoReduction(
                    state.copy(
                        edit = EditState(
                            conversation.title,
                            conversation.description.orEmpty()
                        )
                    )
                )
            }

            is ChatInfoIntent.EditTitleChanged -> editing(state) {
                it.copy(
                    title = action.title.take(
                        UpdateChatUseCase.MAX_TITLE
                    )
                )
            }

            is ChatInfoIntent.EditDescriptionChanged ->
                editing(state) { it.copy(description = action.description.take(UpdateChatUseCase.MAX_DESCRIPTION)) }

            is ChatInfoIntent.EditPicturePicked -> editing(state) {
                it.copy(
                    pictureUri = action.uri,
                    removePicture = false
                )
            }

            ChatInfoIntent.EditPictureRemoved -> editing(state) {
                it.copy(
                    pictureUri = null,
                    removePicture = true
                )
            }

            ChatInfoIntent.EditDismissed -> InfoReduction(state.copy(edit = null))
            ChatInfoIntent.EditSaveClicked -> {
                val edit = state.edit
                if (edit == null || edit.isSaving || edit.title.isBlank()) InfoReduction(state)
                else InfoReduction(
                    state.copy(edit = edit.copy(isSaving = true)),
                    commands = listOf(ChatInfoCommand.Save(id, edit)),
                )
            }

            // ---------------------------------------------------------------- members
            is ChatInfoIntent.MemberMenuClicked -> InfoReduction(state.copy(memberMenu = action.userId))
            ChatInfoIntent.MemberMenuDismissed -> InfoReduction(state.copy(memberMenu = null))
            is ChatInfoIntent.MemberActionChosen -> {
                val userId = state.memberMenu ?: return InfoReduction(state)
                when (action.action) {
                    // Destructive or irreversible: confirm first.
                    MemberAction.REMOVE, MemberAction.TRANSFER_OWNERSHIP ->
                        InfoReduction(
                            state.copy(
                                memberMenu = null,
                                confirm = InfoConfirm.Member(userId, action.action)
                            )
                        )

                    else -> InfoReduction(
                        state.copy(memberMenu = null, isBusy = true),
                        commands = listOf(ChatInfoCommand.ManageMember(id, userId, action.action)),
                    )
                }
            }

            ChatInfoIntent.LeaveClicked -> InfoReduction(state.copy(confirm = InfoConfirm.Leave))
            ChatInfoIntent.ArchiveClicked -> if (!state.isOwner) InfoReduction(state) else InfoReduction(
                state.copy(confirm = InfoConfirm.Archive)
            )

            ChatInfoIntent.ConfirmDismissed -> InfoReduction(state.copy(confirm = null))
            ChatInfoIntent.ConfirmAccepted -> {
                val command = when (val confirm = state.confirm) {
                    InfoConfirm.Leave -> ChatInfoCommand.Leave(id)
                    InfoConfirm.Archive -> ChatInfoCommand.Archive(id)
                    is InfoConfirm.Member -> ChatInfoCommand.ManageMember(
                        id,
                        confirm.userId,
                        confirm.action
                    )

                    null -> null
                }
                InfoReduction(
                    state.copy(confirm = null, isBusy = command != null),
                    commands = listOfNotNull(command)
                )
            }

            // ---------------------------------------------------------------- results
            is ChatInfoResult.ConversationChanged -> InfoReduction(state.copy(conversation = action.conversation))
            is ChatInfoResult.MembersChanged -> InfoReduction(state.copy(members = action.members))
            is ChatInfoResult.ViewerChanged -> InfoReduction(state.copy(viewerId = action.userId))
            is ChatInfoResult.RidesLoaded -> InfoReduction(state.copy(rides = action.rides))
            is ChatInfoResult.EditSaved -> if (action.error == null) {
                InfoReduction(state.copy(edit = null), effects = listOf(ChatInfoEffect.Saved))
            } else {
                InfoReduction(
                    state.copy(edit = state.edit?.copy(isSaving = false)),
                    effects = listOf(ChatInfoEffect.ShowError(action.error))
                )
            }

            // The new value arrives through the observed conversation (cache).
            is ChatInfoResult.MuteDone -> InfoReduction(
                state.copy(isBusy = false),
                effects = listOfNotNull(action.error?.let(ChatInfoEffect::ShowError)),
            )

            is ChatInfoResult.MemberActionDone -> InfoReduction(
                state.copy(isBusy = false),
                effects = listOfNotNull(action.error?.let(ChatInfoEffect::ShowError)),
            )

            is ChatInfoResult.LeftOrArchived -> when {
                action.error != null -> InfoReduction(
                    state.copy(isBusy = false),
                    effects = listOf(ChatInfoEffect.ShowError(action.error))
                )

                action.left -> InfoReduction(
                    state.copy(isBusy = false),
                    effects = listOf(ChatInfoEffect.LeftChat)
                )

                else -> InfoReduction(state.copy(isBusy = false))
            }
        }
    }

    private inline fun editing(
        state: ChatInfoState,
        change: (EditState) -> EditState
    ): InfoReduction =
        InfoReduction(state.copy(edit = state.edit?.let(change)))
}
