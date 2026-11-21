package com.theriders.ui.pages.profile.rider.reducer

import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.profile.rider.contract.RiderProfileAction
import com.theriders.ui.pages.profile.rider.contract.RiderProfileCommand
import com.theriders.ui.pages.profile.rider.contract.RiderProfileEffect
import com.theriders.ui.pages.profile.rider.contract.RiderProfileIntent
import com.theriders.ui.pages.profile.rider.contract.RiderProfileResult
import com.theriders.ui.pages.profile.rider.contract.RiderProfileState
import javax.inject.Inject

private typealias RiderReduction = Reduction<RiderProfileState, RiderProfileCommand, RiderProfileEffect>

class RiderProfileReducer @Inject constructor() :
    Reducer<RiderProfileState, RiderProfileAction, RiderProfileCommand, RiderProfileEffect> {

    override fun reduce(state: RiderProfileState, action: RiderProfileAction): RiderReduction =
        when (action) {
            is RiderProfileIntent.Opened -> RiderReduction(
                state.copy(userId = action.userId, isLoading = true, error = null),
                commands = listOf(RiderProfileCommand.Load(action.userId)),
            )

            RiderProfileIntent.Retry ->
                if (state.isLoading) RiderReduction(state)
                else RiderReduction(
                    state.copy(isLoading = true, error = null),
                    commands = listOf(RiderProfileCommand.Load(state.userId))
                )

            is RiderProfileIntent.RideClicked -> RiderReduction(
                state,
                effects = listOf(RiderProfileEffect.OpenRide(action.rideId))
            )

            RiderProfileIntent.StatsClicked -> RiderReduction(state.copy(showStatsInfo = true))
            RiderProfileIntent.StatsInfoDismissed -> RiderReduction(state.copy(showStatsInfo = false))

            RiderProfileIntent.BackClicked -> RiderReduction(
                state,
                effects = listOf(RiderProfileEffect.Close)
            )

            is RiderProfileResult.ProfileLoaded -> RiderReduction(
                state.copy(
                    profile = action.profile,
                    isLoading = false
                )
            )

            is RiderProfileResult.ProfileFailed -> RiderReduction(
                state.copy(
                    isLoading = false,
                    error = action.error
                )
            )

            is RiderProfileResult.StatsLoaded -> RiderReduction(state.copy(stats = action.stats))
            is RiderProfileResult.RidesLoaded -> RiderReduction(state.copy(upcomingRides = action.rides))
        }
}
