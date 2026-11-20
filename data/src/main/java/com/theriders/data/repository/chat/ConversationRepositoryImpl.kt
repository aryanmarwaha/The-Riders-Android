package com.theriders.data.repository.chat

import com.theriders.data.remote.chat.ConversationsApi
import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.createride.AdminConversation
import com.theriders.domain.repository.ConversationRepository
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ConversationRepositoryImpl @Inject constructor(
    private val api: ConversationsApi,
    private val errorMapper: MapToSafeApiCall,
) : ConversationRepository {

    override suspend fun getAdminConversations(
        cursor: String?,
        limit: Int
    ): RemoteOutcome<Page<AdminConversation>> =
        withContext(Dispatchers.IO) {
            errorMapper.call {
                val page =
                    api.inbox(role = ConversationsApi.ROLE_ADMIN, cursor = cursor, limit = limit)
                Page(
                    items = page.items.map {
                        AdminConversation(
                            id = it.id,
                            title = it.title.orEmpty(),
                            memberCount = it.memberCount,
                            isOwner = it.myRole == "OWNER",
                            pictureUrl = it.displayPictureUrl,
                        )
                    },
                    nextCursor = page.nextCursor,
                )
            }
        }
}
