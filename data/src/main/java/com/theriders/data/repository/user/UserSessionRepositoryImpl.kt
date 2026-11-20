package com.theriders.data.repository.user

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.theriders.data.persistance.keystore.userSession.TokenCipher
import com.theriders.data.persistance.keystore.userSession.UserSessionPreferences as Keys
import com.theriders.domain.model.auth.AuthResult
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.model.session.UserSession
import com.theriders.domain.repository.UserSessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

class UserSessionRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val tokenCipher: TokenCipher,
) : UserSessionRepository {

    private val preferences: Flow<Preferences> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    override val sessionState: Flow<SessionState> = preferences.map { prefs ->
        val session = prefs.toSession()
        when {
            session != null && !session.isExpired(now()) -> SessionState.LoggedIn(session)
            prefs[Keys.IS_GUEST] == true -> SessionState.Guest
            else -> SessionState.LoggedOut
        }
    }

    override suspend fun currentSession(): UserSession? =
        preferences.first().toSession()?.takeUnless { it.isExpired(now()) }

    override suspend fun saveLogin(authResult: AuthResult) {
        val encryptedToken = tokenCipher.encrypt(authResult.accessToken)
        val expiresAt = now() + authResult.expiresInSeconds * 1_000
        dataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.ENCRYPTED_ACCESS_TOKEN] = encryptedToken
            prefs[Keys.TOKEN_TYPE] = authResult.tokenType
            prefs[Keys.EXPIRES_AT] = expiresAt
            prefs[Keys.USER_ID] = authResult.user.id
            prefs.putOrRemove(Keys.EMAIL, authResult.user.email)
            prefs.putOrRemove(Keys.PHONE_NUMBER, authResult.user.phoneNumber)
            prefs.putOrRemove(Keys.DISPLAY_NAME, authResult.user.displayName)
            prefs[Keys.PROFILE_COMPLETE] = authResult.user.profileComplete
            prefs[Keys.IS_GUEST] = false
        }
    }

    override suspend fun continueAsGuest() {
        dataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.IS_GUEST] = true
        }
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private fun Preferences.toSession(): UserSession? {
        val token = this[Keys.ENCRYPTED_ACCESS_TOKEN]?.let(tokenCipher::decrypt) ?: return null
        return UserSession(
            accessToken = token,
            tokenType = this[Keys.TOKEN_TYPE] ?: "Bearer",
            expiresAtEpochMillis = this[Keys.EXPIRES_AT] ?: return null,
            userId = this[Keys.USER_ID] ?: return null,
            email = this[Keys.EMAIL],
            phoneNumber = this[Keys.PHONE_NUMBER],
            displayName = this[Keys.DISPLAY_NAME],
            profileComplete = this[Keys.PROFILE_COMPLETE] ?: false,
        )
    }

    private fun MutablePreferences.putOrRemove(key: Preferences.Key<String>, value: String?) {
        if (value == null) remove(key) else this[key] = value
    }

    private fun now(): Long = System.currentTimeMillis()
}
