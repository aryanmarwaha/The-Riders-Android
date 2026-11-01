package com.theriders.domain.model.auth

/**
 * What the rider typed on the identifier screen.
 * For [IdentifierType.PHONE], [value] is the full number including the dial code (e.g. "+919876543210").
 */
data class LoginIdentifier(
    val type: IdentifierType,
    val value: String,
)
