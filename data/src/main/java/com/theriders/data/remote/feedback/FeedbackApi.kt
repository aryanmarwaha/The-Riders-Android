package com.theriders.data.remote.feedback

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

/** Backend: `/api/v1/feedback` (see NightRiderBackend/docs/API.md §6b). */
interface FeedbackApi {

    /** Public. */
    @GET("api/v1/feedback/config")
    suspend fun config(): FeedbackConfigDto

    @GET("api/v1/feedback/rating")
    suspend fun myRating(): MyRatingDto

    @PUT("api/v1/feedback/rating")
    suspend fun rate(@Body body: RateRequestDto): MyRatingDto

    @POST("api/v1/feedback/reports")
    suspend fun report(@Body body: ReportRequestDto): ReportDto
}

@Serializable
data class FeedbackConfigDto(val developerLinkedinUrl: String? = null)

@Serializable
data class MyRatingDto(
    val stars: Int? = null,
    val comment: String? = null,
    val updatedAt: String? = null
)

@Serializable
data class RateRequestDto(
    val stars: Int,
    val comment: String?,
    val appVersion: String?,
    val osVersion: String?,
    val deviceModel: String?,
)

@Serializable
data class ReportRequestDto(
    val type: String,
    val message: String,
    val appVersion: String?,
    val osVersion: String?,
    val deviceModel: String?,
)

@Serializable
data class ReportDto(
    val id: String? = null,
    val type: String? = null,
    val createdAt: String? = null
)
