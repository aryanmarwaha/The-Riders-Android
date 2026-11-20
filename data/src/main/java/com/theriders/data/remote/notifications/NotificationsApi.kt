package com.theriders.data.remote.notifications

import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Backend: `/api/v1/notifications` (NightRiderBackend/docs/API.md §6a). Requires login. */
interface NotificationsApi {

    @GET("api/v1/notifications")
    suspend fun page(
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int
    ): NotificationPageDto

    @GET("api/v1/notifications/summary")
    suspend fun summary(): NotificationSummaryDto

    @POST("api/v1/notifications/{id}/read")
    suspend fun markRead(@Path("id") notificationId: String)

    @POST("api/v1/notifications/read-all")
    suspend fun markAllRead()

    @POST("api/v1/notifications/badges/{target}/clear")
    suspend fun clearBadge(@Path("target") target: String)
}
