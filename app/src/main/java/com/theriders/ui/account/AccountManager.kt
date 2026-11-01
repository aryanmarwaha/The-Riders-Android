package com.theriders.ui.account

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.theriders.BuildConfig
import com.theriders.domain.model.auth.AuthError
import kotlinx.coroutines.CancellationException

sealed interface GoogleIdTokenResult {
    data class Success(val idToken: String) : GoogleIdTokenResult
    data class Failure(val error: AuthError) : GoogleIdTokenResult
}

/**
 * Device-account operations that need an Activity context (Credential Manager shows system UI).
 *
 * Deliberately NOT managed by Hilt: create it in the UI with [rememberAccountManager] so it never
 * outlives the screen and no Activity leaks into a ViewModel or a Hilt component.
 */
class AccountManager(
    private val activityContext: Context,
    private val googleWebClientId: String = BuildConfig.GOOGLE_WEB_CLIENT_ID,
) {
    private val credentialManager = CredentialManager.create(activityContext)

    /** Shows the Google account picker and returns an ID token for the backend's Web client ID. */
    suspend fun requestGoogleIdToken(): GoogleIdTokenResult {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false) // true = only accounts that already used this app
            .setServerClientId(googleWebClientId)
            .setAutoSelectEnabled(true) // returning users with one account sign in without a picker
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val credential = credentialManager.getCredential(
                context = activityContext,
                request = request
            ).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenResult.Success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                GoogleIdTokenResult.Failure(AuthError.InvalidGoogleToken)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            GoogleIdTokenResult.Failure(AuthError.GoogleSignInCancelled)
        } catch (e: NoCredentialException) {
            GoogleIdTokenResult.Failure(AuthError.GoogleAccountNotFound)
        } catch (e: GoogleIdTokenParsingException) {
            GoogleIdTokenResult.Failure(AuthError.InvalidGoogleToken)
        } catch (e: GetCredentialException) {
            GoogleIdTokenResult.Failure(AuthError.GoogleSignInUnavailable)
        }
    }

    /** Call on logout so auto-select doesn't silently sign the same account back in. */
    suspend fun clearCredentials() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (_: ClearCredentialException) {
            // Nothing to clear / provider unavailable — safe to ignore on logout.
        }
    }
}

/** Creates an [AccountManager] bound to the current Activity for as long as this composable is shown. */
@Composable
fun rememberAccountManager(): AccountManager {
    val context = LocalContext.current
    return remember(context) { AccountManager(context) }
}
