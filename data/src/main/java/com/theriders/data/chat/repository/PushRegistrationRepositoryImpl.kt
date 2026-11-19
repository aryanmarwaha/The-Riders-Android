package com.theriders.data.chat.repository

import android.content.Context
import com.google.firebase.messaging.FirebaseMessaging
import com.theriders.data.chat.remote.ChatApi
import com.theriders.data.chat.remote.RegisterDeviceRequestDto
import com.theriders.data.chat.sync.ChatOutbox
import com.theriders.data.remote.error.RemoteErrorMapper
import com.theriders.data.repository.UserSessionRepositoryImpl
import com.theriders.domain.chat.repository.PushRegistrationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Keeps the backend's list of this phone's FCM token current (API.md §5.14). Best effort: failures are ignored and
 * the next app start registers again (the PUT is idempotent). The token is never logged.
 */
class PushRegistrationRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ChatApi,
    private val session: UserSessionRepositoryImpl,
    private val errors: RemoteErrorMapper,
    private val outbox: ChatOutbox,
) : PushRegistrationRepository {

    override suspend fun registerCurrentToken() {
        if (session.currentSession() == null) return
        val token = currentToken() ?: return
        register(token)
    }

    override suspend fun onNewToken(token: String) {
        if (session.currentSession() == null) return
        register(token)
    }

    override suspend fun unregister() {
        outbox.cancelAll()
        if (session.currentSession() == null) return
        val token = currentToken() ?: return
        withContext(Dispatchers.IO) { errors.call { api.unregisterDevice(token) } }
        // A fresh token for whoever logs in next.
        runCatching { FirebaseMessaging.getInstance().deleteToken().await() }
    }

    private suspend fun register(token: String) {
        withContext(Dispatchers.IO) {
            errors.call {
                api.registerDevice(
                    RegisterDeviceRequestDto(
                        token,
                        PLATFORM,
                        appVersion()
                    )
                )
            }
        }
    }

    private suspend fun currentToken(): String? = try {
        FirebaseMessaging.getInstance().token.await()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null // Play services missing / Firebase not configured
    }

    private fun appVersion(): String? =
        runCatching {
            context.packageManager.getPackageInfo(
                context.packageName,
                0
            ).versionName
        }.getOrNull()

    private companion object {
        const val PLATFORM = "ANDROID"
    }
}
