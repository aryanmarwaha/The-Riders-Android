package com.theriders.ui.pages.profile.notifications.reducer

import com.theriders.domain.profile.model.NotificationSettings
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsAction
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsCommand
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsEffect
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsIntent
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsResult
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsState
import javax.inject.Inject

private typealias NotifReduction = Reduction<NotificationSettingsState, NotificationSettingsCommand, NotificationSettingsEffect>

/** Toggles save immediately (optimistic) and roll back if the server refuses. */
class NotificationSettingsReducer @Inject constructor() :
    Reducer<NotificationSettingsState, NotificationSettingsAction, NotificationSettingsCommand, NotificationSettingsEffect> {

    override fun reduce(
        state: NotificationSettingsState,
        action: NotificationSettingsAction
    ): NotifReduction = when (action) {
        is NotificationSettingsIntent.SystemPermissionChecked -> NotifReduction(
            state.copy(
                systemBlocked = action.blocked
            )
        )

        is NotificationSettingsIntent.ChatPushToggled -> toggle(state) { it.copy(chatPush = action.on) }
        is NotificationSettingsIntent.PreviewToggled -> toggle(state) { it.copy(showPreview = action.on) }
        NotificationSettingsIntent.OpenSystemSettingsClicked ->
            NotifReduction(state, effects = listOf(NotificationSettingsEffect.OpenSystemSettings))

        NotificationSettingsIntent.Retry ->
            NotifReduction(
                state.copy(loadError = null),
                commands = listOf(NotificationSettingsCommand.Load)
            )

        NotificationSettingsIntent.BackClicked -> NotifReduction(
            state,
            effects = listOf(NotificationSettingsEffect.Close)
        )

        is NotificationSettingsResult.Loaded -> NotifReduction(
            state.copy(
                settings = action.settings,
                loadError = null
            )
        )

        is NotificationSettingsResult.LoadFailed -> NotifReduction(state.copy(loadError = action.error))
        is NotificationSettingsResult.SaveFailed -> NotifReduction(
            state.copy(settings = action.previous),
            effects = listOf(NotificationSettingsEffect.ShowError(action.error)),
        )
    }

    private fun toggle(
        state: NotificationSettingsState,
        change: (NotificationSettings) -> NotificationSettings
    ): NotifReduction {
        val current = state.settings ?: return NotifReduction(state)
        val next = change(current)
        if (next == current) return NotifReduction(state)
        return NotifReduction(
            state.copy(settings = next),
            commands = listOf(NotificationSettingsCommand.Save(next, current))
        )
    }
}
