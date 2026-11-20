package com.theriders.data.remote.interceptors

import com.theriders.data.persistance.dataStore.auth.SessionTokenSource
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Adds `Authorization: Bearer <token>` when a user is logged in. Guests (and expired sessions) send no header, so
 * public endpoints such as ride discovery still work. Requests that already carry an Authorization header are left
 * alone. Only the app's API client uses this interceptor — image downloads go through Coil's own client, because
 * presigned storage URLs must not carry the API token.
 */
class AuthTokenInterceptor @Inject constructor(
    private val tokenSource: SessionTokenSource,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header(AUTHORIZATION) != null) return chain.proceed(request)
        val token = tokenSource.currentToken() ?: return chain.proceed(request)
        return chain.proceed(request.newBuilder().header(AUTHORIZATION, "Bearer $token").build())
    }

    private companion object {
        const val AUTHORIZATION = "Authorization"
    }
}
