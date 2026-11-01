package com.theriders.domain.usecase.auth

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.domain.model.auth.Step1Session
import com.theriders.domain.repository.AuthOutcome
import com.theriders.domain.repository.AuthRepository
import javax.inject.Inject

/** Step 1: validate locally, then `POST /auth/identify`. */
class IdentifyUseCase @Inject constructor(
    private val validateIdentifier: ValidateIdentifierUseCase,
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(
        type: IdentifierType,
        rawInput: String,
        dialCode: String,
    ): AuthOutcome<Step1Session> =
        when (val validated = validateIdentifier(type, rawInput, dialCode)) {
            is DomainResult.Failure -> validated
            is DomainResult.Success -> authRepository.identify(validated.data)
        }
}
