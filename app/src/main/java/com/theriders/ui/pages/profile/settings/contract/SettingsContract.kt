package com.theriders.ui.pages.profile.settings.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.profile.model.MyProfile

/**
 * Settings & account.
 *
 * @param passwordSet null until `GET /auth/password` answered ("Change" vs "Set a password").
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
) {
    val canSavePassword: Boolean
        get() = !isSavingPassword && newPassword.length >= MIN_PASSWORD &&
                (passwordSet != true || currentPassword.isNotEmpty())

    val isBusy: Boolean get() = isDeleting || isLoggingOut

    companion object {
        const val MIN_PASSWORD = 8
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
}

sealed interface SettingsResult : SettingsAction {
    data class ProfileChanged(val profile: MyProfile?) : SettingsResult
    data class PasswordStatusLoaded(val isSet: Boolean) : SettingsResult
    data object PasswordSaved : SettingsResult
    data class PasswordFailed(val error: RemoteError) : SettingsResult
    data object LoggedOut : SettingsResult
    data object Deleted : SettingsResult
    data class DeleteFailed(val error: RemoteError) : SettingsResult
}

sealed interface SettingsCommand {
    data class SavePassword(val current: String?, val new: String) : SettingsCommand
    data object Logout : SettingsCommand
    data object DeleteAccount : SettingsCommand
}

sealed interface SettingsEffect {
    data object Close : SettingsEffect
    data object OpenNotifications : SettingsEffect
    data object OpenEditProfile : SettingsEffect
    data object PasswordSaved : SettingsEffect

    /** Session is gone (logout or deleted account): leave for the login screen. */
    data class SignedOut(val accountDeleted: Boolean) : SettingsEffect
    data class ShowError(val error: RemoteError) : SettingsEffect
}
