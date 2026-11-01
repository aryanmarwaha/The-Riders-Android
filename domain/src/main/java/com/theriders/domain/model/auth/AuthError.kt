package com.theriders.domain.model.auth

/**
 * Every failure the login flow can hit, mapped from backend `code`s (see backend docs/API.md §4)
 * plus local validation / transport failures.
 */
sealed interface AuthError {
    // Local validation
    data object EmptyIdentifier : AuthError
    data object InvalidEmail : AuthError
    data object InvalidPhone : AuthError
    data object EmptyPassword : AuthError
    data object IncompleteOtp : AuthError

    // Step 1
    data object InvalidIdentifier : AuthError

    /** Step 1 token invalid/expired → restart from the identifier screen. */
    data object Step1Expired : AuthError

    // Password
    data object InvalidCredentials : AuthError

    /** Account has no password → switch to OTP. */
    data object OtpLoginRequired : AuthError

    // OTP
    /** Account has a password → switch to password. */
    data object PasswordLoginRequired : AuthError
    data object OtpInvalid : AuthError
    data object OtpExpired : AuthError
    data object OtpNotFound : AuthError
    data object OtpNotRequested : AuthError
    data object OtpAttemptsExceeded : AuthError
    data class OtpResendCooldown(val retryAfterSeconds: Int?) : AuthError

    /** Too many codes in this flow → restart from identify. */
    data object OtpSendLimit : AuthError
    data object OtpDeliveryFailed : AuthError

    // Google
    data object InvalidGoogleToken : AuthError
    data object GoogleEmailNotVerified : AuthError
    data object GoogleSignInUnavailable : AuthError
    data object GoogleSignInCancelled : AuthError

    /** No Google account on the device. */
    data object GoogleAccountNotFound : AuthError

    // Generic
    data object AuthenticationFailed : AuthError
    data object Network : AuthError

    /** Unmapped server error; [message] is the backend `detail` if present. */
    data class Unknown(val message: String?) : AuthError
}
