package com.theriders.data.remote.auth

import kotlinx.serialization.Serializable

@Serializable
data class IdentifyRequestDto(
    val identifierType: String,
    val identifier: String,
)

@Serializable
data class IdentifyResponseDto(
    val isPasswordSet: Boolean,
    val step1Token: String,
    val validTill: String? = null,
)

@Serializable
data class Step1TokenRequestDto(
    val step1Token: String,
)

@Serializable
data class OtpDispatchResponseDto(
    val message: String? = null,
    val expiresInSeconds: Int,
    val resendAvailableInSeconds: Int,
)

@Serializable
data class VerifyOtpRequestDto(
    val step1Token: String,
    val otp: String,
)

@Serializable
data class VerifyPasswordRequestDto(
    val step1Token: String,
    val password: String,
)

@Serializable
data class GoogleSignInRequestDto(
    val idToken: String,
)

@Serializable
data class AuthResponseDto(
    val accessToken: String,
    val tokenType: String = "Bearer",
    val expiresInSeconds: Long,
    val isNewUser: Boolean = false,
    val user: AuthUserDto,
)

@Serializable
data class AuthUserDto(
    val id: String,
    val email: String? = null,
    val phoneNumber: String? = null,
    val displayName: String? = null,
    val profileComplete: Boolean = false,
)
