package com.theriders.domain.model.auth

/** Successful login (password, OTP or Google). */
data class AuthResult(
    val accessToken: String,
    val tokenType: String,
    val expiresInSeconds: Long,
    val isNewUser: Boolean,
    val user: AuthUser,
)
