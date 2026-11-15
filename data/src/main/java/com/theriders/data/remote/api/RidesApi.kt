package com.theriders.data.remote.api

import com.theriders.data.remote.dto.AddRideImageRequestDto
import com.theriders.data.remote.dto.CreateRideRequestDto
import com.theriders.data.remote.dto.CreatedRideDto
import com.theriders.data.remote.dto.PageDto
import com.theriders.data.remote.dto.ParticipantDto
import com.theriders.data.remote.dto.RideDto
import com.theriders.data.remote.dto.RideSummaryDto
import com.theriders.data.remote.dto.UploadTicketDto
import com.theriders.data.remote.dto.UploadUrlRequestDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Backend: `/api/v1/rides` (see NightRiderBackend/docs/API.md §6). */
interface RidesApi {

    /** Public: upcoming PUBLIC rides, soonest first. Null query params are omitted. */
    @GET("api/v1/rides")
    suspend fun discover(
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int?,
    ): PageDto<RideSummaryDto>

    @PUT("api/v1/rides/{rideId}/bookmark")
    suspend fun bookmark(@Path("rideId") rideId: String)

    @DELETE("api/v1/rides/{rideId}/bookmark")
    suspend fun removeBookmark(@Path("rideId") rideId: String)

    /** 201 new ride, or 200 with the ride an earlier request with the same [idempotencyKey] created. */
    @POST("api/v1/rides")
    suspend fun create(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: CreateRideRequestDto,
    ): CreatedRideDto

    @POST("api/v1/rides/{rideId}/images/upload-url")
    suspend fun imageUploadUrl(
        @Path("rideId") rideId: String,
        @Body body: UploadUrlRequestDto
    ): UploadTicketDto

    /** Returns the ride object; the body isn't needed. */
    @POST("api/v1/rides/{rideId}/images")
    suspend fun addImage(@Path("rideId") rideId: String, @Body body: AddRideImageRequestDto)

    // ---------------------------------------------------------------- ride details

    /** Public: guests get no viewer fields. */
    @GET("api/v1/rides/{rideId}")
    suspend fun ride(@Path("rideId") rideId: String): RideDto

    @POST("api/v1/rides/{rideId}/join")
    suspend fun join(@Path("rideId") rideId: String): RideDto

    @POST("api/v1/rides/{rideId}/leave")
    suspend fun leave(@Path("rideId") rideId: String): RideDto

    @POST("api/v1/rides/{rideId}/start")
    suspend fun start(@Path("rideId") rideId: String): RideDto

    @POST("api/v1/rides/{rideId}/complete")
    suspend fun complete(@Path("rideId") rideId: String): RideDto

    /** Cancels the ride (organizer). */
    @DELETE("api/v1/rides/{rideId}")
    suspend fun cancel(@Path("rideId") rideId: String): RideDto

    @GET("api/v1/rides/{rideId}/participants")
    suspend fun participants(
        @Path("rideId") rideId: String,
        @Query("status") status: String?,
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int?,
    ): PageDto<ParticipantDto>

    @POST("api/v1/rides/{rideId}/participants/{userId}/approve")
    suspend fun approve(
        @Path("rideId") rideId: String,
        @Path("userId") userId: String
    ): ParticipantDto

    @POST("api/v1/rides/{rideId}/participants/{userId}/reject")
    suspend fun reject(
        @Path("rideId") rideId: String,
        @Path("userId") userId: String
    ): ParticipantDto
}
