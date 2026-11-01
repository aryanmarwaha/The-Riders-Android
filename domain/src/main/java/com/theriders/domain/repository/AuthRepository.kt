package com.theriders.domain.repository

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.AuthResult
import com.theriders.domain.model.auth.LoginIdentifier
import com.theriders.domain.model.auth.OtpChannel
import com.theriders.domain.model.auth.OtpDispatch
import com.theriders.domain.model.auth.Step1Session

typealias AuthOutcome<T> = DomainResult<T, AuthError>

/** Talks to `/api/v1/auth/...`. Implementations must not persist anything. */
interface AuthRepository {
    suspend fun identify(identifier: LoginIdentifier): AuthOutcome<Step1Session>
    suspend fun requestOtp(step1Token: String): AuthOutcome<OtpDispatch>
    suspend fun resendOtp(step1Token: String, channel: OtpChannel): AuthOutcome<OtpDispatch>
    suspend fun verifyOtp(step1Token: String, otp: String): AuthOutcome<AuthResult>
    suspend fun verifyPassword(step1Token: String, password: String): AuthOutcome<AuthResult>
    suspend fun signInWithGoogle(idToken: String): AuthOutcome<AuthResult>
}
