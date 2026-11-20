package com.theriders.data.persistance.dataStore.auth

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.theriders.data.persistance.keystore.userSession.TokenCipher
import com.theriders.data.persistance.keystore.userSession.UserSessionPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

/**
 * Current access token for outgoing requests, or null for guests and expired sessions.
 * Called from OkHttp's background threads, so the blocking DataStore read is acceptable (after the first read it is
 * served from DataStore's in-memory cache). The decrypted token is cached per encrypted value, so the Keystore is
 * only used again after a new login.
 */
class SessionTokenSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val tokenCipher: TokenCipher,
) {
    @Volatile
    private var cache: Pair<String, String>? = null // encrypted → decrypted

    fun currentToken(): String? {
        val prefs = runBlocking { dataStore.data.first() }
        val encrypted = prefs[UserSessionPreferences.ENCRYPTED_ACCESS_TOKEN] ?: return null
        val expiresAt = prefs[UserSessionPreferences.EXPIRES_AT] ?: return null
        if (System.currentTimeMillis() >= expiresAt) return null

        cache?.let { (cachedEncrypted, token) -> if (cachedEncrypted == encrypted) return token }
        val token = runCatching { tokenCipher.decrypt(encrypted) }.getOrNull() ?: return null
        cache = encrypted to token
        return token
    }
}
