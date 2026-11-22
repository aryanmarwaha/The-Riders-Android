package com.theriders.ui.pages.profile.me.reducer

import com.theriders.domain.model.common.RemoteError
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.profile.me.contract.ProfileMeAction
import com.theriders.ui.pages.profile.me.contract.ProfileMeCommand
import com.theriders.ui.pages.profile.me.contract.ProfileMeEffect
import com.theriders.ui.pages.profile.me.contract.ProfileMeIntent
import com.theriders.ui.pages.profile.me.contract.ProfileMeResult
import com.theriders.ui.pages.profile.me.contract.ProfileMeState
import com.theriders.ui.pages.profile.me.contract.ViewerKind
import javax.inject.Inject

private typealias MeReduction = Reduction<ProfileMeState, ProfileMeCommand, ProfileMeEffect>

/** Profile tab. Profile details follow the local snapshot; stats and the garage are fetched on every visit. */
class ProfileMeReducer @Inject constructor() :
    Reducer<ProfileMeState, ProfileMeAction, ProfileMeCommand, ProfileMeEffect> {

    override fun reduce(state: ProfileMeState, action: ProfileMeAction): MeReduction =
        when (action) {
            ProfileMeIntent.Resumed -> refresh(state, visible = false)
            ProfileMeIntent.Refresh -> refresh(state, visible = true)
            ProfileMeIntent.LoginClicked -> MeReduction(
                state,
                effects = listOf(ProfileMeEffect.OpenLogin)
            )

            ProfileMeIntent.EditClicked -> memberOnly(state, ProfileMeEffect.OpenEdit)
            // Guests get Settings too (app settings and developer options; account rows are hidden there).
            ProfileMeIntent.SettingsClicked -> MeReduction(
                state,
                effects = listOf(ProfileMeEffect.OpenSettings)
            )

            // Everyone: the feedback screen sends guests to login first.
            ProfileMeIntent.FeedbackClicked -> MeReduction(
                state,
                effects = listOf(ProfileMeEffect.OpenFeedback)
            )
            ProfileMeIntent.GarageClicked -> memberOnly(state, ProfileMeEffect.OpenGarage)
            is ProfileMeIntent.MyRidesClicked -> memberOnly(
                state,
                ProfileMeEffect.OpenMyRides(action.tab)
            )

            ProfileMeIntent.StatsClicked -> MeReduction(state.copy(showStatsInfo = true))
            ProfileMeIntent.StatsInfoDismissed -> MeReduction(state.copy(showStatsInfo = false))
            is ProfileMeIntent.RiderClicked -> MeReduction(
                state.copy(showStatsInfo = false),
                effects = listOf(ProfileMeEffect.OpenRider(action.userId)),
            )

            is ProfileMeResult.ViewerChanged -> {
                val kind = if (action.isGuest) ViewerKind.GUEST else ViewerKind.MEMBER
                val becameMember = kind == ViewerKind.MEMBER && state.viewer != ViewerKind.MEMBER
                val next = state.copy(
                    viewer = kind,
                    sessionUserId = action.sessionUserId,
                    sessionName = action.sessionName,
                    profile = action.profile,
                    // A different (or no) account: forget the previous rider's numbers.
                    stats = if (action.sessionUserId == state.sessionUserId) state.stats else null,
                    primaryBike = if (action.sessionUserId == state.sessionUserId) state.primaryBike else null,
                    garageLoaded = action.sessionUserId == state.sessionUserId && state.garageLoaded,
                )
                if (becameMember) refresh(next, visible = false) else MeReduction(next)
            }

            is ProfileMeResult.StatsLoaded -> MeReduction(state.copy(stats = action.stats))
            is ProfileMeResult.GarageLoaded -> MeReduction(
                state.copy(
                    primaryBike = action.primary,
                    garageLoaded = true
                )
            )

            ProfileMeResult.RefreshDone -> MeReduction(state.copy(isRefreshing = false))
            is ProfileMeResult.RefreshFailed -> if (action.error == RemoteError.SessionExpired) {
                MeReduction(
                    state.copy(isRefreshing = false),
                    commands = listOf(ProfileMeCommand.ClearSession),
                    effects = listOf(ProfileMeEffect.OpenLogin),
                )
            } else {
                // Quiet refreshes (on resume) fail silently: the cached profile stays on screen.
                MeReduction(
                    state.copy(isRefreshing = false),
                    effects = if (state.isRefreshing) listOf(ProfileMeEffect.ShowError(action.error)) else emptyList(),
                )
            }
        }

    private fun refresh(state: ProfileMeState, visible: Boolean): MeReduction =
        if (state.viewer != ViewerKind.MEMBER) MeReduction(state.copy(isRefreshing = false))
        else MeReduction(
            state.copy(isRefreshing = visible || state.isRefreshing),
            commands = listOf(ProfileMeCommand.Refresh),
        )

    private fun memberOnly(state: ProfileMeState, effect: ProfileMeEffect): MeReduction =
        MeReduction(
            state,
            effects = listOf(if (state.viewer == ViewerKind.MEMBER) effect else ProfileMeEffect.OpenLogin)
        )
}
