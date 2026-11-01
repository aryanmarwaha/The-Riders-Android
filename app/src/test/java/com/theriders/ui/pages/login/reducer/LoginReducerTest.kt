package com.theriders.ui.pages.login.reducer

import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.domain.model.auth.LoginIdentifier
import com.theriders.domain.model.auth.OtpChannel
import com.theriders.domain.model.auth.OtpDispatch
import com.theriders.domain.model.auth.Step1Session
import com.theriders.ui.pages.login.contract.LoginAction
import com.theriders.ui.pages.login.contract.LoginCommand
import com.theriders.ui.pages.login.contract.LoginEffect
import com.theriders.ui.pages.login.contract.LoginIntent
import com.theriders.ui.pages.login.contract.LoginResult
import com.theriders.ui.pages.login.contract.LoginState
import com.theriders.ui.pages.login.contract.LoginStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginReducerTest {

    private val reducer = LoginReducer()

    private fun step1(
        isPasswordSet: Boolean,
        token: String = "t1",
        type: IdentifierType = IdentifierType.PHONE
    ) =
        Step1Session(
            identifier = LoginIdentifier(
                type,
                if (type == IdentifierType.PHONE) "+919876543210" else "a@b.co"
            ),
            isPasswordSet = isPasswordSet,
            step1Token = token,
            validTillEpochMillis = null,
        )

    /** Folds actions through the reducer, returning the last reduction. */
    private fun run(state: LoginState, vararg actions: LoginAction) =
        actions.drop(1).fold(reducer.reduce(state, actions.first())) { acc, action ->
            reducer.reduce(
                acc.state,
                action
            )
        }

    private fun onOtpStep(): LoginState = run(
        LoginState(),
        LoginIntent.SelectIdentifierType(IdentifierType.PHONE),
        LoginIntent.IdentifierChanged("98765 43210"),
        LoginIntent.SubmitIdentifier,
        LoginResult.IdentifySucceeded(step1(isPasswordSet = false)),
        LoginResult.OtpSent(
            "t1",
            OtpDispatch(expiresInSeconds = 300, resendAvailableInSeconds = 30)
        ),
    ).state

    @Test
    fun `phone input keeps digits only`() {
        val state = run(
            LoginState(),
            LoginIntent.SelectIdentifierType(IdentifierType.PHONE),
            LoginIntent.IdentifierChanged("(987) 65-43a210"),
        ).state
        assertEquals("9876543210", state.identifier.phone)
    }

    @Test
    fun `submit identifier starts loading and issues Identify`() {
        val r =
            run(LoginState(), LoginIntent.IdentifierChanged("a@b.co"), LoginIntent.SubmitIdentifier)
        assertTrue(r.state.identifier.isLoading)
        assertEquals(
            listOf(LoginCommand.Identify(IdentifierType.EMAIL, "a@b.co", "+91")),
            r.commands
        )
    }

    @Test
    fun `submit with empty input is ignored`() {
        val r = reducer.reduce(LoginState(), LoginIntent.SubmitIdentifier)
        assertFalse(r.state.identifier.isLoading)
        assertTrue(r.commands.isEmpty())
    }

    @Test
    fun `password account goes to password step`() {
        val r = run(
            LoginState(),
            LoginIntent.IdentifierChanged("a@b.co"),
            LoginIntent.SubmitIdentifier,
            LoginResult.IdentifySucceeded(step1(isPasswordSet = true, type = IdentifierType.EMAIL)),
        )
        assertEquals(LoginStep.PASSWORD, r.state.step)
        assertFalse(r.state.identifier.isLoading)
    }

    @Test
    fun `passwordless account requests OTP then shows OTP step with timer`() {
        val afterIdentify = run(
            LoginState(),
            LoginIntent.IdentifierChanged("a@b.co"),
            LoginIntent.SubmitIdentifier,
            LoginResult.IdentifySucceeded(step1(isPasswordSet = false)),
        )
        assertEquals(LoginStep.IDENTIFIER, afterIdentify.state.step)
        assertEquals(listOf(LoginCommand.RequestOtp("t1")), afterIdentify.commands)

        val sent =
            reducer.reduce(afterIdentify.state, LoginResult.OtpSent("t1", OtpDispatch(300, 30)))
        assertEquals(LoginStep.OTP, sent.state.step)
        assertEquals(30, sent.state.otp.resendSecondsLeft)
        assertTrue(sent.state.otp.hasRequestedCode)
        assertEquals(listOf(LoginCommand.StartResendTimer(30)), sent.commands)
        assertEquals("+91 9876543210", sent.state.destinationLabel)
    }

    @Test
    fun `stale OtpSent from an abandoned attempt is ignored`() {
        val state = onOtpStep()
        val back = reducer.reduce(state, LoginIntent.Back).state
        val stale = reducer.reduce(back, LoginResult.OtpSent("t1", OtpDispatch(300, 30)))
        assertEquals(LoginStep.IDENTIFIER, stale.state.step)
    }

    @Test
    fun `typing the last digit auto submits`() {
        val r = reducer.reduce(onOtpStep(), LoginIntent.OtpChanged("123456"))
        assertTrue(r.state.otp.isVerifying)
        assertEquals(listOf(LoginCommand.VerifyOtp("t1", "123456")), r.commands)
    }

    @Test
    fun `wrong code clears input and shows error`() {
        val verifying = reducer.reduce(onOtpStep(), LoginIntent.OtpChanged("123456")).state
        val r = reducer.reduce(verifying, LoginResult.OtpVerificationFailed(AuthError.OtpInvalid))
        assertEquals("", r.state.otp.code)
        assertEquals(AuthError.OtpInvalid, r.state.otp.error)
        assertFalse(r.state.otp.isVerifying)
    }

    @Test
    fun `expired step1 token sends rider back to identifier`() {
        val verifying = reducer.reduce(onOtpStep(), LoginIntent.OtpChanged("123456")).state
        val r = reducer.reduce(verifying, LoginResult.OtpVerificationFailed(AuthError.Step1Expired))
        assertEquals(LoginStep.IDENTIFIER, r.state.step)
        assertNull(r.state.step1)
        assertEquals(AuthError.Step1Expired, r.state.identifier.error)
        assertTrue(LoginCommand.CancelResendTimer in r.commands)
    }

    @Test
    fun `resend is blocked while timer runs and allowed after`() {
        val state = onOtpStep()
        assertTrue(reducer.reduce(state, LoginIntent.ResendOtp(OtpChannel.SMS)).commands.isEmpty())

        val ready = reducer.reduce(state, LoginResult.ResendTimerTicked(0)).state
        val r = reducer.reduce(ready, LoginIntent.ResendOtp(OtpChannel.WHATSAPP))
        assertEquals(listOf(LoginCommand.ResendOtp("t1", OtpChannel.WHATSAPP)), r.commands)
        assertTrue(r.state.otp.isSending)
    }

    @Test
    fun `delivery failure still opens OTP step with retry available`() {
        val requesting = run(
            LoginState(),
            LoginIntent.IdentifierChanged("a@b.co"),
            LoginIntent.SubmitIdentifier,
            LoginResult.IdentifySucceeded(step1(isPasswordSet = false)),
        ).state
        val r =
            reducer.reduce(requesting, LoginResult.OtpSendFailed("t1", AuthError.OtpDeliveryFailed))
        assertEquals(LoginStep.OTP, r.state.step)
        assertTrue(r.state.otp.canResend)
        assertFalse(r.state.otp.hasRequestedCode)

        // Retry uses /otp/request because no code was ever sent.
        val retry = reducer.reduce(r.state, LoginIntent.ResendOtp(OtpChannel.SMS))
        assertEquals(listOf(LoginCommand.RequestOtp("t1")), retry.commands)
    }

    @Test
    fun `login success emits LoginCompleted`() {
        val verifying = reducer.reduce(onOtpStep(), LoginIntent.OtpChanged("123456")).state
        val r = reducer.reduce(
            verifying,
            LoginResult.LoginSucceeded(isNewUser = true, profileComplete = false)
        )
        assertEquals(
            listOf(LoginEffect.LoginCompleted(isNewUser = true, profileComplete = false)),
            r.effects
        )
        assertTrue(r.state.isFinishing)
    }

    @Test
    fun `password account without password falls back to OTP`() {
        val onPassword = run(
            LoginState(),
            LoginIntent.IdentifierChanged("a@b.co"),
            LoginIntent.SubmitIdentifier,
            LoginResult.IdentifySucceeded(step1(isPasswordSet = true)),
            LoginIntent.PasswordChanged("secret"),
            LoginIntent.SubmitPassword,
        )
        assertEquals(listOf(LoginCommand.VerifyPassword("t1", "secret")), onPassword.commands)
        val r = reducer.reduce(
            onPassword.state,
            LoginResult.PasswordLoginFailed(AuthError.OtpLoginRequired)
        )
        assertEquals(LoginStep.OTP, r.state.step)
        assertEquals(listOf(LoginCommand.RequestOtp("t1")), r.commands)
    }

    @Test
    fun `skip saves guest mode then emits ContinuedAsGuest`() {
        val skip = reducer.reduce(LoginState(), LoginIntent.Skip)
        assertTrue(LoginCommand.ContinueAsGuest in skip.commands)
        val saved = reducer.reduce(skip.state, LoginResult.GuestModeSaved)
        assertEquals(listOf(LoginEffect.ContinuedAsGuest), saved.effects)
    }

    @Test
    fun `google unavailable shows error and stops loading`() {
        val clicked = reducer.reduce(LoginState(), LoginIntent.GoogleClicked)
        assertEquals(listOf(LoginEffect.LaunchGoogleSignIn), clicked.effects)
        val failed = reducer.reduce(
            clicked.state,
            LoginIntent.GoogleSignInFailed(AuthError.GoogleSignInUnavailable)
        )
        assertFalse(failed.state.isGoogleLoading)
        assertEquals(
            listOf(LoginEffect.ShowError(AuthError.GoogleSignInUnavailable)),
            failed.effects
        )
    }
}
