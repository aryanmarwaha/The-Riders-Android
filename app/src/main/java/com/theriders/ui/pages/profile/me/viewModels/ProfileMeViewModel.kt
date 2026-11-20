package com.theriders.ui.pages.profile.me.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.profile.usecase.GetGarageUseCase
import com.theriders.domain.profile.usecase.GetRiderStatsUseCase
import com.theriders.domain.profile.usecase.ObserveMyProfileUseCase
import com.theriders.domain.profile.usecase.RefreshMyProfileUseCase
import com.theriders.domain.usecase.session.LogoutUseCase
import com.theriders.domain.usecase.session.ObserveSessionStateUseCase
import com.theriders.ui.pages.profile.me.contract.ProfileMeAction
import com.theriders.ui.pages.profile.me.contract.ProfileMeCommand
import com.theriders.ui.pages.profile.me.contract.ProfileMeEffect
import com.theriders.ui.pages.profile.me.contract.ProfileMeIntent
import com.theriders.ui.pages.profile.me.contract.ProfileMeResult
import com.theriders.ui.pages.profile.me.contract.ProfileMeState
import com.theriders.ui.pages.profile.me.reducer.ProfileMeReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface ProfileMeViewModel {
    val uiState: StateFlow<ProfileMeState>
    val effects: Flow<ProfileMeEffect>
    fun handleIntent(intent: ProfileMeIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: ProfileMeReducer,
        private val observeSession: ObserveSessionStateUseCase,
        private val observeMyProfile: ObserveMyProfileUseCase,
        private val refreshMyProfile: RefreshMyProfileUseCase,
        private val getStats: GetRiderStatsUseCase,
        private val getGarage: GetGarageUseCase,
        private val logout: LogoutUseCase,
    ) : ViewModel(), ProfileMeViewModel {

        private val state = MutableStateFlow(ProfileMeState())
        override val uiState: StateFlow<ProfileMeState> = state.asStateFlow()

        private val effectChannel = Channel<ProfileMeEffect>(Channel.BUFFERED)
        override val effects: Flow<ProfileMeEffect> = effectChannel.receiveAsFlow()

        private var refreshJob: Job? = null

        init {
            viewModelScope.launch {
                combine(observeSession(), observeMyProfile()) { session, me ->
                    when (session) {
                        is SessionState.LoggedIn -> ProfileMeResult.ViewerChanged(
                            isGuest = false,
                            sessionUserId = session.session.userId,
                            sessionName = session.session.displayName,
                            profile = me?.takeIf { it.id == session.session.userId },
                        )

                        SessionState.Guest, SessionState.LoggedOut ->
                            ProfileMeResult.ViewerChanged(true, null, null, null)
                    }
                }.collect(::dispatch)
            }
        }

        override fun handleIntent(intent: ProfileMeIntent) = dispatch(intent)

        private fun dispatch(action: ProfileMeAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: ProfileMeCommand) {
            when (command) {
                ProfileMeCommand.Refresh -> {
                    refreshJob?.cancel()
                    refreshJob = viewModelScope.launch {
                        // Profile → snapshot (observed above); stats and garage come back as results.
                        val profile = async { refreshMyProfile() }
                        val stats = async { getStats(null) }
                        val garage = async { getGarage() }
                        var error: RemoteError? = null
                        when (val s = stats.await()) {
                            is DomainResult.Success -> dispatch(ProfileMeResult.StatsLoaded(s.data))
                            is DomainResult.Failure -> error = s.error
                        }
                        when (val g = garage.await()) {
                            is DomainResult.Success -> dispatch(ProfileMeResult.GarageLoaded(g.data.firstOrNull { it.primary }))
                            is DomainResult.Failure -> error = error ?: g.error
                        }
                        (profile.await() as? DomainResult.Failure)?.let {
                            error = error ?: it.error
                        }
                        dispatch(
                            error?.let(ProfileMeResult::RefreshFailed)
                                ?: ProfileMeResult.RefreshDone
                        )
                    }
                }

                ProfileMeCommand.ClearSession -> viewModelScope.launch { logout() }
            }
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }
    }
}
