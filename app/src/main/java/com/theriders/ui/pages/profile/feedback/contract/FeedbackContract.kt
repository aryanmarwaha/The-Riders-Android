package com.theriders.ui.pages.profile.feedback.contract

import com.theriders.domain.feedback.model.FeedbackConfig
import com.theriders.domain.feedback.model.FeedbackLimits
import com.theriders.domain.feedback.model.MyRating
import com.theriders.domain.feedback.model.ReportType
import com.theriders.domain.model.common.RemoteError

/**
 * Feedback screen: rate the app, report a bug / share a suggestion, contact the developer. Needs a login: a guest is
 * sent to login first and comes back here on success.
 *
 * @param isGuest null until the session is known (nothing is drawn before that).
 * @param rating the saved rating; null while loading.
 * @param stars / [ratingComment] the edit in progress (start from [rating]).
 */
data class FeedbackState(
    val isGuest: Boolean? = null,
    val config: FeedbackConfig? = null,
    val rating: MyRating? = null,
    val ratingError: RemoteError? = null,
    val stars: Int = 0,
    val ratingComment: String = "",
    val savingRating: Boolean = false,
    val reportType: ReportType = ReportType.BUG,
    val reportText: String = "",
    val sendingReport: Boolean = false,
) {
    val canSaveRating: Boolean
        get() = !savingRating && stars in 1..5 &&
                (stars != rating?.stars || ratingComment.trim() != rating?.comment.orEmpty())

    val canSendReport: Boolean
        get() = !sendingReport && reportText.trim().length >= FeedbackLimits.MIN_REPORT_LENGTH
}

sealed interface FeedbackAction

sealed interface FeedbackIntent : FeedbackAction {
    data object BackClicked : FeedbackIntent

    /** Back on this screen after the login it opened (logged in or not). */
    data object ReturnedFromLogin : FeedbackIntent
    data class StarSelected(val stars: Int) : FeedbackIntent
    data class RatingCommentChanged(val text: String) : FeedbackIntent
    data object SaveRatingClicked : FeedbackIntent
    data object RetryRating : FeedbackIntent
    data class ReportTypeSelected(val type: ReportType) : FeedbackIntent
    data class ReportTextChanged(val text: String) : FeedbackIntent
    data object SendReportClicked : FeedbackIntent
    data object ContactClicked : FeedbackIntent
}

sealed interface FeedbackResult : FeedbackAction {
    data class SessionChanged(val isGuest: Boolean) : FeedbackResult
    data class ConfigLoaded(val config: FeedbackConfig) : FeedbackResult
    data class RatingLoaded(val rating: MyRating) : FeedbackResult
    data class RatingLoadFailed(val error: RemoteError) : FeedbackResult
    data class RatingSaved(val rating: MyRating) : FeedbackResult
    data class RatingSaveFailed(val error: RemoteError) : FeedbackResult
    data class ReportSent(val type: ReportType) : FeedbackResult
    data class ReportFailed(val error: RemoteError) : FeedbackResult
}

sealed interface FeedbackCommand {
    data object LoadConfig : FeedbackCommand
    data object LoadRating : FeedbackCommand
    data class SaveRating(val stars: Int, val comment: String) : FeedbackCommand
    data class SendReport(val type: ReportType, val message: String) : FeedbackCommand
}

sealed interface FeedbackEffect {
    data object Close : FeedbackEffect
    data object OpenLogin : FeedbackEffect
    data class OpenUrl(val url: String) : FeedbackEffect
    data class ShowMessage(val messageRes: Int) : FeedbackEffect
    data class ShowError(val error: RemoteError) : FeedbackEffect
}
