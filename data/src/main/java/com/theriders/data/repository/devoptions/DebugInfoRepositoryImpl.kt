package com.theriders.data.repository.devoptions

import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.google.firebase.messaging.FirebaseMessaging
import com.theriders.data.buildconfig.DeveloperOptionsConfig
import com.theriders.data.persistance.keystore.userSession.TokenCipher
import com.theriders.data.persistance.keystore.userSession.UserSessionPreferences
import com.theriders.domain.devoptions.model.AuthTokenInfo
import com.theriders.domain.devoptions.model.BuildInfo
import com.theriders.domain.devoptions.model.DecodedJwt
import com.theriders.domain.devoptions.model.PushTokenInfo
import com.theriders.domain.devoptions.repository.DebugInfoRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import javax.inject.Inject

/**
 * Developer options data. The access token is read straight from the session store (also when expired, unlike
 * `SessionTokenSource`) and decoded locally; its signature is not checked. Never log anything from here.
 */
class DebugInfoRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>,
    private val tokenCipher: TokenCipher,
    private val config: DeveloperOptionsConfig,
) : DebugInfoRepository {

    override suspend fun authToken(): AuthTokenInfo = withContext(Dispatchers.IO) {
        val encrypted = dataStore.data.first()[UserSessionPreferences.ENCRYPTED_ACCESS_TOKEN]
            ?: return@withContext AuthTokenInfo(raw = null, decoded = null)
        val token = tokenCipher.decrypt(encrypted) ?: return@withContext AuthTokenInfo(
            raw = null,
            decoded = null
        )
        AuthTokenInfo(raw = token, decoded = runCatching { decode(token) }.getOrNull())
    }

    override suspend fun pushToken(): PushTokenInfo {
        val token = try {
            FirebaseMessaging.getInstance().token.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null // Play services missing / Firebase not configured
        }
        return PushTokenInfo(
            token,
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        )
    }

    override fun buildInfo(): BuildInfo = BuildInfo(
        version = "${config.versionName} (${config.versionCode})",
        buildType = config.buildType,
        apiBaseUrl = config.apiBaseUrl,
        device = listOf(Build.MANUFACTURER, Build.MODEL).filter { it.isNotBlank() }.distinct()
            .joinToString(" "),
        androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    )

    /** `header.payload.signature`: Base64URL-decodes the first two parts. Throws on anything that isn't a JWT. */
    private fun decode(token: String): DecodedJwt {
        val parts = token.split('.')
        require(parts.size >= 2) { "not a JWT" }
        val header = JSONObject(base64Url(parts[0]))
        val payload = JSONObject(base64Url(parts[1]))
        val known = setOf("sub", "iss", "iat", "exp")
        val others = payload.keys().asSequence()
            .filter { it !in known }
            .sorted()
            .map { key -> key to display(payload.get(key)) }
            .toList()
        return DecodedJwt(
            headerJson = header.toString(2),
            payloadJson = payload.toString(2),
            algorithm = header.optString("alg").takeIf { it.isNotBlank() },
            subject = payload.optString("sub").takeIf { it.isNotBlank() },
            issuer = payload.optString("iss").takeIf { it.isNotBlank() },
            issuedAt = payload.optLong("iat", 0L).takeIf { it > 0 }?.let(Instant::ofEpochSecond),
            expiresAt = payload.optLong("exp", 0L).takeIf { it > 0 }?.let(Instant::ofEpochSecond),
            otherClaims = others,
        )
    }

    private fun base64Url(part: String): String =
        String(
            Base64.decode(part, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING),
            Charsets.UTF_8
        )

    private fun display(value: Any?): String = when (value) {
        is JSONArray -> (0 until value.length()).joinToString(", ") { value.opt(it).toString() }
        is JSONObject -> value.toString()
        null, JSONObject.NULL -> "null"
        else -> value.toString()
    }
}
