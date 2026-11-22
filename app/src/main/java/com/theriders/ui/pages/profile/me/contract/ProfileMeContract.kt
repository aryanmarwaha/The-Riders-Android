package com.theriders.ui.pages.profile.me.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.profile.model.Bike
import com.theriders.domain.profile.model.MyProfile
import com.theriders.domain.profile.model.MyRidesTab
import com.theriders.domain.profile.model.RiderStats

/**
 * Profile tab ("you").
 *
 * @param profile the local snapshot; null for guests and until the first fetch.
 * @param sessionUserId / [sessionName] describe a member before the snapshot exists.
 * @param stats null until loaded (dashes are shown).
 * @param primaryBike null = empty garage once [garageLoaded].
 */
data class ProfileMeState(
    val viewer: ViewerKind = ViewerKind.LOADING,
    val sessionUserId: String? = null,
    val sessionName: String? = null,
    val profile: MyProfile? = null,
    val stats: RiderStats? = null,
    val primaryBike: Bike? = null,
    val garageLoaded: Boolean = false,
    val isRefreshing: Boolean = false,
    val showStatsInfo: Boolean = false,
)

enum class ViewerKind { LOADING, GUEST, MEMBER }

sealed interface ProfileMeAction

sealed interface ProfileMeIntent : ProfileMeAction {
    /** Screen became visible again (back from edit / garage): refresh quietly. */
    data object Resumed : ProfileMeIntent
    data object Refresh : ProfileMeIntent
    data object LoginClicked : ProfileMeIntent
    data object EditClicked : ProfileMeIntent
    data object SettingsClicked : ProfileMeIntent

    /** Feedback needs a login; the feedback screen itself sends guests to login first. */
    data object FeedbackClicked : ProfileMeIntent
    data object GarageClicked : ProfileMeIntent
    data class MyRidesClicked(val tab: MyRidesTab) : ProfileMeIntent
    data object StatsClicked : ProfileMeIntent
    data object StatsInfoDismissed : ProfileMeIntent
    data class RiderClicked(val userId: String) : ProfileMeIntent
}

sealed interface ProfileMeResult : ProfileMeAction {
    data class ViewerChanged(
        val isGuest: Boolean,
        val sessionUserId: String?,
        val sessionName: String?,
        val profile: MyProfile?,
    ) : ProfileMeResult

    data class StatsLoaded(val stats: RiderStats) : ProfileMeResult
    data class GarageLoaded(val primary: Bike?) : ProfileMeResult
    data class RefreshFailed(val error: RemoteError) : ProfileMeResult
    data object RefreshDone : ProfileMeResult
}

sealed interface ProfileMeCommand {
    data object Refresh : ProfileMeCommand
    data object ClearSession : ProfileMeCommand
}

sealed interface ProfileMeEffect {
    data object OpenLogin : ProfileMeEffect
    data object OpenEdit : ProfileMeEffect
    data object OpenSettings : ProfileMeEffect
    data object OpenFeedback : ProfileMeEffect
    data object OpenGarage : ProfileMeEffect
    data class OpenMyRides(val tab: MyRidesTab) : ProfileMeEffect
    data class OpenRider(val userId: String) : ProfileMeEffect
    data class ShowError(val error: RemoteError) : ProfileMeEffect
}
