package com.theriders.ui.pages.profile.garage.reducer

import com.theriders.domain.model.common.RemoteError
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.profile.garage.contract.GarageAction
import com.theriders.ui.pages.profile.garage.contract.GarageCommand
import com.theriders.ui.pages.profile.garage.contract.GarageEffect
import com.theriders.ui.pages.profile.garage.contract.GarageIntent
import com.theriders.ui.pages.profile.garage.contract.GarageResult
import com.theriders.ui.pages.profile.garage.contract.GarageState
import javax.inject.Inject

private typealias GarageReduction = Reduction<GarageState, GarageCommand, GarageEffect>

class GarageReducer @Inject constructor() :
    Reducer<GarageState, GarageAction, GarageCommand, GarageEffect> {

    override fun reduce(state: GarageState, action: GarageAction): GarageReduction = when (action) {
        GarageIntent.Resumed, GarageIntent.Retry ->
            if (state.isLoading) GarageReduction(state)
            else GarageReduction(
                state.copy(isLoading = true, error = null),
                commands = listOf(GarageCommand.Load)
            )

        GarageIntent.AddClicked ->
            GarageReduction(
                state,
                effects = if (state.canAdd) listOf(GarageEffect.OpenBike(null)) else emptyList()
            )

        is GarageIntent.BikeClicked -> GarageReduction(
            state,
            effects = listOf(GarageEffect.OpenBike(action.bikeId))
        )

        GarageIntent.BackClicked -> GarageReduction(state, effects = listOf(GarageEffect.Close))
        is GarageResult.Loaded -> GarageReduction(
            state.copy(
                bikes = action.bikes,
                isLoading = false,
                error = null
            )
        )

        is GarageResult.Failed -> GarageReduction(
            state.copy(isLoading = false, error = action.error),
            effects = if (action.error == RemoteError.SessionExpired || action.error == RemoteError.LoginRequired) {
                listOf(GarageEffect.OpenLogin)
            } else emptyList(),
        )
    }
}
