package com.theriders.domain.model.session

sealed interface SessionState {
    data class LoggedIn(val session: UserSession) : SessionState

    /** Rider tapped "Skip" on the login screen. */
    data object Guest : SessionState
    data object LoggedOut : SessionState
}
