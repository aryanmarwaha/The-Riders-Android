package com.theriders.data.remote.chat

import com.theriders.data.remote.rides.ConversationDto
import com.theriders.data.remote.rides.PageDto
import retrofit2.http.GET
import retrofit2.http.Query

/** Backend: `/api/v1/conversations` (NightRiderBackend/docs/API.md §5). */
interface ConversationsApi {

    /** @param role "ADMIN" = only group chats where the user is OWNER or ADMIN. */
    @GET("api/v1/conversations")
    suspend fun inbox(
        @Query("role") role: String?,
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int?,
    ): PageDto<ConversationDto>

    companion object {
        const val ROLE_ADMIN = "ADMIN"
    }
}
