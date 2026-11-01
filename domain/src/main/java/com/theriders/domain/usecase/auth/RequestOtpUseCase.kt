package com.theriders.domain.usecase.auth

import com.theriders.domain.model.auth.OtpDispatch
import com.theriders.domain.repository.AuthOutcome
import com.theriders.domain.repository.AuthRepository
import javax.inject.Inject

class RequestOtpUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(step1Token: String): AuthOutcome<OtpDispatch> =
        authRepository.requestOtp(step1Token)
}
