package com.theriders.data.mapper.auth

import com.theriders.data.remote.auth.AuthResponseDto
import com.theriders.data.remote.auth.AuthUserDto
import com.theriders.data.remote.auth.IdentifyResponseDto
import com.theriders.data.remote.auth.OtpDispatchResponseDto
import com.theriders.domain.model.auth.AuthResult
import com.theriders.domain.model.auth.AuthUser
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.domain.model.auth.LoginIdentifier
import com.theriders.domain.model.auth.OtpDispatch
import com.theriders.domain.model.auth.Step1Session
import java.time.Instant

internal fun IdentifierType.toApiValue(): String = when (this) {
    IdentifierType.EMAIL -> "email"
    IdentifierType.PHONE -> "phone"
}

internal fun IdentifyResponseDto.toDomain(identifier: LoginIdentifier) = Step1Session(
    identifier = identifier,
    isPasswordSet = isPasswordSet,
    step1Token = step1Token,
    validTillEpochMillis = validTill?.let {
        runCatching {
            Instant.parse(it).toEpochMilli()
        }.getOrNull()
    },
)

internal fun OtpDispatchResponseDto.toDomain() = OtpDispatch(
    expiresInSeconds = expiresInSeconds,
    resendAvailableInSeconds = resendAvailableInSeconds,
)

internal fun AuthUserDto.toDomain() = AuthUser(
    id = id,
    email = email,
    phoneNumber = phoneNumber,
    displayName = displayName,
    profileComplete = profileComplete,
)

internal fun AuthResponseDto.toDomain() = AuthResult(
    accessToken = accessToken,
    tokenType = tokenType,
    expiresInSeconds = expiresInSeconds,
    isNewUser = isNewUser,
    user = user.toDomain(),
)
