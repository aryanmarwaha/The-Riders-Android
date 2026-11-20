package com.theriders.data.remote.interceptors

import android.content.Context
import android.content.pm.PackageManager
import com.theriders.data.buildconfig.MapsConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.Interceptor
import okhttp3.Response
import java.security.MessageDigest
import javax.inject.Inject

/**
 * For Google REST APIs (Routes): adds the API key plus `X-Android-Package` / `X-Android-Cert`, so a key restricted
 * to "Android apps" in Cloud Console also accepts these calls. Only the Google client uses this interceptor.
 */
class GoogleApiKeyInterceptor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val config: MapsConfig,
) : Interceptor {

    private val certSha1: String? by lazy { signingCertSha1() }

    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder()
            .header("X-Goog-Api-Key", config.apiKey)
            .header("X-Android-Package", context.packageName)
        certSha1?.let { builder.header("X-Android-Cert", it) }
        return chain.proceed(builder.build())
    }

    @Suppress("DEPRECATION")
    private fun signingCertSha1(): String? = runCatching {
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_SIGNING_CERTIFICATES
        )
        val cert = info.signingInfo?.apkContentsSigners?.firstOrNull() ?: return@runCatching null
        MessageDigest.getInstance("SHA-1").digest(cert.toByteArray())
            .joinToString("") { "%02X".format(it) }
    }.getOrNull()
}
