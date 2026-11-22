package com.theriders.data.repository.feedback

import android.os.Build
import com.theriders.data.buildconfig.DeveloperOptionsConfig
import com.theriders.data.mapper.common.MapToSafeApiCall
import com.theriders.data.remote.feedback.FeedbackApi
import com.theriders.data.remote.feedback.MyRatingDto
import com.theriders.data.remote.feedback.RateRequestDto
import com.theriders.data.remote.feedback.ReportRequestDto
import com.theriders.domain.feedback.model.FeedbackConfig
import com.theriders.domain.feedback.model.MyRating
import com.theriders.domain.feedback.model.ReportType
import com.theriders.domain.feedback.repository.FeedbackRepository
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject

/** Sends app version and device with every rating / report (helps reproduce bugs); never logs the text. */
class FeedbackRepositoryImpl @Inject constructor(
    private val api: FeedbackApi,
    private val safeApiCall: MapToSafeApiCall,
    private val build: DeveloperOptionsConfig,
) : FeedbackRepository {

    override suspend fun config(): RemoteOutcome<FeedbackConfig> = io {
        FeedbackConfig(api.config().developerLinkedinUrl?.takeIf { it.isNotBlank() })
    }

    override suspend fun myRating(): RemoteOutcome<MyRating> = io { api.myRating().toDomain() }

    override suspend fun rate(stars: Int, comment: String?): RemoteOutcome<MyRating> = io {
        api.rate(RateRequestDto(stars, comment, appVersion(), osVersion(), deviceModel()))
            .toDomain()
    }

    override suspend fun report(type: ReportType, message: String): RemoteOutcome<Unit> = io {
        api.report(ReportRequestDto(type.name, message, appVersion(), osVersion(), deviceModel()))
        Unit
    }

    private suspend fun <T> io(block: suspend () -> T): RemoteOutcome<T> =
        withContext(Dispatchers.IO) { safeApiCall.call { block() } }

    private fun appVersion() = "${build.versionName} (${build.versionCode})"
    private fun osVersion() = "Android ${Build.VERSION.RELEASE}"
    private fun deviceModel() =
        listOf(Build.MANUFACTURER, Build.MODEL).filter { it.isNotBlank() }.distinct()
            .joinToString(" ").take(80)

    private fun MyRatingDto.toDomain() = MyRating(
        stars = stars,
        comment = comment,
        updatedAt = updatedAt?.let { runCatching { Instant.parse(it) }.getOrNull() },
    )
}
