package com.theriders.data.chat.sync

import com.theriders.data.chat.remote.ChatApi
import com.theriders.data.remote.error.RemoteErrorMapper
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** REST → cache. Shared by the repositories (screens) and [ChatSyncManager] (reconnects, push). */
@Singleton
class ChatRemoteSync @Inject constructor(
    private val api: ChatApi,
    private val store: ChatStore,
    private val errors: RemoteErrorMapper,
) {
    /** One sync per chat at a time (a reconnect and a screen may ask together). */
    private val locks = ConcurrentHashMap<String, Mutex>()

    suspend fun refreshInbox(): RemoteOutcome<Unit> = io {
        val page = api.inbox(cursor = null, limit = INBOX_PAGE)
        store.saveConversations(page.items, replaceAll = page.nextCursor == null)
    }

    /**
     * Brings the chat and its newest messages up to date: `after=` pages from the newest cached message until the
     * end, then the history is gap-free ([com.theriders.data.chat.local.ChatConversationEntity.messagesInSync]).
     * A cache that is too far behind is dropped and replaced by the latest page.
     */
    suspend fun syncConversation(conversationId: String): RemoteOutcome<Unit> =
        locks.getOrPut(conversationId) { Mutex() }.withLock {
            io {
                val conversation = try {
                    api.conversation(conversationId)
                } catch (e: retrofit2.HttpException) {
                    // 404: no longer a member (left, removed, archived for us) → forget it locally.
                    if (e.code() == 404) store.removeConversation(conversationId)
                    throw e
                }
                store.saveConversation(conversation)
                var after = store.dao.newestServerId(conversationId)
                if (after == null) {
                    loadLatest(conversationId)
                } else {
                    var pages = 0
                    while (after != null) {
                        if (pages++ >= MAX_CATCH_UP_PAGES) {
                            store.dao.deleteServerMessagesOf(conversationId)
                            loadLatest(conversationId)
                            break
                        }
                        val page =
                            api.messages(conversationId, before = null, after = after, limit = PAGE)
                        store.saveMessagePage(page.items)
                        after = page.nextCursor
                    }
                }
                store.dao.setInSync(conversationId, true)
            }
        }

    private suspend fun loadLatest(conversationId: String) {
        val page = api.messages(conversationId, before = null, after = null, limit = PAGE)
        store.saveMessagePage(page.items)
        store.dao.setReachedStart(conversationId, page.nextCursor == null)
    }

    /** @return true when the start of the chat is cached. */
    suspend fun loadOlder(conversationId: String): RemoteOutcome<Boolean> = io {
        val conversation = store.dao.conversation(conversationId)
        if (conversation?.reachedStart == true) return@io true
        val oldest = store.dao.oldestServerId(conversationId)
        val page = api.messages(conversationId, before = oldest, after = null, limit = PAGE)
        store.saveMessagePage(page.items)
        val reached = page.nextCursor == null
        store.dao.setReachedStart(conversationId, reached)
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
        store.saveMembers(conversationId, all, replaceAll = true)
        store.updateMemberCount(conversationId, all.size)
        store.myUserId()?.let { me ->
            all.firstOrNull { it.userId == me }?.role?.let {
                store.setMyRole(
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
