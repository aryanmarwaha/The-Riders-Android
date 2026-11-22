package com.theriders.ui.pages.profile.settings.reducer

import com.theriders.R
import com.theriders.domain.devoptions.model.DevUnlockResult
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

            // ---------------------------------------------------------------- developer options
            is SettingsIntent.VersionTapped -> versionTapped(state, action.atMillis)

            is SettingsIntent.DevPasswordChanged ->
                SettingsReduction(
                    state.copy(
                        devPassword = action.value.take(MAX_PASSWORD),
                        devError = keepLockout(state.devError)
                    )
                )

            SettingsIntent.DevUnlockSubmitted ->
                if (state.devUnlocking || state.devPassword.isEmpty() || state.devError is DevUnlockResult.Unavailable) {
                    SettingsReduction(state)
                } else SettingsReduction(
                    state.copy(devUnlocking = true),
                    commands = listOf(SettingsCommand.UnlockDevOptions(state.devPassword)),
                )

            SettingsIntent.DevUnlockClosed ->
                SettingsReduction(
                    state.copy(
                        devUnlockOpen = false,
                        devPassword = "",
                        devError = keepLockout(state.devError)
                    )
                )

            SettingsIntent.DeveloperOptionsClicked ->
                if (!state.devOptionsAvailable) SettingsReduction(state)
                else SettingsReduction(state, effects = listOf(SettingsEffect.OpenDeveloperOptions))

            is SettingsResult.SessionChanged -> SettingsReduction(
                state.copy(
                    isGuest = action.isGuest,
                    sessionKnown = true,
                    showPasswordForm = state.showPasswordForm && !action.isGuest,
                )
            )

            is SettingsResult.DevOptionsChanged -> SettingsReduction(
                state.copy(
                    devOptionsAvailable = action.available,
                    devOptionsKnown = true,
                    devAlwaysOn = action.alwaysOn,
                    devUnlockOpen = state.devUnlockOpen && !action.available,
                )
            )

            is SettingsResult.DevUnlockFinished -> when (val result = action.result) {
                DevUnlockResult.Unlocked, DevUnlockResult.AlreadyOn -> SettingsReduction(
                    state.copy(
                        devUnlocking = false,
                        devUnlockOpen = false,
                        devPassword = "",
                        devError = null
                    ),
                    effects = listOf(SettingsEffect.ShowMessage(R.string.devopt_unlocked)),
                )

                // The typed password is cleared after every failed try.
                else -> SettingsReduction(
                    state.copy(
                        devUnlocking = false,
                        devPassword = "",
                        devError = result
                    )
                )
            }
        }

    /**
     * Release builds: 5 taps close together open the password row (a hint counts down from the 2nd tap).
     * Debug builds and already-unlocked phones just get a short message on the 5th tap.
     */
    private fun versionTapped(state: SettingsState, atMillis: Long): SettingsReduction {
        if (state.devUnlockOpen) return SettingsReduction(state)
        val inStreak =
            state.versionTaps > 0 && atMillis - state.lastVersionTapAt <= SettingsState.DEV_TAP_WINDOW_MS
        val taps = if (inStreak) state.versionTaps + 1 else 1
        if (taps < SettingsState.DEV_TAPS) {
            val hint =
                (SettingsState.DEV_TAPS - taps).takeIf { taps >= 2 && !state.devOptionsAvailable }
            return SettingsReduction(
                state.copy(
                    versionTaps = taps,
                    lastVersionTapAt = atMillis,
                    tapsLeftHint = hint
                )
            )
        }
        val reset = state.copy(versionTaps = 0, lastVersionTapAt = 0L, tapsLeftHint = null)
        return when {
            state.devAlwaysOn -> SettingsReduction(
                reset,
                effects = listOf(SettingsEffect.ShowMessage(R.string.devopt_always_on_debug))
            )

            state.devOptionsAvailable -> SettingsReduction(
                reset,
                effects = listOf(SettingsEffect.ShowMessage(R.string.devopt_already_on))
            )

            else -> SettingsReduction(reset.copy(devUnlockOpen = true, devPassword = ""))
        }
    }

    /** A running lockout stays visible while typing; other errors clear once the user edits the field. */
    private fun keepLockout(error: DevUnlockResult?): DevUnlockResult? =
        error.takeIf { it is DevUnlockResult.LockedOut || it is DevUnlockResult.Unavailable }

    private companion object {
        const val MAX_PASSWORD = 128
    }
}
