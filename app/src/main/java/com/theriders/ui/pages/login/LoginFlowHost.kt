package com.theriders.ui.pages.login

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.domain.model.auth.AuthError
import com.theriders.ui.account.GoogleIdTokenResult
import com.theriders.ui.account.rememberAccountManager
import com.theriders.ui.pages.login.contract.LoginEffect
import com.theriders.ui.pages.login.contract.LoginIntent
import com.theriders.ui.pages.login.contract.LoginStep
import com.theriders.ui.pages.login.mapper.messageRes
import com.theriders.ui.pages.login.screen.IdentifierScreen
import com.theriders.ui.pages.login.screen.OtpScreen
import com.theriders.ui.pages.login.screen.PasswordScreen
import com.theriders.ui.pages.login.viewModels.LoginFlowViewModel
import com.theriders.ui.theme.SystemBarsTheme
import com.theriders.ui.theme.contants.SheetBlack
import kotlinx.coroutines.launch

/**
 * The single NavHost destination for the whole login flow.
 * Steps (identifier → OTP / password) are driven by [LoginStep] in state, not by nested routes,
 * so the reducer stays the only source of truth and one ViewModel spans the flow.
 */
@Composable
fun LoginFlowHost(
    onLoginCompleted: (LoginEffect.LoginCompleted) -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: LoginFlowViewModel = hiltViewModel<LoginFlowViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onIntent: (LoginIntent) -> Unit = remember(viewModel) { viewModel::handleIntent }

    val context = LocalContext.current
    val snackBarHostState = remember { SnackbarHostState() }
    // Needs the Activity context → created here, not by Hilt.
    val accountManager = rememberAccountManager()
    val currentOnLoginCompleted by rememberUpdatedState(onLoginCompleted)
    val currentOnContinueAsGuest by rememberUpdatedState(onContinueAsGuest)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                LoginEffect.LaunchGoogleSignIn -> launch {
                    when (val result = accountManager.requestGoogleIdToken()) {
                        is GoogleIdTokenResult.Success -> onIntent(
                            LoginIntent.GoogleIdTokenReceived(
                                result.idToken
                            )
                        )

                        is GoogleIdTokenResult.Failure -> onIntent(
                            LoginIntent.GoogleSignInFailed(
                                result.error
                            )
                        )
                    }
                }

                is LoginEffect.LoginCompleted -> currentOnLoginCompleted(effect)
                LoginEffect.ContinuedAsGuest -> currentOnContinueAsGuest()
                is LoginEffect.ShowError -> launch {
                    val error = effect.error
                    val message = (error as? AuthError.Unknown)?.message?.takeIf(String::isNotBlank)
                        ?: context.getString(error.messageRes())
                    snackBarHostState.showSnackbar(message)
                }
            }
        }
    }

    BackHandler(enabled = state.step != LoginStep.IDENTIFIER) { onIntent(LoginIntent.Back) }
    SystemBarsTheme()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SheetBlack)
    ) {
        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (slideInHorizontally { width -> if (forward) width else -width } + fadeIn()) togetherWith
                        (slideOutHorizontally { width -> if (forward) -width / 3 else width } + fadeOut())
            },
            label = "loginStep",
        ) { step ->
            when (step) {
                LoginStep.IDENTIFIER -> {
                    IdentifierScreen(state = state, onIntent = onIntent)
                }

                LoginStep.OTP -> {
                    OtpScreen(state = state, onIntent = onIntent)
                }

                LoginStep.PASSWORD -> {
                    PasswordScreen(state = state, onIntent = onIntent)
                }
            }
        }
        SnackbarHost(
            hostState = snackBarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(16.dp),
        )
    }
}


