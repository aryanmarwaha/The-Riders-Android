package com.theriders.domain.usecase.auth

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.auth.AuthResult
import com.theriders.domain.repository.AuthOutcome
import com.theriders.domain.repository.AuthRepository
import com.theriders.domain.repository.UserSessionRepository
import javax.inject.Inject

/** Exchanges a Google ID token (obtained by the UI via Credential Manager) for a session. */
class SignInWithGoogleUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val userSessionRepository: UserSessionRepository,
) {
    suspend operator fun invoke(idToken: String): AuthOutcome<AuthResult> {
        val result = authRepository.signInWithGoogle(idToken)
        if (result is DomainResult.Success) userSessionRepository.saveLogin(result.data)
        return result
    }
}
