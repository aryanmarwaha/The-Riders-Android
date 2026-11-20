package com.theriders.ui.pages.profile.garageBike.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.profile.model.Bike
import com.theriders.domain.profile.model.BikeStyle
import com.theriders.domain.profile.model.BikeType
import java.time.Year

/** Add ([bikeId] null) or edit a bike. [year] is the typed text. */
data class GarageBikeState(
    val bikeId: String? = null,
    val isLoading: Boolean = false,
    val type: BikeType = BikeType.MOTORCYCLE,
    val make: String = "",
    val model: String = "",
    val year: String = "",
    val colour: String = "",
    val style: BikeStyle? = null,
    val primary: Boolean = false,
    /** The bike was primary when opened: it can't be "un-primaried" here (pick another bike instead). */
    val wasPrimary: Boolean = false,
    val isSaving: Boolean = false,
    val isRemoving: Boolean = false,
    val confirmRemove: Boolean = false,
) {
    val isNew: Boolean get() = bikeId == null

    val yearValue: Int? get() = year.trim().toIntOrNull()

    val yearValid: Boolean
        get() = year.isBlank() || (yearValue != null && yearValue!! in MIN_YEAR..(Year.now().value + 1))

    val canSave: Boolean
        get() = !isLoading && !isSaving && !isRemoving && make.isNotBlank() && model.isNotBlank() && yearValid

    companion object {
        const val MIN_YEAR = 1950
        const val MAKE_MAX = 40
        const val MODEL_MAX = 60
        const val COLOUR_MAX = 30
    }
}

enum class BikeField { MAKE, MODEL, YEAR, COLOUR }

sealed interface GarageBikeAction

sealed interface GarageBikeIntent : GarageBikeAction {
    data class TypeSelected(val type: BikeType) : GarageBikeIntent
    data class FieldChanged(val field: BikeField, val value: String) : GarageBikeIntent
    data class StyleSelected(val style: BikeStyle) : GarageBikeIntent
    data class PrimaryToggled(val primary: Boolean) : GarageBikeIntent
    data object SaveClicked : GarageBikeIntent
    data object RemoveClicked : GarageBikeIntent
    data object RemoveConfirmed : GarageBikeIntent
    data object RemoveDismissed : GarageBikeIntent
    data object BackClicked : GarageBikeIntent
}

sealed interface GarageBikeResult : GarageBikeAction {
    data class Loaded(val bike: Bike?, val isFirst: Boolean) : GarageBikeResult
    data class LoadFailed(val error: RemoteError) : GarageBikeResult
    data object Saved : GarageBikeResult
    data class SaveFailed(val error: RemoteError) : GarageBikeResult
    data object Removed : GarageBikeResult
    data class RemoveFailed(val error: RemoteError) : GarageBikeResult
}

sealed interface GarageBikeCommand {
    data class Save(val state: GarageBikeState) : GarageBikeCommand
    data class Remove(val bikeId: String) : GarageBikeCommand
}

sealed interface GarageBikeEffect {
    data object Close : GarageBikeEffect
    data class ShowError(val error: RemoteError) : GarageBikeEffect
}
