package com.theriders.data.repository.user

import com.theriders.data.mapper.rides.toDomain
import com.theriders.data.persistance.dataStore.profile.MyProfileSnapshotStore
import com.theriders.data.mapper.profile.toApi
import com.theriders.data.mapper.profile.toDomain
import com.theriders.data.mapper.profile.toDto
import com.theriders.data.mapper.profile.toRequest
import com.theriders.data.persistance.dataStore.profile.ProfilePhotoStore
import com.theriders.data.remote.profile.clients.ProfileApi
import com.theriders.data.remote.profile.clients.ProfileUploadTicketDto
import com.theriders.data.remote.profile.clients.ProfileUploadUrlRequestDto
import com.theriders.data.remote.profile.clients.SetPasswordRequestDto
import com.theriders.data.remote.profile.clients.UpdateProfileRequestDto
import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.data.remote.imageUploader.PresignedUploader
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.profile.model.Bike
import com.theriders.domain.profile.model.BikeDraft
import com.theriders.domain.profile.model.MyProfile
import com.theriders.domain.profile.model.MyRidesRole
import com.theriders.domain.profile.model.MyRidesTab
import com.theriders.domain.profile.model.NotificationSettings
import com.theriders.domain.profile.model.ProfileEdit
import com.theriders.domain.profile.model.RiderProfile
import com.theriders.domain.profile.model.RiderStats
import com.theriders.domain.profile.model.UsernameCheck
import com.theriders.domain.profile.repository.AccountRepository
import com.theriders.domain.profile.repository.GarageRepository
import com.theriders.domain.profile.repository.MyProfileRepository
import com.theriders.domain.profile.repository.MyRidesRepository
import com.theriders.domain.profile.repository.NotificationSettingsRepository
import com.theriders.domain.profile.repository.RiderProfileRepository
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

class MyProfileRepositoryImpl @Inject constructor(
    private val api: ProfileApi,
    private val snapshot: MyProfileSnapshotStore,
    private val photos: ProfilePhotoStore,
    private val uploader: PresignedUploader,
    private val errorMapper: MapToSafeApiCall,
) : MyProfileRepository {

    override fun observeMe(): Flow<MyProfile?> = snapshot.profile

    override suspend fun refresh(): RemoteOutcome<MyProfile> = io {
        api.me().toDomain().also { snapshot.save(it) }
    }

    override suspend fun update(edit: ProfileEdit): RemoteOutcome<MyProfile> = io {
        // Photos first: if an upload fails nothing else is saved, so the form can simply be retried.
        val avatarKey = edit.newAvatarUri?.let {
            upload(
                it,
                ProfilePhotoStore.AVATAR_MAX_EDGE_PX,
                api::avatarUploadUrl
            )
        }
        val coverKey = edit.newCoverUri?.let {
            upload(
                it,
                ProfilePhotoStore.COVER_MAX_EDGE_PX,
                api::coverUploadUrl
            )
        }
        var latest: MyProfile? = null
        if (edit.removeAvatar && avatarKey == null) latest = api.removeAvatar().toDomain()
        if (edit.removeCover && coverKey == null) latest = api.removeCover().toDomain()
        val request = UpdateProfileRequestDto(
            displayName = edit.displayName,
            firstName = edit.firstName,
            lastName = edit.lastName,
            username = edit.username,
            bio = edit.bio,
            homeCity = edit.homeCity,
            avatarKey = avatarKey,
            coverKey = coverKey,
        )
        val saved = latest.takeIf { request == UpdateProfileRequestDto() } ?: api.updateMe(request)
            .toDomain()
        saved.also { snapshot.save(it) }
    }

    override suspend fun checkUsername(username: String): RemoteOutcome<UsernameCheck> = io {
        api.usernameAvailable(username).toDomain()
    }

    private suspend fun upload(
        uri: String,
        maxEdgePx: Int,
        ticketFor: suspend (ProfileUploadUrlRequestDto) -> ProfileUploadTicketDto,
    ): String {
        val file: File = photos.prepare(uri, maxEdgePx) ?: throw IOException("Unreadable picture")
        try {
            val ticket =
                ticketFor(ProfileUploadUrlRequestDto(ProfilePhotoStore.CONTENT_TYPE, file.length()))
            uploader.upload(
                ticket.uploadUrl,
                ticket.method,
                ticket.headers,
                file,
                ProfilePhotoStore.CONTENT_TYPE
            )
            return ticket.mediaKey
        } finally {
            photos.delete(file)
        }
    }

    private suspend fun <T> io(block: suspend () -> T): RemoteOutcome<T> =
        withContext(Dispatchers.IO) { errorMapper.call(block) }
}

class RiderProfileRepositoryImpl @Inject constructor(
    private val api: ProfileApi,
    private val errorMapper: MapToSafeApiCall,
) : RiderProfileRepository {

    override suspend fun profile(userId: String): RemoteOutcome<RiderProfile> =
        io { api.rider(userId).toDomain() }

    override suspend fun stats(userId: String?): RemoteOutcome<RiderStats> =
        io { api.stats(userId).toDomain() }

    override suspend fun upcomingRidesBy(
        userId: String,
        limit: Int
    ): RemoteOutcome<List<RideSummary>> = io {
        api.ridesByOrganizer(userId, limit).items.map { it.toDomain() }
    }

    private suspend fun <T> io(block: suspend () -> T): RemoteOutcome<T> =
        withContext(Dispatchers.IO) { errorMapper.call(block) }
}

class GarageRepositoryImpl @Inject constructor(
    private val api: ProfileApi,
    private val errorMapper: MapToSafeApiCall,
) : GarageRepository {

    override suspend fun bikes(): RemoteOutcome<List<Bike>> =
        io { api.bikes().map { it.toDomain() } }

    override suspend fun add(draft: BikeDraft): RemoteOutcome<Bike> =
        io { api.addBike(draft.toRequest()).toDomain() }

    override suspend fun update(bikeId: String, draft: BikeDraft): RemoteOutcome<Bike> =
        io { api.updateBike(bikeId, draft.toRequest()).toDomain() }

    override suspend fun remove(bikeId: String): RemoteOutcome<Unit> = io { api.removeBike(bikeId) }

    private suspend fun <T> io(block: suspend () -> T): RemoteOutcome<T> =
        withContext(Dispatchers.IO) { errorMapper.call(block) }
}

class MyRidesRepositoryImpl @Inject constructor(
    private val api: ProfileApi,
    private val errorMapper: MapToSafeApiCall,
) : MyRidesRepository {

    override suspend fun page(
        tab: MyRidesTab,
        role: MyRidesRole,
        cursor: String?,
        limit: Int,
    ): RemoteOutcome<Page<RideSummary>> = withContext(Dispatchers.IO) {
        errorMapper.call {
            val page = when (tab) {
                MyRidesTab.SAVED -> api.savedRides(cursor, limit)
                MyRidesTab.UPCOMING -> api.myRides(role.toApi(), "UPCOMING", cursor, limit)
                MyRidesTab.PAST -> api.myRides(role.toApi(), "PAST", cursor, limit)
            }
            page.toDomain { it.toDomain() }
        }
    }
}

class NotificationSettingsRepositoryImpl @Inject constructor(
    private val api: ProfileApi,
    private val errorMapper: MapToSafeApiCall,
) : NotificationSettingsRepository {

    override suspend fun get(): RemoteOutcome<NotificationSettings> =
        withContext(Dispatchers.IO) { errorMapper.call { api.notificationSettings().toDomain() } }

    override suspend fun update(settings: NotificationSettings): RemoteOutcome<NotificationSettings> =
        withContext(Dispatchers.IO) {
            errorMapper.call {
                api.updateNotificationSettings(settings.toDto()).toDomain()
            }
        }
}

class AccountRepositoryImpl @Inject constructor(
    private val api: ProfileApi,
    private val errorMapper: MapToSafeApiCall,
) : AccountRepository {

    override suspend fun isPasswordSet(): RemoteOutcome<Boolean> =
        withContext(Dispatchers.IO) { errorMapper.call { api.passwordStatus().isPasswordSet } }

    override suspend fun setPassword(
        currentPassword: String?,
        newPassword: String
    ): RemoteOutcome<Unit> =
        withContext(Dispatchers.IO) {
            errorMapper.call {
                api.setPassword(
                    SetPasswordRequestDto(
                        currentPassword,
                        newPassword
                    )
                )
            }
        }

    override suspend fun deleteAccount(): RemoteOutcome<Unit> =
        withContext(Dispatchers.IO) { errorMapper.call { api.deleteMe() } }
}
