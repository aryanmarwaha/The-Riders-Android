package com.theriders.domain.usecase.session

import com.theriders.domain.model.session.SessionState
import com.theriders.domain.repository.UserSessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

class ObserveSessionStateUseCase @Inject constructor(
    private val userSessionRepository: UserSessionRepository,
) {
    operator fun invoke(): Flow<SessionState> =
        userSessionRepository.sessionState.distinctUntilChanged()
}
