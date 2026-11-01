package com.theriders.ui.pages.login.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.domain.model.auth.LoginIdentifier
import com.theriders.domain.model.auth.Step1Session
import com.theriders.ui.pages.login.component.FieldError
import com.theriders.ui.pages.login.component.LoginBodyStyle
import com.theriders.ui.pages.login.component.LoginEyebrowStyle
import com.theriders.ui.pages.login.component.LoginTextField
import com.theriders.ui.pages.login.component.PrimaryPillButton
import com.theriders.ui.pages.login.component.StepScaffold
import com.theriders.ui.pages.login.contract.LoginIntent
import com.theriders.ui.pages.login.contract.LoginState
import com.theriders.ui.pages.login.contract.LoginStep
import com.theriders.ui.pages.login.contract.PasswordUiState
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.SteelGray

@Composable
fun PasswordScreen(
    state: LoginState,
    onIntent: (LoginIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val password = state.password
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    StepScaffold(
        eyebrow = stringResource(R.string.login_password_eyebrow),
        headline = stringResource(R.string.login_password_headline),
        onBack = { onIntent(LoginIntent.Back) },
        modifier = modifier,
        bottomBar = {
            PrimaryPillButton(
                text = stringResource(R.string.login_continue),
                onClick = { onIntent(LoginIntent.SubmitPassword) },
                enabled = password.canSubmit && !state.isBusy,
                isLoading = password.isLoading,
            )
        },
    ) {
        Text(
            text = stringResource(R.string.login_password_signing_in_as),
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
        Text(
            text = stringResource(R.string.login_label_password),
            style = LoginEyebrowStyle,
            color = SteelGray,
            modifier = Modifier.padding(start = 4.dp),
        )
        Spacer(Modifier.height(12.dp))
        LoginTextField(
            value = password.value,
            onValueChange = { onIntent(LoginIntent.PasswordChanged(it)) },
            placeholder = stringResource(R.string.login_hint_password),
            leadingIcon = R.drawable.ic_lock,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Go,
            onImeAction = { onIntent(LoginIntent.SubmitPassword) },
            isError = password.error != null,
            enabled = !password.isLoading,
            visualTransformation = if (password.isVisible) VisualTransformation.None else PasswordVisualTransformation(),
            focusRequester = focusRequester,
            trailing = {
                Icon(
                    painter = painterResource(if (password.isVisible) R.drawable.ic_eye_off else R.drawable.ic_eye),
                    contentDescription = stringResource(
                        if (password.isVisible) R.string.login_hide_password else R.string.login_show_password
                    ),
                    tint = SteelGray,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onIntent(LoginIntent.TogglePasswordVisibility) }
                        .padding(6.dp)
                        .size(22.dp),
                )
            },
        )
        FieldError(password.error)
    }
}

@Preview(heightDp = 840)
@Composable
private fun PasswordScreenPreview() {
    TheRidersTheme {
        PasswordScreen(
            state = LoginState(
                step = LoginStep.PASSWORD,
                step1 = Step1Session(
                    identifier = LoginIdentifier(IdentifierType.EMAIL, "rider@example.com"),
                    isPasswordSet = true,
                    step1Token = "token",
                    validTillEpochMillis = null,
                ),
                password = PasswordUiState(value = "secret", error = AuthError.InvalidCredentials),
            ),
            onIntent = {},
        )
    }
}
