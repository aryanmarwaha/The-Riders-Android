package com.theriders.data.remote.dto

import kotlinx.serialization.Serializable

/** Backend `GET /users/me` (only the fields the app uses). */
@Serializable
data class UserProfileDto(
    val id: String,
    val displayName: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
)
