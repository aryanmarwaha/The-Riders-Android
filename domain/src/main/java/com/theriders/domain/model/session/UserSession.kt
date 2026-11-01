package com.theriders.domain.model.session

/** Persisted login. The access token never leaves the data layer except via this model. */
data class UserSession(
    val accessToken: String,
    val tokenType: String,
    val expiresAtEpochMillis: Long,
    val userId: String,
    val email: String?,
    val phoneNumber: String?,
    val displayName: String?,
    val profileComplete: Boolean,
) {
    fun isExpired(nowEpochMillis: Long): Boolean = nowEpochMillis >= expiresAtEpochMillis
}
