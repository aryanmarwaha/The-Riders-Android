package com.theriders.ui.pages.login.contract

import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.domain.model.auth.OtpChannel
import com.theriders.domain.model.auth.Step1Session

enum class LoginStep { IDENTIFIER, OTP, PASSWORD }

data class LoginState(
    val step: LoginStep = LoginStep.IDENTIFIER,
    val identifier: IdentifierUiState = IdentifierUiState(),
    val otp: OtpUiState = OtpUiState(),
    val password: PasswordUiState = PasswordUiState(),
    /** Present once `/identify` succeeded; kept in memory only. */
    val step1: Step1Session? = null,
    val isGoogleLoading: Boolean = false,
    /** Login finished or guest chosen; UI is about to leave the flow. */
    val isFinishing: Boolean = false,
) {
    val isBusy: Boolean
        get() = identifier.isLoading || otp.isVerifying || password.isLoading || isGoogleLoading || isFinishing

    /** "+91 9876543210" / "rider@example.com" for the OTP & password headers. */
    val destinationLabel: String
        get() {
            val id = step1?.identifier ?: return ""
            return if (id.type == IdentifierType.PHONE && id.value.startsWith(identifier.dialCode)) {
                "${identifier.dialCode} ${id.value.removePrefix(identifier.dialCode)}"
            } else {
                id.value
            }
        }

    val otpChannels: List<OtpChannel>
        get() = when (step1?.identifier?.type) {
            IdentifierType.EMAIL -> listOf(OtpChannel.EMAIL)
            else -> listOf(OtpChannel.SMS, OtpChannel.WHATSAPP)
        }
}

data class IdentifierUiState(
    val selectedType: IdentifierType = IdentifierType.EMAIL,
    val email: String = "",
    val phone: String = "",
    val dialCode: String = DEFAULT_DIAL_CODE,
    val error: AuthError? = null,
    val isLoading: Boolean = false,
    /** Identifier types the rider may use. PHONE is added only when its feature flag is on. */
    val availableTypes: List<IdentifierType> = listOf(IdentifierType.EMAIL),
) {
    val currentInput: String get() = if (selectedType == IdentifierType.EMAIL) email else phone
    val canSubmit: Boolean get() = currentInput.isNotBlank() && !isLoading && selectedType in availableTypes

    /** Email/Phone tabs only make sense when there is more than one option. */
    val showTypeTabs: Boolean get() = availableTypes.size > 1

    companion object {
        const val DEFAULT_DIAL_CODE = "+91"
        const val MAX_PHONE_DIGITS = 15
        const val MAX_EMAIL_LENGTH = 254
    }
}

data class OtpUiState(
    val code: String = "",
    val length: Int = 6,
    val error: AuthError? = null,
    val isVerifying: Boolean = false,
    val isSending: Boolean = false,
    /** A code was successfully requested in this flow → further sends use `/otp/resend`. */
    val hasRequestedCode: Boolean = false,
    val resendSecondsLeft: Int = 0,
) {
    val canSubmit: Boolean get() = code.length == length && !isVerifying && !isSending
    val canResend: Boolean get() = resendSecondsLeft <= 0 && !isSending && !isVerifying
}

data class PasswordUiState(
    val value: String = "",
    val isVisible: Boolean = false,
    val error: AuthError? = null,
    val isLoading: Boolean = false,
) {
    val canSubmit: Boolean get() = value.isNotEmpty() && !isLoading
}
