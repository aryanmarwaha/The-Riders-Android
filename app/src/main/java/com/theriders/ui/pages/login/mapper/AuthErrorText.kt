package com.theriders.ui.pages.login.mapper

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.theriders.R
import com.theriders.domain.model.auth.AuthError

@StringRes
fun AuthError.messageRes(): Int = when (this) {
    AuthError.EmptyIdentifier -> R.string.auth_error_empty_identifier
    AuthError.InvalidEmail -> R.string.auth_error_invalid_email
    AuthError.InvalidPhone -> R.string.auth_error_invalid_phone
    AuthError.InvalidIdentifier -> R.string.auth_error_invalid_identifier
    AuthError.EmptyPassword -> R.string.auth_error_empty_password
    AuthError.IncompleteOtp -> R.string.auth_error_incomplete_otp
    AuthError.Step1Expired -> R.string.auth_error_step1_expired
    AuthError.InvalidCredentials -> R.string.auth_error_invalid_credentials
    AuthError.OtpInvalid -> R.string.auth_error_otp_invalid
    AuthError.OtpExpired -> R.string.auth_error_otp_expired
    AuthError.OtpNotFound, AuthError.OtpNotRequested -> R.string.auth_error_otp_not_found
    AuthError.OtpAttemptsExceeded -> R.string.auth_error_otp_attempts_exceeded
    is AuthError.OtpResendCooldown -> R.string.auth_error_otp_cooldown
    AuthError.OtpSendLimit -> R.string.auth_error_otp_send_limit
    AuthError.OtpDeliveryFailed -> R.string.auth_error_otp_delivery_failed
    AuthError.GoogleSignInUnavailable -> R.string.auth_error_google_unavailable
    AuthError.InvalidGoogleToken, AuthError.GoogleSignInCancelled -> R.string.auth_error_google_invalid
    AuthError.GoogleEmailNotVerified -> R.string.auth_error_google_email_unverified
    AuthError.GoogleAccountNotFound -> R.string.auth_error_google_no_account
    AuthError.AuthenticationFailed -> R.string.auth_error_authentication_failed
    // These only redirect the flow; shown generically if they ever surface.
    AuthError.OtpLoginRequired, AuthError.PasswordLoginRequired -> R.string.auth_error_generic
    AuthError.Network -> R.string.auth_error_network
    is AuthError.Unknown -> R.string.auth_error_generic
}

@Composable
fun AuthError.text(): String =
    (this as? AuthError.Unknown)?.message?.takeIf(String::isNotBlank)
        ?: stringResource(messageRes())
