package com.theriders.graph

import kotlinx.serialization.Serializable

@Serializable
sealed interface Routes {
    @Serializable
    data object BottomNav : Routes

    /** Whole login flow (identifier → OTP / password) lives behind this single destination. */
    @Serializable
    data object Login : Routes
}
