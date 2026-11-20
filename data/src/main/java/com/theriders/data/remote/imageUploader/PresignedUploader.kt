package com.theriders.data.remote.imageUploader

import com.theriders.data.di.ApplicationKeys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named

/**
 * PUTs a file to a presigned storage URL. Uses the storage client, which has **no** auth interceptor: the API
 * token must never be sent to S3/MinIO.
 */
class PresignedUploader @Inject constructor(
    @Named(ApplicationKeys.CUSTOM_OK_HTTP_CLIENT_FOR_S3_UPLOADS) private val client: OkHttpClient,
) {

    /** @throws UploadRejectedException on a non-2xx answer, [IOException] on network failure. */
    suspend fun upload(
        url: String,
        method: String?,
        headers: Map<String, String>,
        file: File,
        contentType: String
    ) {
        withContext(Dispatchers.IO) {
            val body = file.asRequestBody(contentType.toMediaTypeOrNull())
            val request = Request.Builder()
                .url(url)
                .method(method?.uppercase() ?: "PUT", body)
                .apply {
                    headers.forEach { (name, value) ->
                        // OkHttp sets these itself from the body/URL.
                        if (!name.equals("Host", true) && !name.equals(
                                "Content-Length",
                                true
                            )
                        ) header(name, value)
                    }
                }
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw UploadRejectedException(response.code)
            }
        }
    }
}

/** Storage answered with a non-2xx status (expired URL, wrong content type, too large, …). */
class UploadRejectedException(val status: Int) : IOException("Upload rejected with HTTP $status")
