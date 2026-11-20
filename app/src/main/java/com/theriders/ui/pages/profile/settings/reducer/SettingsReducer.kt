package com.theriders.ui.pages.profile.settings.reducer

import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.profile.settings.contract.SettingsAction
import com.theriders.ui.pages.profile.settings.contract.SettingsCommand
import com.theriders.ui.pages.profile.settings.contract.SettingsEffect
import com.theriders.ui.pages.profile.settings.contract.SettingsIntent
import com.theriders.ui.pages.profile.settings.contract.SettingsResult
import com.theriders.ui.pages.profile.settings.contract.SettingsState
import javax.inject.Inject

private typealias SettingsReduction = Reduction<SettingsState, SettingsCommand, SettingsEffect>

class SettingsReducer @Inject constructor() :
    Reducer<SettingsState, SettingsAction, SettingsCommand, SettingsEffect> {

    override fun reduce(state: SettingsState, action: SettingsAction): SettingsReduction =
        when (action) {
            SettingsIntent.PasswordRowClicked ->
                if (state.passwordSet == null) SettingsReduction(state)
                else SettingsReduction(
                    state.copy(
                        showPasswordForm = !state.showPasswordForm,
                        currentPassword = "",
                        newPassword = ""
                    )
                )

            is SettingsIntent.CurrentPasswordChanged -> SettingsReduction(
                state.copy(
                    currentPassword = action.value.take(
                        MAX_PASSWORD
                    )
                )
            )

            is SettingsIntent.NewPasswordChanged -> SettingsReduction(
                state.copy(
                    newPassword = action.value.take(
                        MAX_PASSWORD
                    )
                )
            )

            SettingsIntent.SavePasswordClicked ->
                if (!state.canSavePassword) SettingsReduction(state)
                else SettingsReduction(
                    state.copy(isSavingPassword = true),
                    commands = listOf(
                        SettingsCommand.SavePassword(
                            current = state.currentPassword.takeIf { state.passwordSet == true },
                            new = state.newPassword,
                        )
                    ),
                )

            SettingsIntent.NotificationsClicked -> SettingsReduction(
                state,
                effects = listOf(SettingsEffect.OpenNotifications)
            )

            SettingsIntent.EditProfileClicked -> SettingsReduction(
                state,
                effects = listOf(SettingsEffect.OpenEditProfile)
            )

            SettingsIntent.LogoutClicked ->
                if (state.isBusy) SettingsReduction(state)
                else SettingsReduction(
                    state.copy(isLoggingOut = true),
                    commands = listOf(SettingsCommand.Logout)
                )

            SettingsIntent.DeleteClicked -> if (state.isBusy) SettingsReduction(state) else SettingsReduction(
                state.copy(confirmDelete = true)
            )

            SettingsIntent.DeleteDismissed -> SettingsReduction(state.copy(confirmDelete = false))
            SettingsIntent.DeleteConfirmed ->
                if (state.isBusy) SettingsReduction(state.copy(confirmDelete = false))
                else SettingsReduction(
                    state.copy(confirmDelete = false, isDeleting = true),
                    commands = listOf(SettingsCommand.DeleteAccount)
                )

            SettingsIntent.BackClicked -> SettingsReduction(
                state,
                effects = listOf(SettingsEffect.Close)
            )

            is SettingsResult.ProfileChanged -> SettingsReduction(state.copy(profile = action.profile))
            is SettingsResult.PasswordStatusLoaded -> SettingsReduction(state.copy(passwordSet = action.isSet))
            SettingsResult.PasswordSaved -> SettingsReduction(
                state.copy(
                    isSavingPassword = false,
                    showPasswordForm = false,
                    passwordSet = true,
                    currentPassword = "",
                    newPassword = ""
                ),
                effects = listOf(SettingsEffect.PasswordSaved),
            )

            is SettingsResult.PasswordFailed ->
                SettingsReduction(
                    state.copy(isSavingPassword = false),
                    effects = listOf(SettingsEffect.ShowError(action.error))
                )

            SettingsResult.LoggedOut ->
                SettingsReduction(
                    state.copy(isLoggingOut = false),
                    effects = listOf(SettingsEffect.SignedOut(accountDeleted = false))
                )

            SettingsResult.Deleted ->
                SettingsReduction(
                    state.copy(isDeleting = false),
                    effects = listOf(SettingsEffect.SignedOut(accountDeleted = true))
                )

            is SettingsResult.DeleteFailed ->
                SettingsReduction(
                    state.copy(isDeleting = false),
                    effects = listOf(SettingsEffect.ShowError(action.error))
                )
        }

    private companion object {
        const val MAX_PASSWORD = 128
    }
}
