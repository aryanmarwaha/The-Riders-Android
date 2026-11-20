package com.theriders.data.remote.profile.clients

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

/** Profile, garage, stats, my rides, notification settings and account (NightRiderBackend/docs/API.md §2.6b, §3, §6). */
interface ProfileApi {

    @GET("api/v1/users/me")
    suspend fun me(): MyProfileDto

    @PATCH("api/v1/users/me")
    suspend fun updateMe(@Body body: UpdateProfileRequestDto): MyProfileDto

    @GET("api/v1/users/username-available")
    suspend fun usernameAvailable(@Query("u") username: String): UsernameCheckDto

    @POST("api/v1/users/me/avatar/upload-url")
    suspend fun avatarUploadUrl(@Body body: ProfileUploadUrlRequestDto): ProfileUploadTicketDto

    @POST("api/v1/users/me/cover/upload-url")
    suspend fun coverUploadUrl(@Body body: ProfileUploadUrlRequestDto): ProfileUploadTicketDto

    @DELETE("api/v1/users/me/avatar")
    suspend fun removeAvatar(): MyProfileDto

    @DELETE("api/v1/users/me/cover")
    suspend fun removeCover(): MyProfileDto

    @DELETE("api/v1/users/me")
    suspend fun deleteMe()

    @GET("api/v1/users/{userId}")
    suspend fun rider(@Path("userId") userId: String): RiderProfileDto

    // ---------------------------------------------------------------- garage

    @GET("api/v1/users/me/vehicles")
    suspend fun bikes(): List<BikeDto>

    @POST("api/v1/users/me/vehicles")
    suspend fun addBike(@Body body: BikeRequestDto): BikeDto

    @PATCH("api/v1/users/me/vehicles/{id}")
    suspend fun updateBike(@Path("id") id: String, @Body body: BikeRequestDto): BikeDto

    @DELETE("api/v1/users/me/vehicles/{id}")
    suspend fun removeBike(@Path("id") id: String)

    // ---------------------------------------------------------------- rides

    @GET("api/v1/rides/stats")
    suspend fun stats(@Query("userId") userId: String?): RiderStatsDto

    @GET("api/v1/rides/mine")
    suspend fun myRides(
        @Query("role") role: String,
        @Query("when") whenParam: String,
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int,
    ): PageDto<RideSummaryDto>

    @GET("api/v1/rides/bookmarked")
    suspend fun savedRides(
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int
    ): PageDto<RideSummaryDto>

    @GET("api/v1/rides")
    suspend fun ridesByOrganizer(
        @Query("organizerId") organizerId: String,
        @Query("limit") limit: Int
    ): PageDto<RideSummaryDto>

    // ---------------------------------------------------------------- settings

    @GET("api/v1/users/me/notification-settings")
    suspend fun notificationSettings(): NotificationSettingsDto

    @PUT("api/v1/users/me/notification-settings")
    suspend fun updateNotificationSettings(@Body body: NotificationSettingsDto): NotificationSettingsDto

    @GET("api/v1/auth/password")
    suspend fun passwordStatus(): PasswordStatusDto

    @POST("api/v1/auth/set-password")
    suspend fun setPassword(@Body body: SetPasswordRequestDto)
}
