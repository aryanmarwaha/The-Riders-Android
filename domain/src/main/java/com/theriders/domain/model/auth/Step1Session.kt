package com.theriders.domain.model.auth

/**
 * Result of `POST /auth/identify`. Lives in memory only for the current login attempt.
 *
 * @param isPasswordSet true → password step, false → OTP step (also returned for unknown identifiers).
 * @param validTillEpochMillis after this instant the flow must restart from identify.
 */
data class Step1Session(
    val identifier: LoginIdentifier,
    val isPasswordSet: Boolean,
    val step1Token: String,
    val validTillEpochMillis: Long?,
)
