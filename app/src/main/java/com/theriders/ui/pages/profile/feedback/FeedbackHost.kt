package com.theriders.ui.pages.profile.feedback

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.R
import com.theriders.domain.model.common.RemoteError
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.feedback.contract.FeedbackEffect
import com.theriders.ui.pages.profile.feedback.contract.FeedbackIntent
import com.theriders.ui.pages.profile.feedback.screen.FeedbackScreen
import com.theriders.ui.pages.profile.feedback.viewModels.FeedbackViewModel

/**
 * `Routes.Feedback`. A guest is sent to login first; login pops back here, so a successful login lands on the form and
 * backing out of login closes it.
 */
@Composable
fun FeedbackHost(onClose: () -> Unit, onOpenLogin: () -> Unit) {
    val viewModel: FeedbackViewModel = hiltViewModel<FeedbackViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    val login by rememberUpdatedState(onOpenLogin)
    // Set when this screen opened login; the next resume means the rider came back (logged in or not).
    val awaitingLogin = remember { booleanArrayOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (awaitingLogin[0]) {
            awaitingLogin[0] = false
            viewModel.handleIntent(FeedbackIntent.ReturnedFromLogin)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                FeedbackEffect.Close -> close()
                FeedbackEffect.OpenLogin -> {
                    awaitingLogin[0] = true
                    login()
                }

                is FeedbackEffect.OpenUrl -> try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(effect.url)))
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.feedback_no_browser, Toast.LENGTH_SHORT).show()
                }

                is FeedbackEffect.ShowMessage ->
                    Toast.makeText(context, effect.messageRes, Toast.LENGTH_SHORT).show()

                is FeedbackEffect.ShowError -> {
                    val code = (effect.error as? RemoteError.Unknown)?.code
                    if (code == "FEEDBACK_LIMIT") Toast.makeText(
                        context,
                        R.string.feedback_limit,
                        Toast.LENGTH_LONG
                    ).show()
                    else Toast.makeText(
                        context,
                        ProfileFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    FeedbackScreen(state = state, onIntent = viewModel::handleIntent)
}
