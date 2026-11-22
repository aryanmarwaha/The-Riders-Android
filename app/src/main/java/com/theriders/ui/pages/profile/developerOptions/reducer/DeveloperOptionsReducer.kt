package com.theriders.ui.pages.profile.developerOptions.reducer

import com.theriders.R
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsAction
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsCommand
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsEffect
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsIntent
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsResult
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsState
import javax.inject.Inject

private typealias DevReduction = Reduction<DeveloperOptionsState, DeveloperOptionsCommand, DeveloperOptionsEffect>

class DeveloperOptionsReducer @Inject constructor() :
    Reducer<DeveloperOptionsState, DeveloperOptionsAction, DeveloperOptionsCommand, DeveloperOptionsEffect> {

    override fun reduce(
        state: DeveloperOptionsState,
        action: DeveloperOptionsAction
    ): DevReduction = when (action) {
        DeveloperOptionsIntent.BackClicked -> DevReduction(
            state,
            effects = listOf(DeveloperOptionsEffect.Close)
        )

        DeveloperOptionsIntent.RefreshClicked -> DevReduction(
            state,
            commands = listOf(DeveloperOptionsCommand.Load)
        )

        DeveloperOptionsIntent.ToggleAuth -> DevReduction(state.copy(showAuth = !state.showAuth))

        DeveloperOptionsIntent.TogglePush -> DevReduction(state.copy(showPush = !state.showPush))

        DeveloperOptionsIntent.ToggleJson -> DevReduction(state.copy(jsonExpanded = !state.jsonExpanded))

        DeveloperOptionsIntent.CopyAuthClicked -> {
            val token = state.auth?.raw
            if (token == null) DevReduction(state)
            else DevReduction(
                state,
                effects = listOf(
                    DeveloperOptionsEffect.Copy(
                        token,
                        sensitive = true,
                        clearAfterSeconds = AUTH_CLIPBOARD_SECONDS,
                        messageRes = R.string.devopt_auth_copied,
                    )
                ),
            )
        }

        DeveloperOptionsIntent.CopyPushClicked -> {
            val token = state.push?.token
            if (token == null) DevReduction(state)
            else DevReduction(
                state,
                effects = listOf(
                    DeveloperOptionsEffect.Copy(
                        token,
                        sensitive = true,
                        clearAfterSeconds = null,
                        messageRes = R.string.devopt_push_copied
                    )
                ),
            )
        }

        DeveloperOptionsIntent.ReRegisterClicked ->
            if (state.reRegistering) DevReduction(state)
            else DevReduction(
                state.copy(reRegistering = true),
                commands = listOf(DeveloperOptionsCommand.ReRegister)
            )

        DeveloperOptionsIntent.TurnOffClicked ->
            if (state.alwaysOn) DevReduction(state)
            else DevReduction(state, commands = listOf(DeveloperOptionsCommand.TurnOff))

        is DeveloperOptionsResult.Loaded -> DevReduction(
            state.copy(
                auth = action.auth,
                push = action.push,
                build = action.build
            )
        )

        is DeveloperOptionsResult.AvailabilityChanged ->
            if (!action.available) DevReduction(
                state,
                effects = listOf(
                    DeveloperOptionsEffect.ShowMessage(R.string.devopt_turned_off),
                    DeveloperOptionsEffect.Close,
                ),
            )
            else DevReduction(state.copy(alwaysOn = action.alwaysOn))

        DeveloperOptionsResult.ReRegistered -> DevReduction(
            state.copy(reRegistering = false),
            effects = listOf(DeveloperOptionsEffect.ShowMessage(R.string.devopt_reregistered)),
            commands = listOf(DeveloperOptionsCommand.Load),
        )
    }

    private companion object {
        const val AUTH_CLIPBOARD_SECONDS = 60L
    }
}
