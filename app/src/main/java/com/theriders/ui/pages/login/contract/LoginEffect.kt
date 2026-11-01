package com.theriders.ui.pages.login.contract

import com.theriders.domain.model.auth.AuthError

/** One-shot events consumed by the UI. */
sealed interface LoginEffect {
    /** UI must obtain a Google ID token (needs an Activity) and report back with an intent. */
    data object LaunchGoogleSignIn : LoginEffect
    data class LoginCompleted(val isNewUser: Boolean, val profileComplete: Boolean) : LoginEffect
    data object ContinuedAsGuest : LoginEffect
    data class ShowError(val error: AuthError) : LoginEffect
}
