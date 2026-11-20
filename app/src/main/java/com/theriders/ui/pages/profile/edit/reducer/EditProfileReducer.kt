package com.theriders.ui.pages.profile.edit.reducer

import com.theriders.domain.profile.usecase.CheckUsernameUseCase
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.profile.edit.contract.EditField
import com.theriders.ui.pages.profile.edit.contract.EditProfileAction
import com.theriders.ui.pages.profile.edit.contract.EditProfileCommand
import com.theriders.ui.pages.profile.edit.contract.EditProfileEffect
import com.theriders.ui.pages.profile.edit.contract.EditProfileIntent
import com.theriders.ui.pages.profile.edit.contract.EditProfileResult
import com.theriders.ui.pages.profile.edit.contract.EditProfileState
import com.theriders.ui.pages.profile.edit.contract.UsernameStatus
import javax.inject.Inject

private typealias EditReduction = Reduction<EditProfileState, EditProfileCommand, EditProfileEffect>

/** Edit profile form: field limits, username check (debounced by the ViewModel), save. */
class EditProfileReducer @Inject constructor() :
    Reducer<EditProfileState, EditProfileAction, EditProfileCommand, EditProfileEffect> {

    override fun reduce(state: EditProfileState, action: EditProfileAction): EditReduction =
        when (action) {
            is EditProfileIntent.FieldChanged -> fieldChanged(state, action.field, action.value)
            is EditProfileIntent.AvatarPicked -> EditReduction(
                state.copy(
                    newAvatarUri = action.uri,
                    removeAvatar = false
                )
            )

            is EditProfileIntent.CoverPicked -> EditReduction(
                state.copy(
                    newCoverUri = action.uri,
                    removeCover = false
                )
            )

            EditProfileIntent.AvatarRemoved -> EditReduction(
                state.copy(
                    newAvatarUri = null,
                    removeAvatar = state.original?.avatarKey != null
                )
            )

            EditProfileIntent.CoverRemoved -> EditReduction(
                state.copy(
                    newCoverUri = null,
                    removeCover = state.original?.coverKey != null
                )
            )

            EditProfileIntent.SaveClicked ->
                if (!state.canSave) EditReduction(state)
                else EditReduction(
                    state.copy(isSaving = true),
                    commands = listOf(EditProfileCommand.Save(state))
                )

            EditProfileIntent.BackClicked -> EditReduction(
                state,
                effects = listOf(EditProfileEffect.Close)
            )

            is EditProfileResult.Loaded -> {
                val p = action.profile
                EditReduction(
                    state.copy(
                        original = p,
                        displayName = p.displayName.orEmpty(),
                        firstName = p.firstName.orEmpty(),
                        lastName = p.lastName.orEmpty(),
                        username = p.username.orEmpty(),
                        homeCity = p.homeCity.orEmpty(),
                        bio = p.bio.orEmpty(),
                        usernameStatus = UsernameStatus.UNCHANGED,
                    )
                )
            }

            is EditProfileResult.LoadFailed -> EditReduction(
                state,
                effects = listOf(
                    EditProfileEffect.ShowError(action.error),
                    EditProfileEffect.Close
                ),
            )

            // Answers for a value the rider already changed are dropped.
            is EditProfileResult.UsernameChecked ->
                if (CheckUsernameUseCase.normalize(state.username) != action.username) EditReduction(
                    state
                )
                else EditReduction(state.copy(usernameStatus = action.status))

            is EditProfileResult.Saved -> EditReduction(
                state.copy(
                    isSaving = false,
                    original = action.profile,
                    newAvatarUri = null,
                    newCoverUri = null,
                    removeAvatar = false,
                    removeCover = false
                ),
                effects = listOf(EditProfileEffect.Saved),
            )

            is EditProfileResult.SaveFailed -> EditReduction(
                state.copy(
                    isSaving = false,
                    usernameStatus = when ((action.error as? com.theriders.domain.model.common.RemoteError.Unknown)?.code) {
                        "USERNAME_TAKEN" -> UsernameStatus.TAKEN
                        "INVALID_USERNAME" -> UsernameStatus.INVALID
                        else -> state.usernameStatus
                    },
                ),
                effects = listOf(EditProfileEffect.ShowError(action.error)),
            )
        }

    private fun fieldChanged(
        state: EditProfileState,
        field: EditField,
        value: String
    ): EditReduction = when (field) {
        EditField.DISPLAY_NAME -> EditReduction(state.copy(displayName = value.take(EditProfileState.NAME_MAX)))
        EditField.FIRST_NAME -> EditReduction(state.copy(firstName = value.take(EditProfileState.NAME_MAX)))
        EditField.LAST_NAME -> EditReduction(state.copy(lastName = value.take(EditProfileState.NAME_MAX)))
        EditField.HOME_CITY -> EditReduction(state.copy(homeCity = value.take(EditProfileState.CITY_MAX)))
        EditField.BIO -> EditReduction(state.copy(bio = value.take(EditProfileState.BIO_MAX)))
        EditField.USERNAME -> {
            val typed = value.replace(" ", "").take(CheckUsernameUseCase.MAX + 1)
            val normalized = CheckUsernameUseCase.normalize(typed)
            val next = state.copy(username = typed)
            when {
                normalized.isEmpty() -> EditReduction(
                    next.copy(usernameStatus = if (state.original?.username == null) UsernameStatus.UNCHANGED else UsernameStatus.EMPTY),
                    commands = listOf(EditProfileCommand.CancelUsernameCheck),
                )

                normalized == state.original?.username -> EditReduction(
                    next.copy(usernameStatus = UsernameStatus.UNCHANGED),
                    commands = listOf(EditProfileCommand.CancelUsernameCheck),
                )

                !CheckUsernameUseCase.isWellFormed(normalized) -> EditReduction(
                    next.copy(usernameStatus = UsernameStatus.INVALID),
                    commands = listOf(EditProfileCommand.CancelUsernameCheck),
                )

                else -> EditReduction(
                    next.copy(usernameStatus = UsernameStatus.CHECKING),
                    commands = listOf(EditProfileCommand.CheckUsername(normalized)),
                )
            }
        }
    }
}
