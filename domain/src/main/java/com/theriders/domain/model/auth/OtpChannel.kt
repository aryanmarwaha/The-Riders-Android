package com.theriders.domain.model.auth

/**
 * Preferred delivery channel for a resend.
 * NOTE: the backend does not accept a channel yet; it is carried through so the API can be extended without UI changes.
 */
enum class OtpChannel { SMS, WHATSAPP, EMAIL }
