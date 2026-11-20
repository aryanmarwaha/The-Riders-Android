package com.theriders.domain.model.profile

/**
 * Who the signed-in rider is, for greetings and organizer names. Names are optional until profile setup.
 * Built from the local profile snapshot (or the login session before the first fetch).
 */
data class UserProfile(
    val id: String,
    val displayName: String?,
    val firstName: String?,
    val lastName: String?,
    val username: String? = null,
    val homeCity: String? = null,
    val avatarUrl: String? = null,
)
