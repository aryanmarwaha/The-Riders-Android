package com.theriders.domain.profile.usecase

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.Page
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.profile.UserProfile
import com.theriders.domain.model.profile.Viewer
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.model.session.SessionState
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
import com.theriders.domain.repository.UserSessionRepository
import com.theriders.domain.usecase.session.LogoutUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/**
 * Who is using the app, as a stream: the session decides guest vs member, the local profile snapshot supplies the
 * details. Before the first `/users/me` fetch the member is described from the login session. Never fails and
 * never touches the network — call [RefreshMyProfileUseCase] to update the snapshot.
 */
class ObserveViewerUseCase @Inject constructor(
    private val sessions: UserSessionRepository,
    private val profiles: MyProfileRepository,
) {
    operator fun invoke(): Flow<Viewer> =
        combine(sessions.sessionState, profiles.observeMe()) { session, me ->
            when (session) {
                is SessionState.LoggedIn -> {
                    val snapshot = me?.takeIf { it.id == session.session.userId }
                    Viewer.Member(
                        snapshot?.toUserProfile() ?: UserProfile(
                            id = session.session.userId,
                            displayName = session.session.displayName,
                            firstName = null,
                            lastName = null,
                        )
                    )
                }

                SessionState.Guest, SessionState.LoggedOut -> Viewer.Guest
            }
        }.distinctUntilChanged()

    private fun MyProfile.toUserProfile() = UserProfile(
        id = id,
        displayName = displayName,
        firstName = firstName,
        lastName = lastName,
        username = username,
        homeCity = homeCity,
        avatarUrl = avatarUrl,
    )
}

/** The cached own profile (null for guests / before the first fetch). */
class ObserveMyProfileUseCase @Inject constructor(private val profiles: MyProfileRepository) {
    operator fun invoke(): Flow<MyProfile?> = profiles.observeMe()
}

/** Fetches `/users/me` into the snapshot (app start, pull-to-refresh, after login). Guests: no call. */
class RefreshMyProfileUseCase @Inject constructor(
    private val sessions: UserSessionRepository,
    private val profiles: MyProfileRepository,
) {
    suspend operator fun invoke(): RemoteOutcome<MyProfile>? =
        if (sessions.currentSession() == null) null else profiles.refresh()
}

class UpdateProfileUseCase @Inject constructor(private val profiles: MyProfileRepository) {
    suspend operator fun invoke(edit: ProfileEdit): RemoteOutcome<MyProfile> = profiles.update(edit)
}

class CheckUsernameUseCase @Inject constructor(private val profiles: MyProfileRepository) {
    suspend operator fun invoke(username: String): RemoteOutcome<UsernameCheck> =
        profiles.checkUsername(username)

    companion object {
        const val MIN = 3
        const val MAX = 20
        private val FORMAT = Regex("^[a-z0-9](?:[a-z0-9_.]*[a-z0-9])?$")

        /** Same rules as the backend; avoids a call for obviously invalid input. */
        fun normalize(raw: String): String = raw.trim().removePrefix("@").lowercase()

        fun isWellFormed(normalized: String): Boolean =
            normalized.length in MIN..MAX && FORMAT.matches(normalized) && ".." !in normalized
    }
}

/** Null [userId] = my own stats. */
class GetRiderStatsUseCase @Inject constructor(private val riders: RiderProfileRepository) {
    suspend operator fun invoke(userId: String?): RemoteOutcome<RiderStats> = riders.stats(userId)
}

class GetRiderProfileUseCase @Inject constructor(private val riders: RiderProfileRepository) {
    suspend operator fun invoke(userId: String): RemoteOutcome<RiderProfile> =
        riders.profile(userId)
}

class GetRiderUpcomingRidesUseCase @Inject constructor(private val riders: RiderProfileRepository) {
    suspend operator fun invoke(userId: String): RemoteOutcome<List<RideSummary>> =
        riders.upcomingRidesBy(userId, LIMIT)

    private companion object {
        const val LIMIT = 5
    }
}

class GetGarageUseCase @Inject constructor(private val garage: GarageRepository) {
    suspend operator fun invoke(): RemoteOutcome<List<Bike>> = garage.bikes()
}

/** Adds ([bikeId] null) or edits a bike. */
class SaveBikeUseCase @Inject constructor(private val garage: GarageRepository) {
    suspend operator fun invoke(bikeId: String?, draft: BikeDraft): RemoteOutcome<Bike> =
        if (bikeId == null) garage.add(draft) else garage.update(bikeId, draft)
}

class RemoveBikeUseCase @Inject constructor(private val garage: GarageRepository) {
    suspend operator fun invoke(bikeId: String): RemoteOutcome<Unit> = garage.remove(bikeId)
}

class GetMyRidesPageUseCase @Inject constructor(private val rides: MyRidesRepository) {
    suspend operator fun invoke(
        tab: MyRidesTab,
        role: MyRidesRole,
        cursor: String?
    ): RemoteOutcome<Page<RideSummary>> =
        rides.page(tab, role, cursor, PAGE_SIZE)

    private companion object {
        const val PAGE_SIZE = 20
    }
}

class GetNotificationSettingsUseCase @Inject constructor(private val settings: NotificationSettingsRepository) {
    suspend operator fun invoke(): RemoteOutcome<NotificationSettings> = settings.get()
}

class UpdateNotificationSettingsUseCase @Inject constructor(private val settings: NotificationSettingsRepository) {
    suspend operator fun invoke(value: NotificationSettings): RemoteOutcome<NotificationSettings> =
        settings.update(value)
}

class GetPasswordStatusUseCase @Inject constructor(private val account: AccountRepository) {
    suspend operator fun invoke(): RemoteOutcome<Boolean> = account.isPasswordSet()
}

class SetPasswordUseCase @Inject constructor(private val account: AccountRepository) {
    suspend operator fun invoke(
        currentPassword: String?,
        newPassword: String
    ): RemoteOutcome<Unit> =
        account.setPassword(currentPassword?.takeIf { it.isNotEmpty() }, newPassword)
}

/**
 * Deletes the account: server first (while the token is valid), then the same local clean-up as logout (push
 * unregistration, session — which also drops the profile snapshot).
 */
class DeleteAccountUseCase @Inject constructor(
    private val account: AccountRepository,
    private val logout: LogoutUseCase,
) {
    suspend operator fun invoke(): RemoteOutcome<Unit> {
        val result = account.deleteAccount()
        if (result is DomainResult.Success || (result as DomainResult.Failure).error == RemoteError.SessionExpired) {
            logout()
            return DomainResult.Success(Unit)
        }
        return result
    }
}
