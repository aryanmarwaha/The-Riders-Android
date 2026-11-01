package com.theriders.domain.model.auth

data class AuthUser(
    val id: String,
    val email: String?,
    val phoneNumber: String?,
    val displayName: String?,
    val profileComplete: Boolean,
)
