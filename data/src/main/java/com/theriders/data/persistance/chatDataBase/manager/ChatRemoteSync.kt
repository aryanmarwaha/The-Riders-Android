package com.theriders.data.persistance.chatDataBase.manager

import com.theriders.data.remote.chat.ChatApi
import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.data.persistance.chatDataBase.dao.ChatDaoWrapper
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** REST → cache. Shared by the repositories (screens) and [ChatSyncManager] (reconnects, push). */
@Singleton
class ChatRemoteSync @Inject constructor(
    private val api: ChatApi,
    private val chatDaoWrapper: ChatDaoWrapper,
    private val errors: MapToSafeApiCall,
) {
    /** One sync per chat at a time (a reconnect and a screen may ask together). */
    private val locks = ConcurrentHashMap<String, Mutex>()

    suspend fun refreshInbox(): RemoteOutcome<Unit> = io {
        val page = api.inbox(cursor = null, limit = INBOX_PAGE)
        chatDaoWrapper.saveConversations(page.items, replaceAll = page.nextCursor == null)
    }

    /**
     * Brings the chat and its newest messages up to date: `after=` pages from the newest cached message until the
     * end, then the history is gap-free ([com.theriders.data.persistance.chatDataBase.entity.ChatConversationEntity.messagesInSync]).
     * A cache that is too far behind is dropped and replaced by the latest page.
     */
    suspend fun syncConversation(conversationId: String): RemoteOutcome<Unit> =
        locks.getOrPut(conversationId) { Mutex() }.withLock {
            io {
                val conversation = try {
                    api.conversation(conversationId)
                } catch (e: HttpException) {
                    // 404: no longer a member (left, removed, archived for us) → forget it locally.
                    if (e.code() == 404) chatDaoWrapper.removeConversation(conversationId)
                    throw e
                }
                chatDaoWrapper.saveConversation(conversation)
                var after = chatDaoWrapper.dao.newestServerId(conversationId)
                if (after == null) {
                    loadLatest(conversationId)
                } else {
                    var pages = 0
                    while (after != null) {
                        if (pages++ >= MAX_CATCH_UP_PAGES) {
                            chatDaoWrapper.dao.deleteServerMessagesOf(conversationId)
                            loadLatest(conversationId)
                            break
                        }
                        val page =
                            api.messages(conversationId, before = null, after = after, limit = PAGE)
                        chatDaoWrapper.saveMessagePage(page.items)
                        after = page.nextCursor
                    }
                }
                chatDaoWrapper.dao.setInSync(conversationId, true)
            }
        }

    private suspend fun loadLatest(conversationId: String) {
        val page = api.messages(conversationId, before = null, after = null, limit = PAGE)
        chatDaoWrapper.saveMessagePage(page.items)
        chatDaoWrapper.dao.setReachedStart(conversationId, page.nextCursor == null)
    }

    /** @return true when the start of the chat is cached. */
    suspend fun loadOlder(conversationId: String): RemoteOutcome<Boolean> = io {
        val conversation = chatDaoWrapper.dao.conversation(conversationId)
        if (conversation?.reachedStart == true) return@io true
        val oldest = chatDaoWrapper.dao.oldestServerId(conversationId)
        val page = api.messages(conversationId, before = oldest, after = null, limit = PAGE)
        chatDaoWrapper.saveMessagePage(page.items)
        val reached = page.nextCursor == null
        chatDaoWrapper.dao.setReachedStart(conversationId, reached)
        reached
    }

    suspend fun refreshMembers(conversationId: String): RemoteOutcome<Unit> = io {
        val all = buildList {
            var cursor: String? = null
            do {
                val page = api.members(conversationId, cursor, MEMBERS_PAGE)
                addAll(page.items)
                cursor = page.nextCursor
            } while (cursor != null)
        }
        chatDaoWrapper.saveMembers(conversationId, all, replaceAll = true)
        chatDaoWrapper.updateMemberCount(conversationId, all.size)
        chatDaoWrapper.myUserId()?.let { me ->
            all.firstOrNull { it.userId == me }?.role?.let {
                chatDaoWrapper.setMyRole(
                    conversationId,
                    it
                )
            }
        }
    }

    private suspend fun <T> io(block: suspend () -> T): DomainResult<T, RemoteError> =
        withContext(Dispatchers.IO) { errors.call { block() } }

    companion object {
        const val PAGE = 50
        const val INBOX_PAGE = 100
        const val MEMBERS_PAGE = 100
        const val MAX_CATCH_UP_PAGES = 6
    }
}
