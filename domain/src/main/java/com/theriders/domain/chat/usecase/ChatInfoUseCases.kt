package com.theriders.domain.chat.usecase

import com.theriders.domain.chat.model.ChatCandidate
import com.theriders.domain.chat.model.ChatEdit
import com.theriders.domain.chat.model.ChatMember
import com.theriders.domain.chat.model.ChatRole
import com.theriders.domain.chat.repository.ChatMembersRepository
import com.theriders.domain.chat.repository.ChatRepository
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveChatMembersUseCase @Inject constructor(
    private val members: ChatMembersRepository,
) {
    /** Owner first, then admins, then members; each group by name. */
    operator fun invoke(conversationId: String): Flow<List<ChatMember>> =
        members.observeMembers(conversationId)
}

class RefreshChatMembersUseCase @Inject constructor(
    private val members: ChatMembersRepository,
) {
    suspend operator fun invoke(conversationId: String): RemoteOutcome<Unit> =
        members.refreshMembers(conversationId)
}

/** Mute this chat's pushes "until I turn it back on" (a far-future time), or unmute. */
class SetChatMutedUseCase @Inject constructor(
    private val members: ChatMembersRepository,
) {
    suspend operator fun invoke(conversationId: String, muted: Boolean): RemoteOutcome<Unit> =
        members.setMuted(conversationId, if (muted) MUTED_FOREVER else null)

    private companion object {
        val MUTED_FOREVER: java.time.Instant = java.time.Instant.parse("2099-01-01T00:00:00Z")
    }
}

class GetChatRidesUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    suspend operator fun invoke(conversationId: String): RemoteOutcome<List<RideSummary>> =
        chats.ridesOfChat(conversationId)
}

class UpdateChatUseCase @Inject constructor(
    private val chats: ChatRepository,
) {
    /** @return null when the title is blank or too long (nothing is sent). */
    suspend operator fun invoke(conversationId: String, edit: ChatEdit): RemoteOutcome<Unit>? {
        val title = edit.title?.trim()
        if (title != null && (title.isEmpty() || title.length > MAX_TITLE)) return null
        val description = edit.description?.trim()?.take(MAX_DESCRIPTION)
        return chats.updateChat(conversationId, edit.copy(title = title, description = description))
    }

    companion object {
        const val MAX_TITLE = 80
        const val MAX_DESCRIPTION = 500
    }
}

/** What an owner/admin can do to another member. */
enum class MemberAction { MAKE_ADMIN, MAKE_MEMBER, TRANSFER_OWNERSHIP, REMOVE }

class ManageMemberUseCase @Inject constructor(
    private val members: ChatMembersRepository,
) {
    suspend operator fun invoke(
        conversationId: String,
        userId: String,
        action: MemberAction
    ): RemoteOutcome<Unit> =
        when (action) {
            MemberAction.MAKE_ADMIN -> members.changeRole(conversationId, userId, ChatRole.ADMIN)
            MemberAction.MAKE_MEMBER -> members.changeRole(conversationId, userId, ChatRole.MEMBER)
            MemberAction.TRANSFER_OWNERSHIP -> members.changeRole(
                conversationId,
                userId,
                ChatRole.OWNER
            )

            MemberAction.REMOVE -> members.removeMember(conversationId, userId)
        }

    companion object {
        /** Actions [viewer] may take on [target] (empty for yourself or someone at/above your rank). */
        fun allowed(viewer: ChatRole?, target: ChatRole, isSelf: Boolean): List<MemberAction> {
            if (viewer == null || isSelf || !viewer.outranks(target)) return emptyList()
            return buildList {
                if (viewer == ChatRole.OWNER) {
                    add(if (target == ChatRole.ADMIN) MemberAction.MAKE_MEMBER else MemberAction.MAKE_ADMIN)
                    add(MemberAction.TRANSFER_OWNERSHIP)
                }
                add(MemberAction.REMOVE)
            }
        }
    }
}

class LeaveChatUseCase @Inject constructor(
    private val members: ChatMembersRepository,
) {
    suspend operator fun invoke(conversationId: String): RemoteOutcome<Unit> =
        members.leave(conversationId)
}

class ArchiveChatUseCase @Inject constructor(
    private val members: ChatMembersRepository,
) {
    suspend operator fun invoke(conversationId: String): RemoteOutcome<Unit> =
        members.archive(conversationId)
}

class SearchRidersUseCase @Inject constructor(
    private val members: ChatMembersRepository,
) {
    /** Fewer than [MIN_QUERY] characters → empty list without a call. */
    suspend operator fun invoke(query: String): RemoteOutcome<List<ChatCandidate>> {
        val q = query.trim()
        if (q.length < MIN_QUERY) return DomainResult.Success(emptyList())
        return members.searchRiders(q)
    }

    companion object {
        const val MIN_QUERY = 2
    }
}

class GetMemberSuggestionsUseCase @Inject constructor(
    private val members: ChatMembersRepository,
) {
    suspend operator fun invoke(conversationId: String): RemoteOutcome<List<ChatCandidate>> =
        members.suggestions(conversationId)
}

class AddChatMembersUseCase @Inject constructor(
    private val members: ChatMembersRepository,
) {
    /** @return how many riders were actually added. */
    suspend operator fun invoke(conversationId: String, userIds: List<String>): RemoteOutcome<Int> =
        members.addMembers(conversationId, userIds.distinct())
}
