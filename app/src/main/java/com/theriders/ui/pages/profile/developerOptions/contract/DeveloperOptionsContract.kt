package com.theriders.ui.pages.profile.developerOptions.contract

import com.theriders.domain.devoptions.model.AuthTokenInfo
import com.theriders.domain.devoptions.model.BuildInfo
import com.theriders.domain.devoptions.model.PushTokenInfo

/**
 * Developer options. Tokens stay masked until [showAuth] / [showPush]; nothing here is ever logged.
 *
 * @param auth null while loading.
 * @param alwaysOn debug build: no "Turn off".
 */
data class DeveloperOptionsState(
    val auth: AuthTokenInfo? = null,
    val push: PushTokenInfo? = null,
    val build: BuildInfo? = null,
    val showAuth: Boolean = false,
    val showPush: Boolean = false,
    val jsonExpanded: Boolean = false,
    val reRegistering: Boolean = false,
    val alwaysOn: Boolean = false,
)

sealed interface DeveloperOptionsAction

sealed interface DeveloperOptionsIntent : DeveloperOptionsAction {
    data object BackClicked : DeveloperOptionsIntent
    data object RefreshClicked : DeveloperOptionsIntent
    data object ToggleAuth : DeveloperOptionsIntent
    data object TogglePush : DeveloperOptionsIntent
    data object ToggleJson : DeveloperOptionsIntent
    data object CopyAuthClicked : DeveloperOptionsIntent
    data object CopyPushClicked : DeveloperOptionsIntent
    data object ReRegisterClicked : DeveloperOptionsIntent
    data object TurnOffClicked : DeveloperOptionsIntent
}

sealed interface DeveloperOptionsResult : DeveloperOptionsAction {
    data class Loaded(val auth: AuthTokenInfo, val push: PushTokenInfo, val build: BuildInfo) :
        DeveloperOptionsResult

    /** The flag changed (or [alwaysOn] is known); turned off → the screen closes. */
    data class AvailabilityChanged(val available: Boolean, val alwaysOn: Boolean) :
        DeveloperOptionsResult

    data object ReRegistered : DeveloperOptionsResult
}

sealed interface DeveloperOptionsCommand {
    data object Load : DeveloperOptionsCommand
    data object ReRegister : DeveloperOptionsCommand
    data object TurnOff : DeveloperOptionsCommand
}

sealed interface DeveloperOptionsEffect {
    data object Close : DeveloperOptionsEffect

    /**
     * Put [text] on the clipboard. [sensitive]: hidden from the clipboard preview, and cleared after
     * [clearAfterSeconds] if it is still there.
     */
    data class Copy(
        val text: String,
        val sensitive: Boolean,
        val clearAfterSeconds: Long?,
        val messageRes: Int,
    ) : DeveloperOptionsEffect

    data class ShowMessage(val messageRes: Int) : DeveloperOptionsEffect
}
