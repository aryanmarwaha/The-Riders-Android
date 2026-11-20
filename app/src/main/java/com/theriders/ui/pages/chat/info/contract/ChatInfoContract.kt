package com.theriders.ui.pages.chat.info.contract

import com.theriders.domain.chat.model.ChatMember
import com.theriders.domain.chat.model.Conversation
import com.theriders.domain.chat.usecase.MemberAction
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.ride.RideSummary

data class ChatInfoState(
    val conversationId: String = "",
    val conversation: Conversation? = null,
    val members: List<ChatMember> = emptyList(),
    val viewerId: String? = null,
    val rides: List<RideSummary> = emptyList(),
    val showAllMembers: Boolean = false,
    val edit: EditState? = null,
    val memberMenu: String? = null,
    val confirm: InfoConfirm? = null,
    val isBusy: Boolean = false,
) {
    val isAdmin: Boolean get() = conversation?.myRole?.isAdmin == true
    val isOwner: Boolean get() = conversation?.myRole == com.theriders.domain.chat.model.ChatRole.OWNER
    val canWrite: Boolean get() = conversation != null && !conversation.isArchived && conversation.myRole != null

    fun member(userId: String?): ChatMember? = members.firstOrNull { it.userId == userId }

    companion object {
        const val COLLAPSED_MEMBERS = 5
    }
}

/** The edit sheet's draft. [pictureUri] is a newly picked logo. */
data class EditState(
    val title: String,
    val description: String,
    val pictureUri: String? = null,
    val removePicture: Boolean = false,
    val isSaving: Boolean = false,
)

sealed interface InfoConfirm {
    data object Leave : InfoConfirm
    data object Archive : InfoConfirm
    data class Member(val userId: String, val action: MemberAction) : InfoConfirm
}

sealed interface ChatInfoAction

sealed interface ChatInfoIntent : ChatInfoAction {
    data class Opened(val conversationId: String) : ChatInfoIntent
    data object BackClicked : ChatInfoIntent
    data object SeeAllToggled : ChatInfoIntent
    data class RideClicked(val rideId: String) : ChatInfoIntent
    data object PinnedClicked : ChatInfoIntent
    data object AddMembersClicked : ChatInfoIntent
    data class MuteToggled(val muted: Boolean) : ChatInfoIntent

    /** Tap on a member row: open their profile. */
    data class MemberClicked(val userId: String) : ChatInfoIntent

    data object EditClicked : ChatInfoIntent
    data class EditTitleChanged(val title: String) : ChatInfoIntent
    data class EditDescriptionChanged(val description: String) : ChatInfoIntent
    data class EditPicturePicked(val uri: String) : ChatInfoIntent
    data object EditPictureRemoved : ChatInfoIntent
    data object EditSaveClicked : ChatInfoIntent
    data object EditDismissed : ChatInfoIntent

    data class MemberMenuClicked(val userId: String) : ChatInfoIntent
    data class MemberActionChosen(val action: MemberAction) : ChatInfoIntent
    data object MemberMenuDismissed : ChatInfoIntent

    data object LeaveClicked : ChatInfoIntent
    data object ArchiveClicked : ChatInfoIntent
    data object ConfirmAccepted : ChatInfoIntent
    data object ConfirmDismissed : ChatInfoIntent
}

sealed interface ChatInfoResult : ChatInfoAction {
    data class ConversationChanged(val conversation: Conversation?) : ChatInfoResult
    data class MembersChanged(val members: List<ChatMember>) : ChatInfoResult
    data class ViewerChanged(val userId: String?) : ChatInfoResult
    data class RidesLoaded(val rides: List<RideSummary>) : ChatInfoResult
    data class EditSaved(val error: RemoteError?) : ChatInfoResult
    data class MemberActionDone(val error: RemoteError?) : ChatInfoResult
    data class MuteDone(val error: RemoteError?) : ChatInfoResult
    data class LeftOrArchived(val left: Boolean, val error: RemoteError?) : ChatInfoResult
}

sealed interface ChatInfoCommand {
    data class Refresh(val conversationId: String) : ChatInfoCommand
    data class Save(val conversationId: String, val edit: EditState) : ChatInfoCommand
    data class ManageMember(
        val conversationId: String,
        val userId: String,
        val action: MemberAction
    ) : ChatInfoCommand

    data class Leave(val conversationId: String) : ChatInfoCommand
    data class SetMuted(val conversationId: String, val muted: Boolean) : ChatInfoCommand
    data class Archive(val conversationId: String) : ChatInfoCommand
}

sealed interface ChatInfoEffect {
    data object Close : ChatInfoEffect
    data object LeftChat : ChatInfoEffect
    data class OpenRide(val rideId: String) : ChatInfoEffect
    data class OpenAddMembers(val conversationId: String) : ChatInfoEffect
    data class OpenRider(val userId: String) : ChatInfoEffect
    data object Saved : ChatInfoEffect
    data class ShowError(val error: RemoteError) : ChatInfoEffect
}
