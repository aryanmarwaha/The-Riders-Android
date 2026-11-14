package com.theriders.domain.model.createride

/** Failures specific to place search / routing / photos. Backend failures use `RemoteError`. */
sealed interface CreateRideError {
    data object Network : CreateRideError

    /** Routes API found no road route between the waypoints. */
    data object NoRoute : CreateRideError

    /** Location permission missing or location unavailable. */
    data object LocationUnavailable : CreateRideError

    /** The picked image couldn't be read or decoded. */
    data object PhotoUnreadable : CreateRideError

    data class Unknown(val message: String?) : CreateRideError
}
