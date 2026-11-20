package com.theriders.domain.profile.repository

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
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.flow.Flow

/**
 * The signed-in rider's profile. [observeMe] is the single local source for "me" (Home greeting, Profile tab,
 * Settings): a snapshot written on every successful fetch or edit and cleared with the session.
 */
interface MyProfileRepository {

    /** The cached snapshot; null until the first fetch after login (or for guests). */
    fun observeMe(): Flow<MyProfile?>

    /** `GET /users/me` → snapshot. */
    suspend fun refresh(): RemoteOutcome<MyProfile>

    /** Uploads new photos first, then saves the fields; the snapshot follows. */
    suspend fun update(edit: ProfileEdit): RemoteOutcome<MyProfile>

    suspend fun checkUsername(username: String): RemoteOutcome<UsernameCheck>
}

/** Public profiles and stats (`/users/{id}`, `/rides/stats`). */
interface RiderProfileRepository {

    suspend fun profile(userId: String): RemoteOutcome<RiderProfile>

    /** Null [userId] = mine. */
    suspend fun stats(userId: String?): RemoteOutcome<RiderStats>

    /** That rider's upcoming public rides (first page). */
    suspend fun upcomingRidesBy(userId: String, limit: Int): RemoteOutcome<List<RideSummary>>
}

/** `/users/me/vehicles`. Primary first. */
interface GarageRepository {

    suspend fun bikes(): RemoteOutcome<List<Bike>>

    suspend fun add(draft: BikeDraft): RemoteOutcome<Bike>

    suspend fun update(bikeId: String, draft: BikeDraft): RemoteOutcome<Bike>

    suspend fun remove(bikeId: String): RemoteOutcome<Unit>
}

/** My rides history and saved rides. */
interface MyRidesRepository {

    suspend fun page(
        tab: MyRidesTab,
        role: MyRidesRole,
        cursor: String?,
        limit: Int
    ): RemoteOutcome<Page<RideSummary>>
}

interface NotificationSettingsRepository {

    suspend fun get(): RemoteOutcome<NotificationSettings>

    suspend fun update(settings: NotificationSettings): RemoteOutcome<NotificationSettings>
}

/** Password status / change and account deletion. */
interface AccountRepository {

    suspend fun isPasswordSet(): RemoteOutcome<Boolean>

    /** [currentPassword] is required when a password is already set. */
    suspend fun setPassword(currentPassword: String?, newPassword: String): RemoteOutcome<Unit>

    /** Soft-deletes the account on the server. The caller clears the local session afterwards. */
    suspend fun deleteAccount(): RemoteOutcome<Unit>
}
