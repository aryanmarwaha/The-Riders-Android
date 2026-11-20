package com.theriders.ui.pages.profile.garageBike.reducer

import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.profile.garageBike.contract.BikeField
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeAction
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeCommand
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeEffect
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeIntent
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeResult
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeState
import javax.inject.Inject

private typealias BikeReduction = Reduction<GarageBikeState, GarageBikeCommand, GarageBikeEffect>

class GarageBikeReducer @Inject constructor() :
    Reducer<GarageBikeState, GarageBikeAction, GarageBikeCommand, GarageBikeEffect> {

    override fun reduce(state: GarageBikeState, action: GarageBikeAction): BikeReduction =
        when (action) {
            // Switching type drops a style of the other type.
            is GarageBikeIntent.TypeSelected -> BikeReduction(
                state.copy(
                    type = action.type,
                    style = state.style?.takeIf { it.type == action.type })
            )

            is GarageBikeIntent.FieldChanged -> BikeReduction(
                when (action.field) {
                    BikeField.MAKE -> state.copy(make = action.value.take(GarageBikeState.MAKE_MAX))
                    BikeField.MODEL -> state.copy(model = action.value.take(GarageBikeState.MODEL_MAX))
                    BikeField.YEAR -> state.copy(year = action.value.filter(Char::isDigit).take(4))
                    BikeField.COLOUR -> state.copy(colour = action.value.take(GarageBikeState.COLOUR_MAX))
                }
            )

            is GarageBikeIntent.StyleSelected -> BikeReduction(
                state.copy(style = if (state.style == action.style) null else action.style)
            )

            is GarageBikeIntent.PrimaryToggled ->
                BikeReduction(if (state.wasPrimary) state else state.copy(primary = action.primary))

            GarageBikeIntent.SaveClicked ->
                if (!state.canSave) BikeReduction(state)
                else BikeReduction(
                    state.copy(isSaving = true),
                    commands = listOf(GarageBikeCommand.Save(state))
                )

            GarageBikeIntent.RemoveClicked ->
                if (state.isNew) BikeReduction(state) else BikeReduction(state.copy(confirmRemove = true))

            GarageBikeIntent.RemoveDismissed -> BikeReduction(state.copy(confirmRemove = false))

            GarageBikeIntent.RemoveConfirmed -> {
                val id = state.bikeId
                if (id == null || state.isRemoving) BikeReduction(state.copy(confirmRemove = false))
                else BikeReduction(
                    state.copy(confirmRemove = false, isRemoving = true),
                    commands = listOf(GarageBikeCommand.Remove(id)),
                )
            }

            GarageBikeIntent.BackClicked -> BikeReduction(
                state,
                effects = listOf(GarageBikeEffect.Close)
            )

            is GarageBikeResult.Loaded -> {
                val bike = action.bike
                BikeReduction(
                    if (bike == null) state.copy(
                        isLoading = false,
                        primary = action.isFirst,
                        wasPrimary = action.isFirst
                    )
                    else state.copy(
                        isLoading = false,
                        type = bike.type,
                        make = bike.make,
                        model = bike.model,
                        year = bike.year?.toString().orEmpty(),
                        colour = bike.colour.orEmpty(),
                        style = bike.style,
                        primary = bike.primary,
                        wasPrimary = bike.primary,
                    )
                )
            }

            is GarageBikeResult.LoadFailed -> BikeReduction(
                state.copy(isLoading = false),
                effects = listOf(GarageBikeEffect.ShowError(action.error), GarageBikeEffect.Close),
            )

            GarageBikeResult.Saved, GarageBikeResult.Removed ->
                BikeReduction(
                    state.copy(isSaving = false, isRemoving = false),
                    effects = listOf(GarageBikeEffect.Close)
                )

            is GarageBikeResult.SaveFailed ->
                BikeReduction(
                    state.copy(isSaving = false),
                    effects = listOf(GarageBikeEffect.ShowError(action.error))
                )

            is GarageBikeResult.RemoveFailed ->
                BikeReduction(
                    state.copy(isRemoving = false),
                    effects = listOf(GarageBikeEffect.ShowError(action.error))
                )
        }
}
