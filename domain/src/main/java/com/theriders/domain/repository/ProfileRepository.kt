package com.theriders.domain.repository

import com.theriders.domain.model.profile.UserProfile

/** The logged-in user's profile (`/api/v1/users/me`). */
interface ProfileRepository {

    suspend fun getMyProfile(): RemoteOutcome<UserProfile>
}
