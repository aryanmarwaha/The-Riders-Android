package com.theriders.data.remote.chat

import com.theriders.data.remote.rides.PageDto
import com.theriders.data.remote.rides.RideSummaryDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Chat REST endpoints (NightRiderBackend/docs/API.md §5, plus user search, co-riders and push devices). */
interface ChatApi {

    @GET("api/v1/conversations")
    suspend fun inbox(
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int?,
    ): ChatPageDto<ChatConversationDto>

    @GET("api/v1/conversations/{id}")
    suspend fun conversation(@Path("id") conversationId: String): ChatConversationDto

    @PATCH("api/v1/conversations/{id}")
    suspend fun update(
        @Path("id") conversationId: String,
        @Body body: UpdateConversationRequestDto
    ): ChatConversationDto

    @POST("api/v1/conversations/{id}/display-picture/upload-url")
    suspend fun pictureUploadUrl(
        @Path("id") conversationId: String,
        @Body body: ChatUploadUrlRequestDto
    ): ChatUploadTicketDto

    @DELETE("api/v1/conversations/{id}/display-picture")
    suspend fun removePicture(@Path("id") conversationId: String): ChatConversationDto

    @DELETE("api/v1/conversations/{id}")
    suspend fun archive(@Path("id") conversationId: String)

    @PUT("api/v1/conversations/{id}/pins/{messageId}")
    suspend fun pin(
        @Path("id") conversationId: String,
        @Path("messageId") messageId: String
    ): ChatConversationDto

    @DELETE("api/v1/conversations/{id}/pins/{messageId}")
    suspend fun unpin(
        @Path("id") conversationId: String,
        @Path("messageId") messageId: String
    ): ChatConversationDto

    @GET("api/v1/conversations/{id}/members")
    suspend fun members(
        @Path("id") conversationId: String,
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int?,
    ): ChatPageDto<ChatMemberDto>

    @POST("api/v1/conversations/{id}/members")
    suspend fun addMembers(
        @Path("id") conversationId: String,
        @Body body: AddMembersRequestDto
    ): List<ChatMemberDto>

    @PATCH("api/v1/conversations/{id}/members/{userId}")
    suspend fun changeRole(
        @Path("id") conversationId: String,
        @Path("userId") userId: String,
        @Body body: ChangeRoleRequestDto,
    ): ChatMemberDto

    @DELETE("api/v1/conversations/{id}/members/{userId}")
    suspend fun removeMember(@Path("id") conversationId: String, @Path("userId") userId: String)

    /** An omitted (null) `mutedUntil` unmutes. */
    @PATCH("api/v1/conversations/{id}/me")
    suspend fun updateMySettings(
        @Path("id") conversationId: String,
        @Body body: MyMembershipSettingsDto,
    ): MyMembershipSettingsDto

    @POST("api/v1/conversations/{id}/leave")
    suspend fun leave(@Path("id") conversationId: String)

    @POST("api/v1/conversations/{id}/read")
    suspend fun markRead(@Path("id") conversationId: String, @Body body: MarkReadRequestDto)

    /** Without cursors: newest first. `before`: older, newest first. `after`: newer, oldest first. */
    @GET("api/v1/conversations/{id}/messages")
    suspend fun messages(
        @Path("id") conversationId: String,
        @Query("before") before: String?,
        @Query("after") after: String?,
        @Query("limit") limit: Int?,
    ): ChatPageDto<ChatMessageDto>

    /** 201 new / 200 replay of the same clientMessageId. */
    @POST("api/v1/conversations/{id}/messages")
    suspend fun send(
        @Path("id") conversationId: String,
        @Body body: SendMessageRequestDto
    ): ChatMessageDto

    @POST("api/v1/conversations/{id}/messages/upload-url")
    suspend fun imageUploadUrl(
        @Path("id") conversationId: String,
        @Body body: ChatUploadUrlRequestDto
    ): ChatUploadTicketDto

    @PATCH("api/v1/conversations/{id}/messages/{messageId}")
    suspend fun edit(
        @Path("id") conversationId: String,
        @Path("messageId") messageId: String,
        @Body body: EditMessageRequestDto,
    ): ChatMessageDto

    @DELETE("api/v1/conversations/{id}/messages/{messageId}")
    suspend fun delete(@Path("id") conversationId: String, @Path("messageId") messageId: String)

    // ---------------------------------------------------------------- outside /conversations

    @GET("api/v1/users/search")
    suspend fun searchUsers(
        @Query("q") query: String,
        @Query("limit") limit: Int?
    ): List<PublicUserDto>

    @GET("api/v1/rides/co-riders")
    suspend fun coRiders(
        @Query("conversationId") conversationId: String?,
        @Query("limit") limit: Int?,
    ): List<CoRiderDto>

    @GET("api/v1/rides/mine")
    suspend fun myRides(
        @Query("role") role: String?,
        @Query("when") whenFilter: String?,
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int?,
    ): PageDto<RideSummaryDto>

    /** Rides linked to a chat (caller must be a member). */
    @GET("api/v1/rides")
    suspend fun ridesOfChat(
        @Query("conversationId") conversationId: String,
        @Query("limit") limit: Int?,
    ): PageDto<RideSummaryDto>

    @PUT("api/v1/users/me/devices")
    suspend fun registerDevice(@Body body: RegisterDeviceRequestDto)

    @DELETE("api/v1/users/me/devices/{token}")
    suspend fun unregisterDevice(@Path("token") token: String)
}
