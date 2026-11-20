package com.theriders.data.remote.rides

import kotlinx.serialization.Serializable

/** Backend `CreateRideRequest` (`POST /api/v1/rides`). Nulls are omitted (Json explicitNulls = false). */
@Serializable
data class CreateRideRequestDto(
    val title: String,
    val description: String? = null,
    val vehicleType: String,
    val difficulty: String? = null,
    val visibility: String,
    val joinPolicy: String,
    /** ISO-8601 instant. */
    val startsAt: String,
    val timeZone: String,
    val estimatedDurationMinutes: Int? = null,
    val maxParticipants: Int? = null,
    val route: RouteRequestDto,
    val conversation: ConversationLinkDto? = null,
)

@Serializable
data class RouteRequestDto(
    val encodedPolyline: String,
    val distanceMeters: Int,
    val durationSeconds: Int,
    val waypoints: List<WaypointRequestDto>,
)

/** kind: START, STOP or END. */
@Serializable
data class WaypointRequestDto(
    val kind: String,
    val lat: Double,
    val lng: Double,
    val name: String? = null,
    val placeId: String? = null,
)

/** mode CREATE, or ATTACH with conversationId. */
@Serializable
data class ConversationLinkDto(val mode: String, val conversationId: String? = null)

/** Only the id of the returned ride object is needed. */
@Serializable
data class CreatedRideDto(val id: String)

@Serializable
data class UploadUrlRequestDto(val contentType: String, val sizeBytes: Long)

/** Backend `UploadTicket`: PUT the bytes to [uploadUrl] with [headers], then confirm [mediaKey]. */
@Serializable
data class UploadTicketDto(
    val mediaKey: String,
    val uploadUrl: String,
    val method: String? = null,
    val headers: Map<String, String> = emptyMap(),
)

@Serializable
data class AddRideImageRequestDto(val mediaKey: String, val width: Int?, val height: Int?)

/** Backend `ConversationView`, only what the chat picker needs. */
@Serializable
data class ConversationDto(
    val id: String,
    val type: String? = null,
    val title: String? = null,
    val displayPictureUrl: String? = null,
    val memberCount: Int = 0,
    val myRole: String? = null,
)
