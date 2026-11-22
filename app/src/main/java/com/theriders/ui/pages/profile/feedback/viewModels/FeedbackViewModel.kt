package com.theriders.ui.pages.profile.feedback.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.feedback.usecase.GetFeedbackConfigUseCase
import com.theriders.domain.feedback.usecase.GetMyRatingUseCase
import com.theriders.domain.feedback.usecase.RateAppUseCase
import com.theriders.domain.feedback.usecase.SendFeedbackReportUseCase
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.usecase.session.ObserveSessionStateUseCase
import com.theriders.ui.pages.profile.feedback.contract.FeedbackAction
import com.theriders.ui.pages.profile.feedback.contract.FeedbackCommand
import com.theriders.ui.pages.profile.feedback.contract.FeedbackEffect
import com.theriders.ui.pages.profile.feedback.contract.FeedbackIntent
import com.theriders.ui.pages.profile.feedback.contract.FeedbackResult
import com.theriders.ui.pages.profile.feedback.contract.FeedbackState
import com.theriders.ui.pages.profile.feedback.reducer.FeedbackReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface FeedbackViewModel {
    val uiState: StateFlow<FeedbackState>
    val effects: Flow<FeedbackEffect>
    fun handleIntent(intent: FeedbackIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: FeedbackReducer,
        private val observeSessionState: ObserveSessionStateUseCase,
        private val getFeedbackConfig: GetFeedbackConfigUseCase,
        private val getMyRating: GetMyRatingUseCase,
        private val rateApp: RateAppUseCase,
        private val sendReport: SendFeedbackReportUseCase,
    ) : ViewModel(), FeedbackViewModel {

        private val state = MutableStateFlow(FeedbackState())
        override val uiState: StateFlow<FeedbackState> = state.asStateFlow()

        private val effectChannel = Channel<FeedbackEffect>(Channel.BUFFERED)
        override val effects: Flow<FeedbackEffect> = effectChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                observeSessionState()
                    .map { it !is SessionState.LoggedIn }
                    .distinctUntilChanged()
                    .collect { dispatch(FeedbackResult.SessionChanged(it)) }
            }
        }

        override fun handleIntent(intent: FeedbackIntent) = dispatch(intent)

        private fun dispatch(action: FeedbackAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: FeedbackCommand) {
            when (command) {
                // Optional extra: without the config the contact row just stays hidden.
                FeedbackCommand.LoadConfig -> viewModelScope.launch {
                    (getFeedbackConfig() as? DomainResult.Success)?.let {
                        dispatch(
                            FeedbackResult.ConfigLoaded(
                                it.data
                            )
                        )
                    }
                }

                FeedbackCommand.LoadRating -> viewModelScope.launch {
                    dispatch(
                        when (val result = getMyRating()) {
                            is DomainResult.Success -> FeedbackResult.RatingLoaded(result.data)
                            is DomainResult.Failure -> FeedbackResult.RatingLoadFailed(result.error)
                        }
                    )
                }

                is FeedbackCommand.SaveRating -> viewModelScope.launch {
                    dispatch(
                        when (val result = rateApp(command.stars, command.comment)) {
                            is DomainResult.Success -> FeedbackResult.RatingSaved(result.data)
                            is DomainResult.Failure -> FeedbackResult.RatingSaveFailed(result.error)
                        }
                    )
                }

                is FeedbackCommand.SendReport -> viewModelScope.launch {
                    dispatch(
                        when (val result = sendReport(command.type, command.message)) {
                            is DomainResult.Success -> FeedbackResult.ReportSent(command.type)
                            is DomainResult.Failure -> FeedbackResult.ReportFailed(result.error)
                        }
                    )
                }
            }
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }
    }
}
