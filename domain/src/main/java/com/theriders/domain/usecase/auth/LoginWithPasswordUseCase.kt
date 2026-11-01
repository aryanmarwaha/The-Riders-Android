package com.theriders.domain.usecase.auth

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.AuthResult
import com.theriders.domain.repository.AuthOutcome
import com.theriders.domain.repository.AuthRepository
import com.theriders.domain.repository.UserSessionRepository
import javax.inject.Inject

/** `POST /auth/verify/password` and, on success, persists the session. */
class LoginWithPasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val userSessionRepository: UserSessionRepository,
) {
    suspend operator fun invoke(step1Token: String, password: String): AuthOutcome<AuthResult> {
        if (password.isEmpty()) return DomainResult.Failure(AuthError.EmptyPassword)
        val result = authRepository.verifyPassword(step1Token, password)
        if (result is DomainResult.Success) userSessionRepository.saveLogin(result.data)
        return result
    }
}
