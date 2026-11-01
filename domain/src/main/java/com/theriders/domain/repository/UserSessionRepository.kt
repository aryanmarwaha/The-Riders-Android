package com.theriders.domain.repository

import com.theriders.domain.model.auth.AuthResult
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.model.session.UserSession
import kotlinx.coroutines.flow.Flow

/** Single source of truth for "who is using the app". Backed by Preferences DataStore. */
interface UserSessionRepository {
    /** Emits whenever the persisted session changes. Expired sessions are reported as [SessionState.LoggedOut]. */
    val sessionState: Flow<SessionState>

    suspend fun currentSession(): UserSession?

    /** Persists a successful login and clears guest mode. */
    suspend fun saveLogin(authResult: AuthResult)

    suspend fun continueAsGuest()

    suspend fun clear()
}
