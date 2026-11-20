package com.theriders.data.repository.chat

import com.theriders.data.mapper.chat.parseMillis
import com.theriders.data.remote.chat.AddMembersRequestDto
import com.theriders.data.remote.chat.ChangeRoleRequestDto
import com.theriders.data.remote.chat.ChatApi
import com.theriders.data.remote.chat.MyMembershipSettingsDto
import com.theriders.data.persistance.chatDataBase.manager.ChatRemoteSync
import com.theriders.data.persistance.chatDataBase.dao.ChatDaoWrapper
import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.domain.chat.model.ChatCandidate
import com.theriders.domain.chat.model.ChatMember
import com.theriders.domain.chat.model.ChatRole
import com.theriders.domain.chat.model.SharedRide
import com.theriders.domain.chat.repository.ChatMembersRepository
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject

class ChatMembersRepositoryImpl @Inject constructor(
    private val api: ChatApi,
    private val store: ChatDaoWrapper,
    private val remote: ChatRemoteSync,
    private val errors: MapToSafeApiCall,
) : ChatMembersRepository {

    override fun observeMembers(conversationId: String): Flow<List<ChatMember>> =
        store.dao.observeMembers(conversationId).map { rows -> rows.map(store.mapper::member) }

    override suspend fun refreshMembers(conversationId: String): RemoteOutcome<Unit> =
        remote.refreshMembers(conversationId)

    override suspend fun addMembers(
        conversationId: String,
        userIds: List<String>
    ): RemoteOutcome<Int> = io {
        val added = api.addMembers(conversationId, AddMembersRequestDto(userIds))
        store.saveMembers(conversationId, added, replaceAll = false)
        store.dao.conversation(conversationId)
            ?.let { store.updateMemberCount(conversationId, it.memberCount + added.size) }
        added.size
    }

    override suspend fun setMuted(conversationId: String, until: Instant?): RemoteOutcome<Unit> =
        io {
            val saved =
                api.updateMySettings(conversationId, MyMembershipSettingsDto(until?.toString()))
            store.dao.setMutedUntil(conversationId, parseMillis(saved.mutedUntil))
        }

    override suspend fun removeMember(conversationId: String, userId: String): RemoteOutcome<Unit> =
        io {
            api.removeMember(conversationId, userId)
            store.removeMembers(conversationId, listOf(userId))
            store.dao.conversation(conversationId)?.let {
                store.updateMemberCount(
                    conversationId,
                    (it.memberCount - 1).coerceAtLeast(0)
                )
            }
        }

    override suspend fun changeRole(
        conversationId: String,
        userId: String,
        role: ChatRole
    ): RemoteOutcome<Unit> = io {
        val member = api.changeRole(conversationId, userId, ChangeRoleRequestDto(role.name))
        store.saveMembers(conversationId, listOf(member), replaceAll = false)
        if (role == ChatRole.OWNER) {
            // Ownership moved: the viewer is an admin now.
            store.setMyRole(conversationId, ChatRole.ADMIN.name)
            remote.refreshMembers(conversationId)
        }
    }

    override suspend fun leave(conversationId: String): RemoteOutcome<Unit> = io {
        api.leave(conversationId)
        store.removeConversation(conversationId)
    }

    override suspend fun archive(conversationId: String): RemoteOutcome<Unit> = io {
        api.archive(conversationId)
        store.saveConversation(api.conversation(conversationId))
    }

    override suspend fun searchRiders(query: String): RemoteOutcome<List<ChatCandidate>> = io {
        api.searchUsers(query, SEARCH_LIMIT)
            .map { ChatCandidate(it.id, it.displayName.orEmpty(), sharedRide = null) }
    }

    override suspend fun suggestions(conversationId: String): RemoteOutcome<List<ChatCandidate>> =
        io {
            api.coRiders(conversationId, SUGGESTIONS_LIMIT).map { dto ->
                ChatCandidate(
                    userId = dto.userId,
                    displayName = dto.displayName.orEmpty(),
                    sharedRide = dto.ride?.let {
                        SharedRide(
                            id = it.id,
                            title = it.title,
                            startsAt = parseMillis(it.startsAt)?.let(Instant::ofEpochMilli),
                            isCompleted = it.status == "COMPLETED",
                        )
                    },
                )
            }
        }

    private suspend fun <T> io(block: suspend () -> T): DomainResult<T, RemoteError> =
        withContext(Dispatchers.IO) { errors.call { block() } }

    private companion object {
        const val SEARCH_LIMIT = 20
        const val SUGGESTIONS_LIMIT = 20
    }
}
