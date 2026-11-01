package com.theriders.domain.model.auth

/** Returned when a verification code was sent (request / resend). */
data class OtpDispatch(
    val expiresInSeconds: Int,
    val resendAvailableInSeconds: Int,
)
