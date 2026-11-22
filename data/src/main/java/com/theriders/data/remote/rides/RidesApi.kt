package com.theriders.data.remote.rides

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Backend: `/api/v1/rides` (see NightRiderBackend/docs/API.md §6). */
interface RidesApi {

    /**
     * Public: upcoming PUBLIC rides, soonest first; also the Explore routes search. Null query params are omitted;
     * [difficulty] repeats (`difficulty=EASY&difficulty=HARD`).
     */
    @GET("api/v1/rides")
    suspend fun discover(
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int?,
        @Query("q") q: String? = null,
        @Query("near") near: String? = null,
        @Query("radiusKm") radiusKm: Int? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("vehicleType") vehicleType: String? = null,
        @Query("minKm") minKm: Int? = null,
        @Query("maxKm") maxKm: Int? = null,
        @Query("minDurationMin") minDurationMin: Int? = null,
        @Query("maxDurationMin") maxDurationMin: Int? = null,
        @Query("difficulty") difficulty: List<String>? = null,
        @Query("hasSpots") hasSpots: Boolean? = null,
    ): PageDto<RideSummaryDto>

    /** Public: how many rides [discover] would return with the same filters (capped at 999). */
    @GET("api/v1/rides/count")
    suspend fun count(
        @Query("q") q: String?,
        @Query("near") near: String?,
        @Query("radiusKm") radiusKm: Int?,
        @Query("from") from: String?,
        @Query("to") to: String?,
        @Query("vehicleType") vehicleType: String?,
        @Query("minKm") minKm: Int?,
        @Query("maxKm") maxKm: Int?,
        @Query("minDurationMin") minDurationMin: Int?,
        @Query("maxDurationMin") maxDurationMin: Int?,
        @Query("difficulty") difficulty: List<String>?,
        @Query("hasSpots") hasSpots: Boolean?,
    ): RideCountDto

    /** The caller's rides. [whenFilter]: UPCOMING, PAST, ACTIVE or NOT_STARTED; [role]: ORGANIZER, RIDER or ALL. */
    @GET("api/v1/rides/mine")
    suspend fun mine(
        @Query("role") role: String,
        @Query("when") whenFilter: String,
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

    /** Organizer, SCHEDULED: changes only the fields present in [body]. */
    @PATCH("api/v1/rides/{rideId}")
    suspend fun update(@Path("rideId") rideId: String, @Body body: UpdateRideRequestDto): RideDto

    /** Organizer: link a new (CREATE) or existing (ATTACH) group chat, replacing any current link. */
    @PUT("api/v1/rides/{rideId}/conversation")
    suspend fun linkConversation(
        @Path("rideId") rideId: String,
        @Body body: ConversationLinkDto,
    ): RideDto

    /** Organizer: unlink the chat (the chat itself stays). */
    @DELETE("api/v1/rides/{rideId}/conversation")
    suspend fun unlinkConversation(@Path("rideId") rideId: String): RideDto

    /** Organizer, SCHEDULED: replaces the route and every waypoint. */
    @PUT("api/v1/rides/{rideId}/route")
    suspend fun replaceRoute(@Path("rideId") rideId: String, @Body body: RouteRequestDto): RideDto

    @DELETE("api/v1/rides/{rideId}/images/{imageId}")
    suspend fun removeImage(
        @Path("rideId") rideId: String,
        @Path("imageId") imageId: String
    ): RideDto

    /** Every image id once; the first is the cover. */
    @PUT("api/v1/rides/{rideId}/images/order")
    suspend fun reorderImages(
        @Path("rideId") rideId: String,
        @Body body: ImageOrderRequestDto
    ): RideDto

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
