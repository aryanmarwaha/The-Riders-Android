package com.theriders.ui.pages.profile.notifications.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.profile.model.NotificationSettings

/**
 * @param settings null until loaded.
 * @param systemBlocked the phone blocks notifications for the app (checked on every resume).
 */
data class NotificationSettingsState(
    val settings: NotificationSettings? = null,
    val systemBlocked: Boolean = false,
    val loadError: RemoteError? = null,
)

sealed interface NotificationSettingsAction

sealed interface NotificationSettingsIntent : NotificationSettingsAction {
    data class SystemPermissionChecked(val blocked: Boolean) : NotificationSettingsIntent
    data class ChatPushToggled(val on: Boolean) : NotificationSettingsIntent
    data class PreviewToggled(val on: Boolean) : NotificationSettingsIntent
    data object OpenSystemSettingsClicked : NotificationSettingsIntent
    data object Retry : NotificationSettingsIntent
    data object BackClicked : NotificationSettingsIntent
}

sealed interface NotificationSettingsResult : NotificationSettingsAction {
    data class Loaded(val settings: NotificationSettings) : NotificationSettingsResult
    data class LoadFailed(val error: RemoteError) : NotificationSettingsResult
    data class SaveFailed(val previous: NotificationSettings, val error: RemoteError) :
        NotificationSettingsResult
}

sealed interface NotificationSettingsCommand {
    data object Load : NotificationSettingsCommand
    data class Save(val settings: NotificationSettings, val previous: NotificationSettings) :
        NotificationSettingsCommand
}

sealed interface NotificationSettingsEffect {
    data object Close : NotificationSettingsEffect
    data object OpenSystemSettings : NotificationSettingsEffect
    data class ShowError(val error: RemoteError) : NotificationSettingsEffect
}
