package com.theriders.domain.feedback.usecase

import com.theriders.domain.feedback.model.FeedbackConfig
import com.theriders.domain.feedback.model.MyRating
import com.theriders.domain.feedback.model.ReportType
import com.theriders.domain.feedback.repository.FeedbackRepository
import com.theriders.domain.repository.RemoteOutcome
import javax.inject.Inject

class GetFeedbackConfigUseCase @Inject constructor(private val repository: FeedbackRepository) {
    suspend operator fun invoke(): RemoteOutcome<FeedbackConfig> = repository.config()
}

class GetMyRatingUseCase @Inject constructor(private val repository: FeedbackRepository) {
    suspend operator fun invoke(): RemoteOutcome<MyRating> = repository.myRating()
}

class RateAppUseCase @Inject constructor(private val repository: FeedbackRepository) {
    suspend operator fun invoke(stars: Int, comment: String): RemoteOutcome<MyRating> =
        repository.rate(stars.coerceIn(1, 5), comment.trim().takeIf { it.isNotEmpty() })
}

class SendFeedbackReportUseCase @Inject constructor(private val repository: FeedbackRepository) {
    suspend operator fun invoke(type: ReportType, message: String): RemoteOutcome<Unit> =
        repository.report(type, message.trim())
}
