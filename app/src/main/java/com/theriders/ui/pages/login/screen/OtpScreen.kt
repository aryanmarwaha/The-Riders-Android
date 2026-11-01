package com.theriders.ui.pages.login.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.domain.model.auth.LoginIdentifier
import com.theriders.domain.model.auth.OtpChannel
import com.theriders.domain.model.auth.Step1Session
import com.theriders.ui.pages.login.component.FieldError
import com.theriders.ui.pages.login.component.LoginBodyStyle
import com.theriders.ui.pages.login.component.OtpCodeInput
import com.theriders.ui.pages.login.component.PrimaryPillButton
import com.theriders.ui.pages.login.component.StepScaffold
import com.theriders.ui.pages.login.contract.LoginIntent
import com.theriders.ui.pages.login.contract.LoginState
import com.theriders.ui.pages.login.contract.LoginStep
import com.theriders.ui.pages.login.contract.OtpUiState
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.OtpBoxFill
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.fontFamily

@Composable
fun OtpScreen(
    state: LoginState,
    onIntent: (LoginIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val otp = state.otp
    StepScaffold(
        eyebrow = stringResource(R.string.login_otp_eyebrow),
        headline = stringResource(R.string.login_otp_headline),
        onBack = { onIntent(LoginIntent.Back) },
        modifier = modifier,
        bottomBar = {
            PrimaryPillButton(
                text = stringResource(R.string.login_continue),
                onClick = { onIntent(LoginIntent.SubmitOtp) },
                enabled = otp.canSubmit,
                isLoading = otp.isVerifying,
            )
        },
    ) {
        Text(
            text = stringResource(R.string.login_otp_sent_to),
            style = LoginBodyStyle,
            color = SteelGray
        )
        Text(
            text = state.destinationLabel,
            style = LoginBodyStyle,
            fontWeight = FontWeight.SemiBold,
            color = IceWhite,
        )
        Spacer(Modifier.height(28.dp))
        OtpCodeInput(
            code = otp.code,
            length = otp.length,
            onCodeChange = { onIntent(LoginIntent.OtpChanged(it)) },
            isError = otp.error != null,
            enabled = !otp.isVerifying,
            onDone = { onIntent(LoginIntent.SubmitOtp) },
        )
        FieldError(otp.error)
        Spacer(Modifier.height(24.dp))
        ResendStatus(otp)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            state.otpChannels.forEach { channel ->
                ResendChip(
                    channel = channel,
                    enabled = otp.canResend,
                    onClick = { onIntent(LoginIntent.ResendOtp(channel)) },
                )
            }
        }
    }
}

@Composable
private fun ResendStatus(otp: OtpUiState) {
    val text = when {
        otp.isSending -> buildAnnotatedString { append(stringResource(R.string.login_otp_sending)) }
        else -> buildAnnotatedString {
            withStyle(SpanStyle(color = IceWhite.copy(alpha = 0.85f))) {
                append(stringResource(R.string.login_otp_not_received))
            }
            withStyle(SpanStyle(color = SteelGray)) {
                if (otp.resendSecondsLeft > 0) {
                    append(
                        stringResource(
                            R.string.login_otp_request_again_in,
                            formatSeconds(otp.resendSecondsLeft)
                        )
                    )
                } else {
                    append(stringResource(R.string.login_otp_request_again))
                }
            }
        }
    }
    Text(text = text, fontFamily = fontFamily, fontSize = 16.sp, color = SteelGray)
}

@Composable
private fun ResendChip(channel: OtpChannel, enabled: Boolean, onClick: () -> Unit) {
    val (icon, label) = channel.chipContent()
    val contentColor = if (enabled) IceWhite else SteelGray.copy(alpha = 0.6f)
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(OtpBoxFill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(label),
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = contentColor,
        )
    }
}

private fun OtpChannel.chipContent(): Pair<Int, Int> = when (this) {
    OtpChannel.SMS -> R.drawable.ic_message to R.string.login_channel_sms
    OtpChannel.WHATSAPP -> R.drawable.ic_phone to R.string.login_channel_whatsapp
    OtpChannel.EMAIL -> R.drawable.ic_mail to R.string.login_channel_email
}

private fun formatSeconds(totalSeconds: Int): String =
    "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)

private val previewState = LoginState(
    step = LoginStep.OTP,
    step1 = Step1Session(
        identifier = LoginIdentifier(IdentifierType.PHONE, "+919876543210"),
        isPasswordSet = false,
        step1Token = "token",
        validTillEpochMillis = null,
    ),
    otp = OtpUiState(hasRequestedCode = true, resendSecondsLeft = 27),
)

@Preview(heightDp = 840)
@Composable
private fun OtpScreenPreview() {
    TheRidersTheme { OtpScreen(state = previewState, onIntent = {}) }
}

@Preview(heightDp = 840)
@Composable
private fun OtpScreenErrorPreview() {
    TheRidersTheme {
        OtpScreen(
            state = previewState.copy(
                otp = OtpUiState(
                    code = "1234",
                    error = AuthError.OtpInvalid
                )
            ),
            onIntent = {},
        )
    }
}
