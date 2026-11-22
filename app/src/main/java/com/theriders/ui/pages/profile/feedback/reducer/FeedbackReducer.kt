package com.theriders.ui.pages.profile.feedback.reducer

import com.theriders.R
import com.theriders.domain.feedback.model.FeedbackLimits
import com.theriders.domain.feedback.model.ReportType
import com.theriders.domain.model.common.RemoteError
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.profile.feedback.contract.FeedbackAction
import com.theriders.ui.pages.profile.feedback.contract.FeedbackCommand
import com.theriders.ui.pages.profile.feedback.contract.FeedbackEffect
import com.theriders.ui.pages.profile.feedback.contract.FeedbackIntent
import com.theriders.ui.pages.profile.feedback.contract.FeedbackResult
import com.theriders.ui.pages.profile.feedback.contract.FeedbackState
import javax.inject.Inject

private typealias FeedbackReduction = Reduction<FeedbackState, FeedbackCommand, FeedbackEffect>

/**
 * Guests: the first time the session is known as guest, login opens; coming back still a guest closes the screen.
 * Logged in: config + the saved rating load. The typed report is kept after a failed send.
 */
class FeedbackReducer @Inject constructor() :
    Reducer<FeedbackState, FeedbackAction, FeedbackCommand, FeedbackEffect> {

    override fun reduce(state: FeedbackState, action: FeedbackAction): FeedbackReduction =
        when (action) {
            FeedbackIntent.BackClicked -> FeedbackReduction(
                state,
                effects = listOf(FeedbackEffect.Close)
            )

            FeedbackIntent.ReturnedFromLogin ->
                if (state.isGuest == true) FeedbackReduction(
                    state,
                    effects = listOf(FeedbackEffect.Close)
                )
                else FeedbackReduction(state)

            is FeedbackIntent.StarSelected -> FeedbackReduction(
                state.copy(
                    stars = action.stars.coerceIn(
                        1,
                        5
                    )
                )
            )

            is FeedbackIntent.RatingCommentChanged ->
                FeedbackReduction(state.copy(ratingComment = action.text.take(FeedbackLimits.MAX_RATING_COMMENT_LENGTH)))

            FeedbackIntent.SaveRatingClicked ->
                if (!state.canSaveRating) FeedbackReduction(state)
                else FeedbackReduction(
                    state.copy(savingRating = true),
                    commands = listOf(FeedbackCommand.SaveRating(state.stars, state.ratingComment)),
                )

            FeedbackIntent.RetryRating ->
                FeedbackReduction(
                    state.copy(ratingError = null),
                    commands = listOf(FeedbackCommand.LoadRating)
                )

            is FeedbackIntent.ReportTypeSelected -> FeedbackReduction(state.copy(reportType = action.type))

            is FeedbackIntent.ReportTextChanged ->
                FeedbackReduction(state.copy(reportText = action.text.take(FeedbackLimits.MAX_REPORT_LENGTH)))

            FeedbackIntent.SendReportClicked ->
                if (!state.canSendReport) FeedbackReduction(state)
                else FeedbackReduction(
                    state.copy(sendingReport = true),
                    commands = listOf(
                        FeedbackCommand.SendReport(
                            state.reportType,
                            state.reportText
                        )
                    ),
                )

            FeedbackIntent.ContactClicked -> {
                val url = state.config?.developerLinkedInUrl
                if (url == null) FeedbackReduction(state) else FeedbackReduction(
                    state,
                    effects = listOf(FeedbackEffect.OpenUrl(url))
                )
            }

            is FeedbackResult.SessionChanged ->
                if (action.isGuest) {
                    // First time: go log in (back here on success). A logout while open just closes the screen.
                    val effect =
                        if (state.isGuest == null) FeedbackEffect.OpenLogin else FeedbackEffect.Close
                    FeedbackReduction(state.copy(isGuest = true), effects = listOf(effect))
                } else {
                    FeedbackReduction(
                        state.copy(isGuest = false, ratingError = null),
                        commands = listOf(FeedbackCommand.LoadConfig, FeedbackCommand.LoadRating),
                    )
                }

            is FeedbackResult.ConfigLoaded -> FeedbackReduction(state.copy(config = action.config))

            is FeedbackResult.RatingLoaded -> FeedbackReduction(
                state.copy(
                    rating = action.rating,
                    ratingError = null,
                    // Don't overwrite stars the rider already tapped while it loaded.
                    stars = if (state.stars == 0) action.rating.stars ?: 0 else state.stars,
                    ratingComment = state.ratingComment.ifEmpty { action.rating.comment.orEmpty() },
                )
            )

            is FeedbackResult.RatingLoadFailed -> loginOr(
                state.copy(ratingError = action.error),
                action.error,
                showError = false
            )

            is FeedbackResult.RatingSaved -> FeedbackReduction(
                state.copy(
                    rating = action.rating,
                    savingRating = false,
                    stars = action.rating.stars ?: state.stars,
                    ratingComment = action.rating.comment.orEmpty(),
                ),
                effects = listOf(FeedbackEffect.ShowMessage(R.string.feedback_rate_saved)),
            )

            is FeedbackResult.RatingSaveFailed -> loginOr(
                state.copy(savingRating = false),
                action.error,
                showError = true
            )

            is FeedbackResult.ReportSent -> FeedbackReduction(
                state.copy(sendingReport = false, reportText = ""),
                effects = listOf(
                    FeedbackEffect.ShowMessage(
                        if (action.type == ReportType.BUG) R.string.feedback_bug_sent else R.string.feedback_suggestion_sent
                    )
                ),
            )

            is FeedbackResult.ReportFailed -> loginOr(
                state.copy(sendingReport = false),
                action.error,
                showError = true
            )
        }

    /** An expired session sends the rider to login; other errors show a message (or stay inline). */
    private fun loginOr(
        state: FeedbackState,
        error: RemoteError,
        showError: Boolean
    ): FeedbackReduction = when {
        error == RemoteError.LoginRequired || error == RemoteError.SessionExpired ->
            FeedbackReduction(state, effects = listOf(FeedbackEffect.OpenLogin))

        showError -> FeedbackReduction(state, effects = listOf(FeedbackEffect.ShowError(error)))
        else -> FeedbackReduction(state)
    }
}
