package com.theriders.data.persistance.commonDataBase.createRideDraft

import com.theriders.domain.model.createride.ChatChoice
import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.createride.DraftPhoto
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.JoinPolicy
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideVisibility
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.VehicleType
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** JSON shape of a [RideDraft] stored in Room. Every field has a default so old payloads keep decoding. */
@Serializable
data class RideDraftPayload(
    val id: String,
    val createdAtMillis: Long = 0,
    val updatedAtMillis: Long = 0,
    val start: PlacePayload? = null,
    val stops: List<PlacePayload> = emptyList(),
    val end: PlacePayload? = null,
    val route: RoutePayload? = null,
    val photos: List<PhotoPayload> = emptyList(),
    val title: String = "",
    val description: String = "",
    val vehicleType: String = VehicleType.MOTORCYCLE.name,
    val difficulty: String = RideDifficulty.EASY.name,
    val date: String? = null,
    val time: String? = null,
    val timeZone: String? = null,
    val estimatedDurationMinutes: Int? = null,
    val maxParticipants: Int? = null,
    val visibility: String = RideVisibility.PUBLIC.name,
    val joinPolicy: String = JoinPolicy.OPEN.name,
    val chatMode: String = CHAT_CREATE,
    val chatConversationId: String? = null,
    val chatTitle: String? = null,
) {
    companion object {
        const val CHAT_CREATE = "CREATE"
        const val CHAT_ATTACH = "ATTACH"
        const val CHAT_NONE = "NONE"
    }
}

@Serializable
data class PlacePayload(
    val placeId: String? = null,
    val name: String,
    val address: String? = null,
    val lat: Double,
    val lng: Double
)

@Serializable
data class RoutePayload(
    val encodedPolyline: String,
    val distanceMeters: Int,
    val durationSeconds: Int
)

@Serializable
data class PhotoPayload(val localPath: String, val width: Int, val height: Int)

internal fun RideDraft.toPayload() = RideDraftPayload(
    id = id,
    createdAtMillis = createdAt.toEpochMilli(),
    updatedAtMillis = updatedAt.toEpochMilli(),
    start = start?.toPayload(),
    stops = stops.map { it.toPayload() },
    end = end?.toPayload(),
    route = route?.let { RoutePayload(it.encodedPolyline, it.distanceMeters, it.durationSeconds) },
    photos = photos.map { PhotoPayload(it.localPath, it.width, it.height) },
    title = title,
    description = description,
    vehicleType = vehicleType.name,
    difficulty = difficulty.name,
    date = date?.toString(),
    time = time?.toString(),
    timeZone = timeZone,
    estimatedDurationMinutes = estimatedDurationMinutes,
    maxParticipants = maxParticipants,
    visibility = visibility.name,
    joinPolicy = joinPolicy.name,
    chatMode = when (chat) {
        ChatChoice.CreateNew -> RideDraftPayload.CHAT_CREATE
        is ChatChoice.Attach -> RideDraftPayload.CHAT_ATTACH
        ChatChoice.None -> RideDraftPayload.CHAT_NONE
    },
    chatConversationId = (chat as? ChatChoice.Attach)?.conversationId,
    chatTitle = (chat as? ChatChoice.Attach)?.title,
)

internal fun RideDraftPayload.toDomain(): RideDraft = RideDraft(
    id = id,
    createdAt = Instant.ofEpochMilli(createdAtMillis),
    updatedAt = Instant.ofEpochMilli(updatedAtMillis),
    start = start?.toDomain(),
    stops = stops.map { it.toDomain() },
    end = end?.toDomain(),
    route = route?.let { ComputedRoute(it.encodedPolyline, it.distanceMeters, it.durationSeconds) },
    photos = photos.map { DraftPhoto(it.localPath, it.width, it.height) },
    title = title,
    description = description,
    vehicleType = enumOr(
        vehicleType,
        VehicleType.MOTORCYCLE
    ).let { if (it == VehicleType.UNKNOWN) VehicleType.MOTORCYCLE else it },
    difficulty = enumOr(difficulty, RideDifficulty.EASY),
    date = date?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    time = time?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
    timeZone = timeZone?.takeIf { runCatching { ZoneId.of(it) }.isSuccess }
        ?: ZoneId.systemDefault().id,
    estimatedDurationMinutes = estimatedDurationMinutes,
    maxParticipants = maxParticipants,
    visibility = enumOr(visibility, RideVisibility.PUBLIC),
    joinPolicy = enumOr(joinPolicy, JoinPolicy.OPEN),
    chat = when (chatMode) {
        RideDraftPayload.CHAT_ATTACH ->
            if (chatConversationId != null) ChatChoice.Attach(
                chatConversationId,
                chatTitle.orEmpty()
            ) else ChatChoice.CreateNew

        RideDraftPayload.CHAT_NONE -> ChatChoice.None
        else -> ChatChoice.CreateNew
    },
)

private fun Place.toPayload() = PlacePayload(placeId, name, address, location.lat, location.lng)

private fun PlacePayload.toDomain() = Place(placeId, name, address, GeoPoint(lat, lng))

private inline fun <reified E : Enum<E>> enumOr(value: String, fallback: E): E =
    enumValues<E>().firstOrNull { it.name == value } ?: fallback
