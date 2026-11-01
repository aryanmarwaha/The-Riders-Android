package com.theriders.domain.usecase.auth

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.AuthResult
import com.theriders.domain.repository.AuthOutcome
import com.theriders.domain.repository.AuthRepository
import com.theriders.domain.repository.UserSessionRepository
import javax.inject.Inject

/** Verifies the code and, on success, persists the session. */
class VerifyOtpUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val userSessionRepository: UserSessionRepository,
) {
    suspend operator fun invoke(step1Token: String, otp: String): AuthOutcome<AuthResult> {
        if (otp.length != OTP_LENGTH || !otp.all(Char::isDigit)) {
            return DomainResult.Failure(AuthError.IncompleteOtp)
        }
        val result = authRepository.verifyOtp(step1Token, otp)
        if (result is DomainResult.Success) userSessionRepository.saveLogin(result.data)
        return result
    }

    companion object {
        const val OTP_LENGTH = 6
    }
}
