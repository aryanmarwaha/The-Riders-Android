package com.theriders.domain.usecase.session

import com.theriders.domain.repository.UserSessionRepository
import javax.inject.Inject

class ContinueAsGuestUseCase @Inject constructor(
    private val userSessionRepository: UserSessionRepository,
) {
    suspend operator fun invoke() = userSessionRepository.continueAsGuest()
}
