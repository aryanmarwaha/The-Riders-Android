package com.theriders.data.mapper.common

import com.theriders.data.remote.common.ProblemDetailsDto
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.common.RemoteError
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.time.format.DateTimeParseException
import javax.inject.Inject

/** Runs a Retrofit call and turns every failure into a typed [RemoteError] (backend Problem Details `code`). */
class MapToSafeApiCall @Inject constructor(
    private val json: Json,
) {
    suspend fun <T> call(block: suspend () -> T): DomainResult<T, RemoteError> = try {
        DomainResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        DomainResult.Failure(fromHttp(e))
    } catch (e: IOException) {
        DomainResult.Failure(RemoteError.Network)
    } catch (e: SerializationException) {
        DomainResult.Failure(RemoteError.Unknown(code = null, message = null))
    } catch (e: DateTimeParseException) {
        DomainResult.Failure(RemoteError.Unknown(code = null, message = null))
    }

    private fun fromHttp(e: HttpException): RemoteError {
        val problem = e.response()?.errorBody()?.use { body ->
            runCatching {
                json.decodeFromString(
                    ProblemDetailsDto.serializer(),
                    body.string()
                )
            }.getOrNull()
        }
        return map(e.code(), problem?.code, problem?.detail)
    }

    internal fun map(status: Int, code: String?, detail: String?): RemoteError = when {
        code == "LOGIN_REQUIRED" -> RemoteError.LoginRequired
        code == "UNAUTHORIZED" || status == 401 -> RemoteError.SessionExpired
        status == 404 -> RemoteError.NotFound
        else -> RemoteError.Unknown(code, detail)
    }
}
