package com.theriders.ui.pages.login.reducer

import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.login.contract.IdentifierUiState
import com.theriders.ui.pages.login.contract.LoginAction
import com.theriders.ui.pages.login.contract.LoginCommand
import com.theriders.ui.pages.login.contract.LoginEffect
import com.theriders.ui.pages.login.contract.LoginIntent
import com.theriders.ui.pages.login.contract.LoginResult
import com.theriders.ui.pages.login.contract.LoginState
import com.theriders.ui.pages.login.contract.LoginStep
import com.theriders.ui.pages.login.contract.OtpUiState
import com.theriders.ui.pages.login.contract.PasswordUiState
import javax.inject.Inject

private typealias LoginReduction = Reduction<LoginState, LoginCommand, LoginEffect>

/**
 * The whole login flow as a pure state machine.
 *
 * IDENTIFIER --identify--> (isPasswordSet) PASSWORD
 *            --identify--> (!isPasswordSet) request OTP --> OTP
 * OTP/PASSWORD --success--> LoginCompleted effect
 * Any step --INVALID_STEP1_TOKEN / OTP_SEND_LIMIT--> back to IDENTIFIER
 */
class LoginReducer @Inject constructor() :
    Reducer<LoginState, LoginAction, LoginCommand, LoginEffect> {

    override fun reduce(state: LoginState, action: LoginAction): LoginReduction = when (action) {
        is LoginIntent -> reduceIntent(state, action)
        is LoginResult -> reduceResult(state, action)
    }

    // region Intents

    private fun reduceIntent(state: LoginState, intent: LoginIntent): LoginReduction =
        when (intent) {
            is LoginIntent.SelectIdentifierType ->
                if (state.identifier.isLoading || intent.type !in state.identifier.availableTypes) state.asReduction()
                else state.copy(
                    identifier = state.identifier.copy(
                        selectedType = intent.type,
                        error = null
                    )
                ).asReduction()

            is LoginIntent.IdentifierChanged -> {
                if (state.identifier.isLoading) state.asReduction()
                else {
                    val id = state.identifier
                    val updated = when (id.selectedType) {
                        IdentifierType.EMAIL -> id.copy(
                            email = intent.value.filterNot(Char::isWhitespace)
                                .take(IdentifierUiState.MAX_EMAIL_LENGTH)
                        )

                        IdentifierType.PHONE -> id.copy(
                            phone = intent.value.filter(Char::isDigit)
                                .take(IdentifierUiState.MAX_PHONE_DIGITS)
                        )
                    }
                    state.copy(identifier = updated.copy(error = null)).asReduction()
                }
            }

            LoginIntent.SubmitIdentifier -> {
                val id = state.identifier
                if (!id.canSubmit || state.isBusy) state.asReduction()
                else LoginReduction(
                    state = state.copy(identifier = id.copy(isLoading = true, error = null)),
                    commands = listOf(
                        LoginCommand.Identify(
                            id.selectedType,
                            id.currentInput,
                            id.dialCode
                        )
                    ),
                )
            }

            is LoginIntent.OtpChanged -> {
                val otp = state.otp
                if (otp.isVerifying) state.asReduction()
                else {
                    val code = intent.value.filter(Char::isDigit).take(otp.length)
                    val next = state.copy(otp = otp.copy(code = code, error = null))
                    // Auto-submit when the last digit is typed.
                    if (code.length == otp.length && otp.code.length != otp.length) submitOtp(next) else next.asReduction()
                }
            }

            LoginIntent.SubmitOtp -> submitOtp(state)

            is LoginIntent.ResendOtp -> {
                val token = state.step1?.step1Token
                if (token == null || !state.otp.canResend) state.asReduction()
                else {
                    val command = if (state.otp.hasRequestedCode) LoginCommand.ResendOtp(
                        token,
                        intent.channel
                    )
                    else LoginCommand.RequestOtp(token)
                    LoginReduction(
                        state = state.copy(
                            otp = state.otp.copy(
                                isSending = true,
                                error = null,
                                code = ""
                            )
                        ),
                        commands = listOf(command),
                    )
                }
            }

            is LoginIntent.PasswordChanged ->
                if (state.password.isLoading) state.asReduction()
                else state.copy(password = state.password.copy(value = intent.value, error = null))
                    .asReduction()

            LoginIntent.TogglePasswordVisibility ->
                state.copy(password = state.password.copy(isVisible = !state.password.isVisible))
                    .asReduction()

            LoginIntent.SubmitPassword -> {
                val token = state.step1?.step1Token
                if (token == null || !state.password.canSubmit) state.asReduction()
                else LoginReduction(
                    state = state.copy(
                        password = state.password.copy(
                            isLoading = true,
                            error = null
                        )
                    ),
                    commands = listOf(LoginCommand.VerifyPassword(token, state.password.value)),
                )
            }

            LoginIntent.GoogleClicked ->
                if (state.isBusy) state.asReduction()
                else LoginReduction(
                    state = state.copy(isGoogleLoading = true),
                    effects = listOf(LoginEffect.LaunchGoogleSignIn),
                )

            is LoginIntent.GoogleIdTokenReceived ->
                if (!state.isGoogleLoading) state.asReduction()
                else LoginReduction(
                    state,
                    commands = listOf(LoginCommand.SignInWithGoogle(intent.idToken))
                )

            is LoginIntent.GoogleSignInFailed -> googleFailed(state, intent.error)

            LoginIntent.Back -> when (state.step) {
                LoginStep.IDENTIFIER -> state.asReduction()
                LoginStep.OTP, LoginStep.PASSWORD -> backToIdentifier(state, error = null)
            }

            LoginIntent.Skip ->
                if (state.isFinishing) state.asReduction()
                else LoginReduction(
                    state = state.copy(isFinishing = true),
                    commands = listOf(LoginCommand.CancelResendTimer, LoginCommand.ContinueAsGuest),
                )
        }

    private fun submitOtp(state: LoginState): LoginReduction {
        val token = state.step1?.step1Token
        if (token == null || !state.otp.canSubmit) return state.asReduction()
        return LoginReduction(
            state = state.copy(otp = state.otp.copy(isVerifying = true, error = null)),
            commands = listOf(LoginCommand.VerifyOtp(token, state.otp.code)),
        )
    }

    // endregion

    // region Results

    private fun reduceResult(state: LoginState, result: LoginResult): LoginReduction =
        when (result) {
            is LoginResult.IdentifySucceeded -> {
                if (!state.identifier.isLoading) state.asReduction() // user abandoned the attempt
                else if (result.step1.isPasswordSet) {
                    state.copy(
                        step = LoginStep.PASSWORD,
                        step1 = result.step1,
                        identifier = state.identifier.copy(isLoading = false),
                        password = PasswordUiState(),
                    ).asReduction()
                } else {
                    // Stay on the identifier screen (button keeps spinning) until the code is sent.
                    LoginReduction(
                        state = state.copy(
                            step1 = result.step1,
                            otp = OtpUiState(isSending = true)
                        ),
                        commands = listOf(LoginCommand.RequestOtp(result.step1.step1Token)),
                    )
                }
            }

            is LoginResult.IdentifyFailed ->
                if (!state.identifier.isLoading) state.asReduction()
                else state.copy(
                    identifier = state.identifier.copy(
                        isLoading = false,
                        error = result.error
                    )
                ).asReduction()

            is LoginResult.OtpSent -> {
                if (state.step1?.step1Token != result.step1Token) state.asReduction()
                else LoginReduction(
                    state = state.copy(
                        step = LoginStep.OTP,
                        identifier = state.identifier.copy(isLoading = false),
                        password = PasswordUiState(),
                        otp = state.otp.copy(
                            isSending = false,
                            hasRequestedCode = true,
                            resendSecondsLeft = result.dispatch.resendAvailableInSeconds,
                            error = null,
                        ),
                    ),
                    commands = listOf(LoginCommand.StartResendTimer(result.dispatch.resendAvailableInSeconds)),
                )
            }

            is LoginResult.OtpSendFailed ->
                if (state.step1?.step1Token != result.step1Token) state.asReduction()
                else otpSendFailed(state, result.error)

            is LoginResult.ResendTimerTicked ->
                state.copy(
                    otp = state.otp.copy(
                        resendSecondsLeft = result.secondsLeft.coerceAtLeast(
                            0
                        )
                    )
                ).asReduction()

            is LoginResult.OtpVerificationFailed ->
                if (!state.otp.isVerifying) state.asReduction()
                else otpVerificationFailed(state, result.error)

            is LoginResult.PasswordLoginFailed ->
                if (!state.password.isLoading) state.asReduction()
                else passwordLoginFailed(state, result.error)

            is LoginResult.GoogleLoginFailed -> googleFailed(state, result.error)

            is LoginResult.LoginSucceeded -> LoginReduction(
                state = state.copy(isFinishing = true),
                commands = listOf(LoginCommand.CancelResendTimer),
                effects = listOf(
                    LoginEffect.LoginCompleted(
                        result.isNewUser,
                        result.profileComplete
                    )
                ),
            )

            is LoginResult.FeatureTogglesLoaded -> {
                val available = buildList {
                    add(IdentifierType.EMAIL)
                    if (result.phoneLoginEnabled) add(IdentifierType.PHONE)
                }
                val id = state.identifier
                val selected =
                    if (id.selectedType in available) id.selectedType else IdentifierType.EMAIL
                state.copy(
                    identifier = id.copy(
                        availableTypes = available,
                        selectedType = selected,
                        error = if (selected == id.selectedType) id.error else null,
                    )
                ).asReduction()
            }

            LoginResult.GuestModeSaved -> LoginReduction(
                state,
                effects = listOf(LoginEffect.ContinuedAsGuest)
            )
        }

    private fun otpSendFailed(state: LoginState, error: AuthError): LoginReduction = when (error) {
        AuthError.Step1Expired, AuthError.OtpSendLimit -> backToIdentifier(state, error)

        AuthError.PasswordLoginRequired -> state.copy(
            step = LoginStep.PASSWORD,
            identifier = state.identifier.copy(isLoading = false),
            otp = OtpUiState(),
            password = PasswordUiState(),
        ).asReduction()

        AuthError.OtpNotRequested -> {
            // Resend before any successful request → fall back to a fresh request.
            val token = state.step1!!.step1Token
            LoginReduction(
                state = state.copy(
                    otp = state.otp.copy(
                        hasRequestedCode = false,
                        isSending = true
                    )
                ),
                commands = listOf(LoginCommand.RequestOtp(token)),
            )
        }

        is AuthError.OtpResendCooldown -> {
            val wait = error.retryAfterSeconds ?: DEFAULT_RESEND_COOLDOWN_SECONDS
            LoginReduction(
                state = state.copy(
                    step = LoginStep.OTP,
                    identifier = state.identifier.copy(isLoading = false),
                    otp = state.otp.copy(
                        isSending = false,
                        hasRequestedCode = true,
                        resendSecondsLeft = wait
                    ),
                ),
                commands = listOf(LoginCommand.StartResendTimer(wait)),
            )
        }

        // Delivery / network failure: still show the OTP screen with the error and an immediate retry.
        else -> state.copy(
            step = LoginStep.OTP,
            identifier = state.identifier.copy(isLoading = false),
            otp = state.otp.copy(isSending = false, resendSecondsLeft = 0, error = error),
        ).asReduction()
    }

    private fun otpVerificationFailed(state: LoginState, error: AuthError): LoginReduction =
        when (error) {
            AuthError.Step1Expired -> backToIdentifier(state, error)

            AuthError.PasswordLoginRequired -> LoginReduction(
                state = state.copy(
                    step = LoginStep.PASSWORD,
                    otp = OtpUiState(),
                    password = PasswordUiState()
                ),
                commands = listOf(LoginCommand.CancelResendTimer),
            )

            // The code is dead: let the rider request a new one right away.
            AuthError.OtpExpired, AuthError.OtpNotFound, AuthError.OtpAttemptsExceeded -> LoginReduction(
                state = state.copy(
                    otp = state.otp.copy(
                        isVerifying = false,
                        code = "",
                        error = error,
                        resendSecondsLeft = 0
                    )
                ),
                commands = listOf(LoginCommand.CancelResendTimer),
            )

            else -> state.copy(otp = state.otp.copy(isVerifying = false, code = "", error = error))
                .asReduction()
        }

    private fun passwordLoginFailed(state: LoginState, error: AuthError): LoginReduction =
        when (error) {
            AuthError.Step1Expired -> backToIdentifier(state, error)

            AuthError.OtpLoginRequired -> LoginReduction(
                state = state.copy(
                    step = LoginStep.OTP,
                    password = PasswordUiState(),
                    otp = OtpUiState(isSending = true),
                ),
                commands = listOf(LoginCommand.RequestOtp(state.step1!!.step1Token)),
            )

            else -> state.copy(password = state.password.copy(isLoading = false, error = error))
                .asReduction()
        }

    private fun googleFailed(state: LoginState, error: AuthError): LoginReduction {
        if (!state.isGoogleLoading) return state.asReduction()
        val next = state.copy(isGoogleLoading = false)
        return if (error == AuthError.GoogleSignInCancelled) next.asReduction()
        else LoginReduction(next, effects = listOf(LoginEffect.ShowError(error)))
    }

    // endregion

    private fun backToIdentifier(state: LoginState, error: AuthError?): LoginReduction =
        LoginReduction(
            state = state.copy(
                step = LoginStep.IDENTIFIER,
                step1 = null,
                identifier = state.identifier.copy(isLoading = false, error = error),
                otp = OtpUiState(),
                password = PasswordUiState(),
            ),
            commands = listOf(LoginCommand.CancelResendTimer),
        )

    private fun LoginState.asReduction(): LoginReduction = LoginReduction(this)

    private companion object {
        const val DEFAULT_RESEND_COOLDOWN_SECONDS = 30
    }
}
