package com.theriders.domain.usecase.session

import com.theriders.domain.chat.repository.PushRegistrationRepository
import com.theriders.domain.repository.UserSessionRepository
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val userSessionRepository: UserSessionRepository,
    private val pushRegistration: PushRegistrationRepository,
) {
    suspend operator fun invoke() {
        // While the token is still valid: stop chat pushes to this phone for the old account (best effort).
        pushRegistration.unregister()
        userSessionRepository.clear()
    }
}
