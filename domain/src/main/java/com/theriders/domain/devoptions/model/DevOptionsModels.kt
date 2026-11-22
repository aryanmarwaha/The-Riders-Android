package com.theriders.domain.devoptions.model

import java.time.Instant

/** Outcome of typing the developer options password. */
sealed interface DevUnlockResult {
    data object Unlocked : DevUnlockResult

    /** Wrong password; [triesLeft] before the lockout. */
    data class Wrong(val triesLeft: Int) : DevUnlockResult

    /** Too many wrong tries: the field is disabled until [until]. */
    data class LockedOut(val until: Instant) : DevUnlockResult

    /** This build has no password configured: developer options can't be unlocked. */
    data object Unavailable : DevUnlockResult

    /** Already on (unlocked earlier, or a debug build). */
    data object AlreadyOn : DevUnlockResult
}

/**
 * The stored access token, decoded for display only (the signature is not checked).
 *
 * @param raw null = not logged in.
 * @param decoded null = logged in but the token couldn't be read.
 */
data class AuthTokenInfo(val raw: String?, val decoded: DecodedJwt?)

/**
 * @param headerJson / [payloadJson] pretty-printed JSON.
 * @param otherClaims payload claims besides sub / iss / iat / exp, as display strings.
 */
data class DecodedJwt(
    val headerJson: String,
    val payloadJson: String,
    val algorithm: String?,
    val subject: String?,
    val issuer: String?,
    val issuedAt: Instant?,
    val expiresAt: Instant?,
    val otherClaims: List<Pair<String, String>>,
)

/** @param token null = Firebase gave none (Play services missing, no network yet). */
data class PushTokenInfo(val token: String?, val notificationsAllowed: Boolean)

/** What the Build card shows. */
data class BuildInfo(
    val version: String,
    val buildType: String,
    val apiBaseUrl: String,
    val device: String,
    val androidVersion: String,
)
