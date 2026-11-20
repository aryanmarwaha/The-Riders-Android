package com.theriders.data.repository.rides

import com.theriders.data.remote.rides.RidesApi
import com.theriders.data.remote.rides.AddRideImageRequestDto
import com.theriders.data.remote.rides.ConversationLinkDto
import com.theriders.data.remote.rides.CreateRideRequestDto
import com.theriders.data.remote.rides.RouteRequestDto
import com.theriders.data.remote.rides.UploadUrlRequestDto
import com.theriders.data.remote.rides.WaypointRequestDto
import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.data.remote.imageUploader.PresignedUploader
import com.theriders.data.remote.imageUploader.UploadRejectedException
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.ChatChoice
import com.theriders.domain.model.createride.DraftPhoto
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.repository.RemoteOutcome
import com.theriders.domain.repository.RideCreationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

class RideCreationRepositoryImpl @Inject constructor(
    private val api: RidesApi,
    private val uploader: PresignedUploader,
    private val errorMapper: MapToSafeApiCall,
) : RideCreationRepository {

    override suspend fun createRide(draft: RideDraft): RemoteOutcome<String> =
        withContext(Dispatchers.IO) {
            val body = draft.toRequest()
                ?: return@withContext DomainResult.Failure(
                    RemoteError.Unknown(
                        INCOMPLETE_DRAFT,
                        null
                    )
                )
            errorMapper.call { api.create(idempotencyKey = draft.id, body = body).id }
        }

    override suspend fun uploadPhoto(rideId: String, photo: DraftPhoto): RemoteOutcome<Unit> =
        withContext(Dispatchers.IO) {
            val file = File(photo.localPath)
            if (!file.isFile) return@withContext DomainResult.Failure(
                RemoteError.Unknown(
                    PHOTO_MISSING,
                    null
                )
            )
            val outcome = errorMapper.call {
                val ticket = api.imageUploadUrl(rideId, UploadUrlRequestDto(JPEG, file.length()))
                try {
                    uploader.upload(ticket.uploadUrl, ticket.method, ticket.headers, file, JPEG)
                } catch (e: UploadRejectedException) {
                    return@call UploadResult.Rejected
                }
                api.addImage(
                    rideId,
                    AddRideImageRequestDto(ticket.mediaKey, photo.width, photo.height)
                )
                UploadResult.Done
            }
            when (outcome) {
                is DomainResult.Failure -> DomainResult.Failure(outcome.error)
                is DomainResult.Success -> when (outcome.data) {
                    UploadResult.Done -> DomainResult.Success(Unit)
                    UploadResult.Rejected -> DomainResult.Failure(
                        RemoteError.Unknown(
                            UPLOAD_REJECTED,
                            null
                        )
                    )
                }
            }
        }

    private enum class UploadResult { Done, Rejected }

    /** Null when a required part is missing (validation should have caught it). */
    private fun RideDraft.toRequest(): CreateRideRequestDto? {
        val start = start ?: return null
        val end = end ?: return null
        val route = route ?: return null
        val startsAt = startsAt ?: return null
        return CreateRideRequestDto(
            title = title.trim(),
            description = description.trim().ifBlank { null },
            vehicleType = vehicleType.name,
            difficulty = difficulty.name,
            visibility = visibility.name,
            joinPolicy = joinPolicy.name,
            startsAt = startsAt.toString(),
            timeZone = timeZone,
            estimatedDurationMinutes = effectiveDurationMinutes,
            maxParticipants = maxParticipants,
            route = RouteRequestDto(
                encodedPolyline = route.encodedPolyline,
                distanceMeters = route.distanceMeters,
                durationSeconds = route.durationSeconds,
                waypoints = listOf(start.toWaypoint("START")) + stops.map { it.toWaypoint("STOP") } + end.toWaypoint(
                    "END"
                ),
            ),
            conversation = when (val chat = chat) {
                ChatChoice.CreateNew -> ConversationLinkDto("CREATE")
                is ChatChoice.Attach -> ConversationLinkDto("ATTACH", chat.conversationId)
                ChatChoice.None -> null
            },
        )
    }

    private fun Place.toWaypoint(kind: String) = WaypointRequestDto(
        kind = kind,
        lat = location.lat,
        lng = location.lng,
        name = name.trim().take(200).ifBlank { null },
        placeId = placeId?.take(300),
    )

    companion object {
        const val JPEG = "image/jpeg"
        const val INCOMPLETE_DRAFT = "INCOMPLETE_DRAFT"
        const val PHOTO_MISSING = "PHOTO_MISSING"
        const val UPLOAD_REJECTED = "UPLOAD_REJECTED"
    }
}
