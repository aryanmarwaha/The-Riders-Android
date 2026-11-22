package com.theriders.data.repository.rides

import com.theriders.data.mapper.rides.toDomain
import com.theriders.data.mapper.rides.routeRequest
import com.theriders.data.remote.rides.ConversationLinkDto
import com.theriders.data.remote.rides.ImageOrderRequestDto
import com.theriders.data.remote.rides.RidesApi
import com.theriders.data.remote.rides.UpdateRideRequestDto
import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.createride.ChatChoice
import com.theriders.domain.model.ride.Participant
import com.theriders.domain.model.ride.ParticipationStatus
import com.theriders.domain.model.ride.RideDetails
import com.theriders.domain.model.ride.RideRouteEdit
import com.theriders.domain.model.ride.RideUpdate
import com.theriders.domain.repository.RemoteOutcome
import com.theriders.domain.repository.RideDetailsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class RideDetailsRepositoryImpl @Inject constructor(
    private val api: RidesApi,
    private val errorMapper: MapToSafeApiCall,
) : RideDetailsRepository {

    override suspend fun getRide(rideId: String): RemoteOutcome<RideDetails> =
        call { api.ride(rideId).toDomain() }

    override suspend fun join(rideId: String): RemoteOutcome<RideDetails> =
        call { api.join(rideId).toDomain() }

    override suspend fun leave(rideId: String): RemoteOutcome<RideDetails> =
        call { api.leave(rideId).toDomain() }

    override suspend fun start(rideId: String): RemoteOutcome<RideDetails> =
        call { api.start(rideId).toDomain() }

    override suspend fun complete(rideId: String): RemoteOutcome<RideDetails> =
        call { api.complete(rideId).toDomain() }

    override suspend fun cancel(rideId: String): RemoteOutcome<RideDetails> =
        call { api.cancel(rideId).toDomain() }

    override suspend fun update(rideId: String, update: RideUpdate): RemoteOutcome<RideDetails> =
        call { api.update(rideId, update.toDto()).toDomain() }

    override suspend fun setChat(rideId: String, chat: ChatChoice): RemoteOutcome<RideDetails> =
        call {
            when (chat) {
                ChatChoice.CreateNew -> api.linkConversation(rideId, ConversationLinkDto("CREATE"))
                is ChatChoice.Attach ->
                    api.linkConversation(rideId, ConversationLinkDto("ATTACH", chat.conversationId))

                ChatChoice.None -> api.unlinkConversation(rideId)
            }.toDomain()
        }

    override suspend fun replaceRoute(
        rideId: String,
        route: RideRouteEdit
    ): RemoteOutcome<RideDetails> =
        call {
            api.replaceRoute(
                rideId,
                routeRequest(route.start, route.stops, route.end, route.route)
            ).toDomain()
        }

    override suspend fun removeImage(rideId: String, imageId: String): RemoteOutcome<RideDetails> =
        call { api.removeImage(rideId, imageId).toDomain() }

    override suspend fun reorderImages(
        rideId: String,
        imageIds: List<String>
    ): RemoteOutcome<RideDetails> =
        call { api.reorderImages(rideId, ImageOrderRequestDto(imageIds)).toDomain() }

    override suspend fun getParticipants(
        rideId: String,
        status: ParticipationStatus,
        cursor: String?,
        limit: Int,
    ): RemoteOutcome<Page<Participant>> = call {
        api.participants(rideId, status = status.name, cursor = cursor, limit = limit)
            .toDomain { it.toDomain() }
    }

    override suspend fun respondToRequest(
        rideId: String,
        userId: String,
        approve: Boolean
    ): RemoteOutcome<Participant> =
        call {
            (if (approve) api.approve(rideId, userId) else api.reject(
                rideId,
                userId
            )).toDomain()
        }

    private fun RideUpdate.toDto() = UpdateRideRequestDto(
        title = title,
        description = description,
        vehicleType = vehicleType?.name,
        difficulty = difficulty?.name,
        visibility = visibility?.name,
        joinPolicy = joinPolicy?.name,
        startsAt = startsAt?.toString(),
        timeZone = timeZone,
        estimatedDurationMinutes = estimatedDurationMinutes,
        maxParticipants = maxParticipants,
    )

    private suspend fun <T> call(block: suspend () -> T): RemoteOutcome<T> =
        withContext(Dispatchers.IO) { errorMapper.call(block) }
}
