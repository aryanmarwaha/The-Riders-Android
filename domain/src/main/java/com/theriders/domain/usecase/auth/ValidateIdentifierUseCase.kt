package com.theriders.domain.usecase.auth

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.domain.model.auth.LoginIdentifier
import javax.inject.Inject

/**
 * Client-side validation mirroring the backend's identifier rules (docs/API.md "Identifier rules"),
 * so obviously-wrong input never costs a network round trip. The backend stays the authority.
 */
class ValidateIdentifierUseCase @Inject constructor() {

    operator fun invoke(
        type: IdentifierType,
        rawInput: String,
        dialCode: String,
    ): DomainResult<LoginIdentifier, AuthError> {
        val input = rawInput.trim()
        if (input.isEmpty()) return DomainResult.Failure(AuthError.EmptyIdentifier)
        return when (type) {
            IdentifierType.EMAIL -> validateEmail(input)
            IdentifierType.PHONE -> validatePhone(input, dialCode)
        }
    }

    private fun validateEmail(input: String): DomainResult<LoginIdentifier, AuthError> {
        val email = input.lowercase()
        return if (email.length <= MAX_EMAIL_LENGTH && EMAIL_REGEX.matches(email)) {
            DomainResult.Success(LoginIdentifier(IdentifierType.EMAIL, email))
        } else {
            DomainResult.Failure(AuthError.InvalidEmail)
        }
    }

    private fun validatePhone(
        input: String,
        dialCode: String
    ): DomainResult<LoginIdentifier, AuthError> {
        val national = input.filter(Char::isDigit).trimStart('0')
        val code = dialCode.filter(Char::isDigit)
        val expectedLength = NATIONAL_NUMBER_LENGTH[code]
        val valid = if (expectedLength != null) {
            national.length == expectedLength
        } else {
            (code.length + national.length) in E164_MIN_DIGITS..E164_MAX_DIGITS
        }
        return if (valid && code.isNotEmpty()) {
            DomainResult.Success(LoginIdentifier(IdentifierType.PHONE, "+$code$national"))
        } else {
            DomainResult.Failure(AuthError.InvalidPhone)
        }
    }

    private companion object {
        const val MAX_EMAIL_LENGTH = 254
        const val E164_MIN_DIGITS = 8
        const val E164_MAX_DIGITS = 15
        val EMAIL_REGEX = Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$")

        /** Dial codes with a fixed national number length. */
        val NATIONAL_NUMBER_LENGTH = mapOf("91" to 10, "1" to 10)
    }
}
