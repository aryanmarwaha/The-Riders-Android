package com.theriders.ui.pages.login.viewModels

import android.annotation.SuppressLint
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.AuthResult
import com.theriders.domain.model.auth.OtpDispatch
import com.theriders.domain.model.feature.FeatureToggle
import com.theriders.domain.usecase.auth.IdentifyUseCase
import com.theriders.domain.usecase.auth.LoginWithPasswordUseCase
import com.theriders.domain.usecase.auth.RequestOtpUseCase
import com.theriders.domain.usecase.auth.ResendOtpUseCase
import com.theriders.domain.usecase.auth.SignInWithGoogleUseCase
import com.theriders.domain.usecase.auth.VerifyOtpUseCase
import com.theriders.domain.usecase.feature.IsFeatureEnabledUseCase
import com.theriders.domain.usecase.session.ContinueAsGuestUseCase
import com.theriders.ui.pages.login.contract.LoginAction
import com.theriders.ui.pages.login.contract.LoginCommand
import com.theriders.ui.pages.login.contract.LoginEffect
import com.theriders.ui.pages.login.contract.LoginIntent
import com.theriders.ui.pages.login.contract.LoginResult
import com.theriders.ui.pages.login.contract.LoginState
import com.theriders.ui.pages.login.reducer.LoginReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

interface LoginFlowViewModel {
    val uiState: StateFlow<LoginState>
    val effects: Flow<LoginEffect>
    fun handleIntent(intent: LoginIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: LoginReducer,
        private val identify: IdentifyUseCase,
        private val requestOtp: RequestOtpUseCase,
        private val resendOtp: ResendOtpUseCase,
        private val verifyOtp: VerifyOtpUseCase,
        private val loginWithPassword: LoginWithPasswordUseCase,
        private val signInWithGoogle: SignInWithGoogleUseCase,
        private val continueAsGuest: ContinueAsGuestUseCase,
        private val isFeatureEnabled: IsFeatureEnabledUseCase,
    ) : ViewModel(),
        LoginFlowViewModel {

        private val state = MutableStateFlow(LoginState())
        override val uiState: StateFlow<LoginState> = state.asStateFlow()

        private val effectChannel = Channel<LoginEffect>(Channel.BUFFERED)
        override val effects: Flow<LoginEffect> = effectChannel.receiveAsFlow()

        private var resendTimerJob: Job? = null

        init {
            // Flags are read once per login screen (this ViewModel lives as long as Routes.Login).
            execute(LoginCommand.LoadFeatureToggles)
        }

        override fun handleIntent(intent: LoginIntent) = dispatch(intent)

        /**
         * One step of the MVI loop: reducer → new state, one-shot effects, then side-effect commands (whose results
         * come back here as actions). Called on the main thread only (Compose callbacks, viewModelScope), so
         * reductions run strictly one after another.
         */
        private fun dispatch(action: LoginAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        /** Runs a side effect; its outcome is reported by calling [dispatch] with a result action. */
        private fun execute(command: LoginCommand) {
            when (command) {
                is LoginCommand.Identify -> launchAndDispatch {
                    when (val r = identify(command.type, command.rawInput, command.dialCode)) {
                        is DomainResult.Success -> LoginResult.IdentifySucceeded(r.data)
                        is DomainResult.Failure -> LoginResult.IdentifyFailed(r.error)
                    }
                }

                is LoginCommand.RequestOtp -> launchAndDispatch {
                    requestOtp(command.step1Token).toOtpResult(command.step1Token)
                }

                is LoginCommand.ResendOtp -> launchAndDispatch {
                    resendOtp(command.step1Token, command.channel).toOtpResult(command.step1Token)
                }

                is LoginCommand.VerifyOtp -> launchAndDispatch {
                    verifyOtp(
                        command.step1Token,
                        command.code
                    ).toLoginResult(LoginResult::OtpVerificationFailed)
                }

                is LoginCommand.VerifyPassword -> launchAndDispatch {
                    loginWithPassword(command.step1Token, command.password)
                        .toLoginResult(LoginResult::PasswordLoginFailed)
                }

                is LoginCommand.SignInWithGoogle -> launchAndDispatch {
                    signInWithGoogle(command.idToken).toLoginResult(LoginResult::GoogleLoginFailed)
                }

                is LoginCommand.StartResendTimer -> startResendTimer(command.seconds)

                LoginCommand.CancelResendTimer -> {
                    resendTimerJob?.cancel()
                    resendTimerJob = null
                }

                LoginCommand.ContinueAsGuest -> launchAndDispatch {
                    continueAsGuest()
                    LoginResult.GuestModeSaved
                }

                LoginCommand.LoadFeatureToggles -> launchAndDispatch {
                    LoginResult.FeatureTogglesLoaded(
                        phoneLoginEnabled = isFeatureEnabled(FeatureToggle.LOGIN_WITH_PHONE),
                    )
                }
            }
        }

        private fun startResendTimer(seconds: Int) {
            resendTimerJob?.cancel()
            resendTimerJob = viewModelScope.launch {
                for (left in seconds - 1 downTo 0) {
                    delay(ONE_SECOND_MILLIS.milliseconds)
                    dispatch(LoginResult.ResendTimerTicked(left))
                }
            }
        }

        private inline fun launchAndDispatch(crossinline block: suspend () -> LoginResult) {
            viewModelScope.launch(Dispatchers.Default) { dispatch(block()) }
        }

        private fun DomainResult<OtpDispatch, AuthError>.toOtpResult(step1Token: String): LoginResult =
            when (this) {
                is DomainResult.Success -> LoginResult.OtpSent(step1Token, data)
                is DomainResult.Failure -> LoginResult.OtpSendFailed(step1Token, error)
            }

        private inline fun DomainResult<AuthResult, AuthError>.toLoginResult(
            onFailure: (AuthError) -> LoginResult,
        ): LoginResult = when (this) {
            is DomainResult.Success -> LoginResult.LoginSucceeded(
                data.isNewUser,
                data.user.profileComplete
            )

            is DomainResult.Failure -> onFailure(error)
        }

        @SuppressLint("EmptySuperCall")
        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }

        private companion object {
            const val ONE_SECOND_MILLIS = 1_000L
        }
    }
}
