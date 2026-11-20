package com.theriders.data.mapper.auth

import com.theriders.data.remote.common.ProblemDetailsDto
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.auth.AuthError
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/** Runs a Retrofit call and turns every failure into a typed [AuthError]. */
class AuthErrorMapper @Inject constructor(
    private val json: Json,
) {
    suspend fun <T> call(block: suspend () -> T): DomainResult<T, AuthError> = try {
        DomainResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        DomainResult.Failure(fromHttp(e))
    } catch (e: IOException) {
        DomainResult.Failure(AuthError.Network)
    } catch (e: SerializationException) {
        DomainResult.Failure(AuthError.Unknown(null))
    }

    private fun fromHttp(e: HttpException): AuthError {
        val response = e.response()
        val problem = response?.errorBody()?.use { body ->
            runCatching {
                json.decodeFromString(
                    ProblemDetailsDto.serializer(),
                    body.string()
                )
            }.getOrNull()
        }
        val retryAfter = response?.headers()?.get("Retry-After")?.toIntOrNull()
        return map(problem?.code, problem?.detail, retryAfter)
    }

    internal fun map(code: String?, detail: String?, retryAfterSeconds: Int?): AuthError =
        when (code) {
            "INVALID_IDENTIFIER", "INVALID_IDENTIFIER_TYPE", "VALIDATION_FAILED" -> AuthError.InvalidIdentifier
            "INVALID_STEP1_TOKEN" -> AuthError.Step1Expired
            "INVALID_CREDENTIALS" -> AuthError.InvalidCredentials
            "OTP_LOGIN_REQUIRED" -> AuthError.OtpLoginRequired
            "PASSWORD_LOGIN_REQUIRED" -> AuthError.PasswordLoginRequired
            "OTP_INVALID" -> AuthError.OtpInvalid
            "OTP_EXPIRED" -> AuthError.OtpExpired
            "OTP_NOT_FOUND" -> AuthError.OtpNotFound
            "OTP_NOT_REQUESTED" -> AuthError.OtpNotRequested
            "OTP_ATTEMPTS_EXCEEDED" -> AuthError.OtpAttemptsExceeded
            "OTP_RESEND_COOLDOWN" -> AuthError.OtpResendCooldown(retryAfterSeconds)
            "OTP_SEND_LIMIT" -> AuthError.OtpSendLimit
            "OTP_DELIVERY_FAILED" -> AuthError.OtpDeliveryFailed
            "INVALID_GOOGLE_TOKEN" -> AuthError.InvalidGoogleToken
            "GOOGLE_EMAIL_NOT_VERIFIED" -> AuthError.GoogleEmailNotVerified
            "GOOGLE_SIGN_IN_UNAVAILABLE" -> AuthError.GoogleSignInUnavailable
            "AUTHENTICATION_FAILED" -> AuthError.AuthenticationFailed
            else -> AuthError.Unknown(detail)
        }
}
