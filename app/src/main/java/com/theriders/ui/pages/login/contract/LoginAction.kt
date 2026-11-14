package com.theriders.ui.pages.login.contract

import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.domain.model.auth.OtpChannel
import com.theriders.domain.model.auth.OtpDispatch
import com.theriders.domain.model.auth.Step1Session

/** Everything the reducer reacts to. */
sealed interface LoginAction

/** Raised by the UI. */
sealed interface LoginIntent : LoginAction {
    data class SelectIdentifierType(val type: IdentifierType) : LoginIntent
    data class IdentifierChanged(val value: String) : LoginIntent
    data object SubmitIdentifier : LoginIntent

    data class OtpChanged(val value: String) : LoginIntent
    data object SubmitOtp : LoginIntent
    data class ResendOtp(val channel: OtpChannel) : LoginIntent

    data class PasswordChanged(val value: String) : LoginIntent
    data object TogglePasswordVisibility : LoginIntent
    data object SubmitPassword : LoginIntent

    data object GoogleClicked : LoginIntent
    data class GoogleIdTokenReceived(val idToken: String) : LoginIntent
    data class GoogleSignInFailed(val error: AuthError) : LoginIntent

    data object Back : LoginIntent
    data object Skip : LoginIntent
}

/** Raised by the ViewModel when a [LoginCommand] finishes. */
sealed interface LoginResult : LoginAction {
    data class IdentifySucceeded(val step1: Step1Session) : LoginResult
    data class IdentifyFailed(val error: AuthError) : LoginResult

    /** [step1Token] lets the reducer drop results from an abandoned attempt. */
    data class OtpSent(val step1Token: String, val dispatch: OtpDispatch) : LoginResult
    data class OtpSendFailed(val step1Token: String, val error: AuthError) : LoginResult
    data class ResendTimerTicked(val secondsLeft: Int) : LoginResult

    data class OtpVerificationFailed(val error: AuthError) : LoginResult
    data class PasswordLoginFailed(val error: AuthError) : LoginResult
    data class GoogleLoginFailed(val error: AuthError) : LoginResult

    data class LoginSucceeded(val isNewUser: Boolean, val profileComplete: Boolean) : LoginResult
    data object GuestModeSaved : LoginResult
    data class FeatureTogglesLoaded(val phoneLoginEnabled: Boolean) : LoginResult
}
