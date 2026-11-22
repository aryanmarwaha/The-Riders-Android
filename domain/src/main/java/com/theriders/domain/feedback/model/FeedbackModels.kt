package com.theriders.domain.feedback.model

import java.time.Instant

/** Server settings for the Feedback screen. [developerLinkedInUrl] null = hide "Contact the developer". */
data class FeedbackConfig(val developerLinkedInUrl: String?)

/** The viewer's app rating; [stars] null = not rated yet. */
data class MyRating(val stars: Int?, val comment: String?, val updatedAt: Instant?) {
    companion object {
        val NONE = MyRating(null, null, null)
    }
}

/** What a written report is about. */
enum class ReportType { BUG, SUGGESTION }

object FeedbackLimits {
    const val MIN_REPORT_LENGTH = 10
    const val MAX_REPORT_LENGTH = 2000
    const val MAX_RATING_COMMENT_LENGTH = 1000
}
