package com.theriders.ui.pages.profile.garage.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.profile.model.Bike

/** @param bikes null until the first load answered. */
data class GarageState(
    val bikes: List<Bike>? = null,
    val isLoading: Boolean = false,
    val error: RemoteError? = null,
) {
    val canAdd: Boolean get() = (bikes?.size ?: 0) < MAX_BIKES

    companion object {
        const val MAX_BIKES = 10
    }
}

sealed interface GarageAction

sealed interface GarageIntent : GarageAction {
    /** Shown or shown again (back from the bike editor). */
    data object Resumed : GarageIntent
    data object Retry : GarageIntent
    data object AddClicked : GarageIntent
    data class BikeClicked(val bikeId: String) : GarageIntent
    data object BackClicked : GarageIntent
}

sealed interface GarageResult : GarageAction {
    data class Loaded(val bikes: List<Bike>) : GarageResult
    data class Failed(val error: RemoteError) : GarageResult
}

sealed interface GarageCommand {
    data object Load : GarageCommand
}

sealed interface GarageEffect {
    data class OpenBike(val bikeId: String?) : GarageEffect
    data object Close : GarageEffect
    data object OpenLogin : GarageEffect
}
