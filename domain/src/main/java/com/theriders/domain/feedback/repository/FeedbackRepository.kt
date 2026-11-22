package com.theriders.domain.feedback.repository

import com.theriders.domain.feedback.model.FeedbackConfig
import com.theriders.domain.feedback.model.MyRating
import com.theriders.domain.feedback.model.ReportType
import com.theriders.domain.repository.RemoteOutcome

/** `/api/v1/feedback`: app rating, bug reports and suggestions (all but [config] need a login). */
interface FeedbackRepository {
    suspend fun config(): RemoteOutcome<FeedbackConfig>
    suspend fun myRating(): RemoteOutcome<MyRating>

    /** Creates or updates the viewer's single rating. App version and device are sent along. */
    suspend fun rate(stars: Int, comment: String?): RemoteOutcome<MyRating>

    suspend fun report(type: ReportType, message: String): RemoteOutcome<Unit>
}
