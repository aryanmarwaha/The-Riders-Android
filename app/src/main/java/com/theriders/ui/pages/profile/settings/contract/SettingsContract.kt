package com.theriders.ui.pages.profile.settings.contract

import com.theriders.domain.devoptions.model.DevUnlockResult
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.profile.model.MyProfile

/**
 * Settings & account.
 *
 * @param passwordSet null until `GET /auth/password` answered ("Change" vs "Set a password").
 * @param isGuest not logged in: only the app part (version, developer options) is shown.
 * @param sessionKnown / [devOptionsKnown] the first values arrived; nothing below the top bar is drawn before that,
 *        so the screen doesn't flash the member layout (or a late "Developer options" row) for a frame.
 * @param devOptionsAvailable the hidden "Developer options" row is shown (unlocked, or a debug build).
 * @param devAlwaysOn debug build: no tapping or password needed.
 * @param versionTaps taps on "App version" in the current streak (5 opens the password row).
 * @param tapsLeftHint "N more taps" under the list while a streak is going (from the 2nd tap).
 * @param devPassword typed in the unlock row; never saved.
 * @param devError last unlock outcome to explain (wrong / locked out / unavailable).
 */
data class SettingsState(
    val profile: MyProfile? = null,
    val passwordSet: Boolean? = null,
    val showPasswordForm: Boolean = false,
    val currentPassword: String = "",
    val newPassword: String = "",
    val isSavingPassword: Boolean = false,
    val confirmDelete: Boolean = false,
    val isDeleting: Boolean = false,
    val isLoggingOut: Boolean = false,
    val isGuest: Boolean = false,
    val sessionKnown: Boolean = false,
    val devOptionsKnown: Boolean = false,
    val devOptionsAvailable: Boolean = false,
    val devAlwaysOn: Boolean = false,
    val versionTaps: Int = 0,
    val lastVersionTapAt: Long = 0L,
    val tapsLeftHint: Int? = null,
    val devUnlockOpen: Boolean = false,
    val devPassword: String = "",
    val devUnlocking: Boolean = false,
    val devError: DevUnlockResult? = null,
) {
    val canSavePassword: Boolean
        get() = !isSavingPassword && newPassword.length >= MIN_PASSWORD &&
                (passwordSet != true || currentPassword.isNotEmpty())

    val isBusy: Boolean get() = isDeleting || isLoggingOut

    val isReady: Boolean get() = sessionKnown && devOptionsKnown

    companion object {
        const val MIN_PASSWORD = 8

        /** Taps on "App version" that open the developer options password row. */
        const val DEV_TAPS = 5

        /** A longer pause between taps starts the count again. */
        const val DEV_TAP_WINDOW_MS = 2_000L
    }
}

sealed interface SettingsAction

sealed interface SettingsIntent : SettingsAction {
    data object PasswordRowClicked : SettingsIntent
    data class CurrentPasswordChanged(val value: String) : SettingsIntent
    data class NewPasswordChanged(val value: String) : SettingsIntent
    data object SavePasswordClicked : SettingsIntent
    data object NotificationsClicked : SettingsIntent
    data object EditProfileClicked : SettingsIntent
    data object LogoutClicked : SettingsIntent
    data object DeleteClicked : SettingsIntent
    data object DeleteConfirmed : SettingsIntent
    data object DeleteDismissed : SettingsIntent
    data object BackClicked : SettingsIntent

    // ---------------------------------------------------------------- developer options
    /** [atMillis]: uptime of the tap, for the "taps close together" rule. */
    data class VersionTapped(val atMillis: Long) : SettingsIntent
    data class DevPasswordChanged(val value: String) : SettingsIntent
    data object DevUnlockSubmitted : SettingsIntent
    data object DevUnlockClosed : SettingsIntent
    data object DeveloperOptionsClicked : SettingsIntent
}

sealed interface SettingsResult : SettingsAction {
    data class ProfileChanged(val profile: MyProfile?) : SettingsResult
    data class PasswordStatusLoaded(val isSet: Boolean) : SettingsResult
    data object PasswordSaved : SettingsResult
    data class PasswordFailed(val error: RemoteError) : SettingsResult
    data object LoggedOut : SettingsResult
    data object Deleted : SettingsResult
    data class DeleteFailed(val error: RemoteError) : SettingsResult
    data class SessionChanged(val isGuest: Boolean) : SettingsResult
    data class DevOptionsChanged(val available: Boolean, val alwaysOn: Boolean) : SettingsResult
    data class DevUnlockFinished(val result: DevUnlockResult) : SettingsResult
}

sealed interface SettingsCommand {
    data class SavePassword(val current: String?, val new: String) : SettingsCommand
    data object Logout : SettingsCommand
    data object DeleteAccount : SettingsCommand
    data class UnlockDevOptions(val password: String) : SettingsCommand
}

sealed interface SettingsEffect {
    data object Close : SettingsEffect
    data object OpenNotifications : SettingsEffect
    data object OpenEditProfile : SettingsEffect
    data object PasswordSaved : SettingsEffect

    /** Session is gone (logout or deleted account): leave for the login screen. */
    data class SignedOut(val accountDeleted: Boolean) : SettingsEffect
    data class ShowError(val error: RemoteError) : SettingsEffect
    data object OpenDeveloperOptions : SettingsEffect

    /** Short toast, e.g. "Developer options unlocked". */
    data class ShowMessage(val messageRes: Int) : SettingsEffect
}
