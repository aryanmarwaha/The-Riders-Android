package com.theriders.ui.pages.profile.rider.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.ride.RideSummary
import com.theriders.domain.profile.model.RiderProfile
import com.theriders.domain.profile.model.RiderStats

/** Another rider's public profile. [profile] null until loaded; stats and rides load alongside. */
data class RiderProfileState(
    val userId: String = "",
    val profile: RiderProfile? = null,
    val stats: RiderStats? = null,
    val upcomingRides: List<RideSummary>? = null,
    val isLoading: Boolean = false,
    val error: RemoteError? = null,
    /** "What these numbers mean" sheet. */
    val showStatsInfo: Boolean = false,
)

sealed interface RiderProfileAction

sealed interface RiderProfileIntent : RiderProfileAction {
    data class Opened(val userId: String) : RiderProfileIntent
    data object Retry : RiderProfileIntent
    data class RideClicked(val rideId: String) : RiderProfileIntent
    data object BackClicked : RiderProfileIntent
    data object StatsClicked : RiderProfileIntent
    data object StatsInfoDismissed : RiderProfileIntent
}

sealed interface RiderProfileResult : RiderProfileAction {
    data class ProfileLoaded(val profile: RiderProfile) : RiderProfileResult
    data class ProfileFailed(val error: RemoteError) : RiderProfileResult
    data class StatsLoaded(val stats: RiderStats) : RiderProfileResult
    data class RidesLoaded(val rides: List<RideSummary>) : RiderProfileResult
}

sealed interface RiderProfileCommand {
    data class Load(val userId: String) : RiderProfileCommand
}

sealed interface RiderProfileEffect {
    data class OpenRide(val rideId: String) : RiderProfileEffect
    data object Close : RiderProfileEffect
}
