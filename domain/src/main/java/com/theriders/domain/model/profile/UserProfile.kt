package com.theriders.domain.model.profile

/** The logged-in user's own profile (`GET /users/me`). Names are optional until profile setup. */
data class UserProfile(
    val id: String,
    val displayName: String?,
    val firstName: String?,
    val lastName: String?,
)
