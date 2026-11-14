package com.theriders.domain.model.profile

/** Who is looking at the app. */
sealed interface Viewer {
    data object Guest : Viewer
    data class Member(val profile: UserProfile) : Viewer
}
