package org.rider.night.graph

import kotlinx.serialization.Serializable

@Serializable
sealed interface Routes {
    @Serializable
    data object BottomNav : Routes
}