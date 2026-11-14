package com.theriders.ui.pages.login.contract

import com.theriders.domain.model.auth.IdentifierType
import com.theriders.domain.model.auth.OtpChannel

/** Side effects requested by the reducer and executed by the ViewModel. */
sealed interface LoginCommand {
    data class Identify(val type: IdentifierType, val rawInput: String, val dialCode: String) :
        LoginCommand

    data class RequestOtp(val step1Token: String) : LoginCommand
    data class ResendOtp(val step1Token: String, val channel: OtpChannel) : LoginCommand
    data class VerifyOtp(val step1Token: String, val code: String) : LoginCommand
    data class VerifyPassword(val step1Token: String, val password: String) : LoginCommand
    data class SignInWithGoogle(val idToken: String) : LoginCommand
    data class StartResendTimer(val seconds: Int) : LoginCommand
    data object CancelResendTimer : LoginCommand
    data object ContinueAsGuest : LoginCommand

    /** Read remote feature flags once when the login screen opens. */
    data object LoadFeatureToggles : LoginCommand
}
