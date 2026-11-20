package com.theriders.data.repository.auth

import com.theriders.data.mapper.auth.AuthErrorMapper
import com.theriders.data.mapper.auth.toApiValue
import com.theriders.data.mapper.auth.toDomain
import com.theriders.data.remote.auth.AuthApi
import com.theriders.data.remote.auth.GoogleSignInRequestDto
import com.theriders.data.remote.auth.IdentifyRequestDto
import com.theriders.data.remote.auth.Step1TokenRequestDto
import com.theriders.data.remote.auth.VerifyOtpRequestDto
import com.theriders.data.remote.auth.VerifyPasswordRequestDto
import com.theriders.domain.model.auth.AuthResult
import com.theriders.domain.model.auth.LoginIdentifier
import com.theriders.domain.model.auth.OtpChannel
import com.theriders.domain.model.auth.OtpDispatch
import com.theriders.domain.model.auth.Step1Session
import com.theriders.domain.repository.AuthOutcome
import com.theriders.domain.repository.AuthRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val api: AuthApi,
    private val errorMapper: AuthErrorMapper,
) : AuthRepository {

    private val io: CoroutineDispatcher = Dispatchers.IO

    override suspend fun identify(identifier: LoginIdentifier): AuthOutcome<Step1Session> =
        withContext(io) {
            errorMapper.call {
                api.identify(IdentifyRequestDto(identifier.type.toApiValue(), identifier.value))
                    .toDomain(identifier)
            }
        }

    override suspend fun requestOtp(step1Token: String): AuthOutcome<OtpDispatch> =
        withContext(io) {
            errorMapper.call { api.requestOtp(Step1TokenRequestDto(step1Token)).toDomain() }
        }

    // TODO(backend): pass [channel] once /otp/resend accepts a delivery channel.
    override suspend fun resendOtp(
        step1Token: String,
        channel: OtpChannel
    ): AuthOutcome<OtpDispatch> =
        withContext(io) {
            errorMapper.call { api.resendOtp(Step1TokenRequestDto(step1Token)).toDomain() }
        }

    override suspend fun verifyOtp(step1Token: String, otp: String): AuthOutcome<AuthResult> =
        withContext(io) {
            errorMapper.call { api.verifyOtp(VerifyOtpRequestDto(step1Token, otp)).toDomain() }
        }

    override suspend fun verifyPassword(
        step1Token: String,
        password: String
    ): AuthOutcome<AuthResult> =
        withContext(io) {
            errorMapper.call {
                api.verifyPassword(VerifyPasswordRequestDto(step1Token, password)).toDomain()
            }
        }

    override suspend fun signInWithGoogle(idToken: String): AuthOutcome<AuthResult> =
        withContext(io) {
            errorMapper.call { api.signInWithGoogle(GoogleSignInRequestDto(idToken)).toDomain() }
        }
}
