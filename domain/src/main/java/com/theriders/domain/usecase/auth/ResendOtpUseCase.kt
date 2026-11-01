package com.theriders.domain.usecase.auth

import com.theriders.domain.model.auth.OtpChannel
import com.theriders.domain.model.auth.OtpDispatch
import com.theriders.domain.repository.AuthOutcome
import com.theriders.domain.repository.AuthRepository
import javax.inject.Inject

class ResendOtpUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(step1Token: String, channel: OtpChannel): AuthOutcome<OtpDispatch> =
        authRepository.resendOtp(step1Token, channel)
}
