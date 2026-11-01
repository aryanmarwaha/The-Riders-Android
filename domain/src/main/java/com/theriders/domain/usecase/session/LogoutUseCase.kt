package com.theriders.domain.usecase.session

import com.theriders.domain.repository.UserSessionRepository
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val userSessionRepository: UserSessionRepository,
) {
    suspend operator fun invoke() = userSessionRepository.clear()
}
