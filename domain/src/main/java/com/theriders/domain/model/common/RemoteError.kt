package com.theriders.domain.model.common

/** Failures of authenticated/public API calls outside the login flow (rides, profile, …). */
sealed interface RemoteError {
    /** No connection / timeout. */
    data object Network : RemoteError

    /** The action needs a logged-in user (guest, or backend `LOGIN_REQUIRED`). Send the user to login. */
    data object LoginRequired : RemoteError

    /** The access token was rejected (backend `UNAUTHORIZED`): the session is no longer valid. */
    data object SessionExpired : RemoteError

    data object NotFound : RemoteError

    /** Anything else; [code] is the backend's stable error code and [message] its `detail`, when present. */
    data class Unknown(val code: String?, val message: String?) : RemoteError
}
