package com.theriders.data.remote.api

import com.theriders.data.remote.dto.UserProfileDto
import retrofit2.http.GET

/** Backend: `/api/v1/users` (see NightRiderBackend/docs/API.md §3). Requires login. */
interface UsersApi {

    @GET("api/v1/users/me")
    suspend fun me(): UserProfileDto
}
