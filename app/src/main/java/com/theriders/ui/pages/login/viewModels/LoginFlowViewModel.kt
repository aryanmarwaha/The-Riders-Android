package com.theriders.ui.pages.login.viewModels

import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.AuthResult
import com.theriders.domain.model.auth.OtpDispatch
import com.theriders.domain.usecase.auth.IdentifyUseCase
import com.theriders.domain.usecase.auth.LoginWithPasswordUseCase
import com.theriders.domain.usecase.auth.RequestOtpUseCase
import com.theriders.domain.usecase.auth.ResendOtpUseCase
import com.theriders.domain.usecase.auth.SignInWithGoogleUseCase
import com.theriders.domain.usecase.auth.VerifyOtpUseCase
import com.theriders.domain.usecase.session.ContinueAsGuestUseCase
import com.theriders.ui.mvi.MviViewModel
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface LoginFlowViewModel {
    val uiState: StateFlow<LoginState>
    val effects: Flow<LoginEffect>
    fun handleIntent(intent: LoginIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        reducer: LoginReducer,
        private val identify: IdentifyUseCase,
        private val requestOtp: RequestOtpUseCase,
        private val resendOtp: ResendOtpUseCase,
        private val verifyOtp: VerifyOtpUseCase,
        private val loginWithPassword: LoginWithPasswordUseCase,
        private val signInWithGoogle: SignInWithGoogleUseCase,
        private val continueAsGuest: ContinueAsGuestUseCase,
    ) : MviViewModel<LoginState, LoginAction, LoginCommand, LoginEffect>(LoginState(), reducer),
        LoginFlowViewModel {

        override val uiState: StateFlow<LoginState> get() = state
        override val effects: Flow<LoginEffect> get() = effectFlow

        private var resendTimerJob: Job? = null

        override fun handleIntent(intent: LoginIntent) = dispatch(intent)

        override fun execute(command: LoginCommand) {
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
            }
        }

        private fun startResendTimer(seconds: Int) {
            resendTimerJob?.cancel()
            resendTimerJob = viewModelScope.launch {
                for (left in seconds - 1 downTo 0) {
                    delay(ONE_SECOND_MILLIS)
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

        private companion object {
            const val ONE_SECOND_MILLIS = 1_000L
        }
    }
}
