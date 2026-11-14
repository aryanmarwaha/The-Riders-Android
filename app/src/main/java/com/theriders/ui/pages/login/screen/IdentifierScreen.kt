package com.theriders.ui.pages.login.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.theriders.R
import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.ui.pages.login.component.FieldError
import com.theriders.ui.pages.login.component.GoogleSignInButton
import com.theriders.ui.pages.login.component.IdentifierTabs
import com.theriders.ui.pages.login.component.LoginEyebrowStyle
import com.theriders.ui.pages.login.component.LoginHeadlineStyle
import com.theriders.ui.pages.login.component.LoginHero
import com.theriders.ui.pages.login.component.LoginTextField
import com.theriders.ui.pages.login.component.LoginTopBar
import com.theriders.ui.pages.login.component.OrDivider
import com.theriders.ui.pages.login.component.PrimaryPillButton
import com.theriders.ui.pages.login.component.TermsText
import com.theriders.ui.pages.login.contract.IdentifierUiState
import com.theriders.ui.pages.login.contract.LoginIntent
import com.theriders.ui.pages.login.contract.LoginState
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.SheetBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.fontFamily

@Composable
fun IdentifierScreen(
    state: LoginState,
    onIntent: (LoginIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val identifier = state.identifier

    val heroSectionHeight = 400.dp

    var topBarBottomY by remember { mutableFloatStateOf(0f) }
    var bottomSheetTopY by remember { mutableFloatStateOf(1f) }

    val isPinnedToTop by remember {
        derivedStateOf { bottomSheetTopY <= topBarBottomY + 4 }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SheetBlack)
            .navigationBarsPadding()
            .imePadding()
    ) {
        val colorAsState by animateColorAsState(
            targetValue = if (isPinnedToTop) SheetBlack else Color.Transparent,
            label = "topBarColorState",
        )
        val animateDpAsState by animateDpAsState(
            targetValue = if (isPinnedToTop) 0.dp else 36.dp,
            label = "bottomSheetTopRadius"
        )
        LoginTopBar(
            onSkip = { onIntent(LoginIntent.Skip) },
            skipEnabled = !state.isBusy,
            modifier = Modifier
                .zIndex(1f)
                .then(
                    if (isPinnedToTop) {
                        Modifier.background(colorAsState)
                    } else Modifier
                )
                .statusBarsPadding()
                .onGloballyPositioned { coordinates ->
                    topBarBottomY = coordinates.boundsInRoot().bottom
                }
        )
        LoginHero(
            modifier = Modifier.height(heroSectionHeight),
            imageModifier = Modifier
                .statusBarsPadding()
                .padding(top = 52.dp, bottom = 32.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = heroSectionHeight),
        ) {
            Column(
                modifier = Modifier
                    .offset(y = (-32).dp)
                    .onGloballyPositioned { coordinates ->
                        bottomSheetTopY = coordinates.positionInRoot().y
                    }
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(
                            topStart = animateDpAsState,
                            topEnd = animateDpAsState
                        )
                    )
                    .background(SheetBlack)
                    .padding(horizontal = 24.dp)
                    .padding(top = 36.dp, bottom = 8.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.login_headline),
                    style = LoginHeadlineStyle,
                    color = IceWhite,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.login_subtitle),
                    fontFamily = fontFamily,
                    fontSize = 15.sp,
                    color = SteelGray,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(32.dp))
                GoogleSignInButton(
                    onClick = { onIntent(LoginIntent.GoogleClicked) },
                    enabled = !state.isBusy,
                    isLoading = state.isGoogleLoading,
                )
                Spacer(Modifier.height(24.dp))
                OrDivider()
                if (identifier.showTypeTabs) {
                    IdentifierTabs(
                        selected = identifier.selectedType,
                        onSelect = { onIntent(LoginIntent.SelectIdentifierType(it)) },
                        enabled = !identifier.isLoading,
                    )
                }
                Spacer(Modifier.height(if (identifier.showTypeTabs) 28.dp else 24.dp))
                Text(
                    text = stringResource(
                        if (identifier.selectedType == IdentifierType.EMAIL) R.string.login_label_email
                        else R.string.login_label_phone
                    ),
                    style = LoginEyebrowStyle,
                    color = SteelGray,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp),
                )
                Spacer(Modifier.height(12.dp))
                IdentifierField(identifier, onIntent)
                FieldError(identifier.error)
                Spacer(Modifier.height(24.dp))
                PrimaryPillButton(
                    text = stringResource(R.string.login_continue),
                    onClick = { onIntent(LoginIntent.SubmitIdentifier) },
                    enabled = identifier.canSubmit && !state.isBusy,
                    isLoading = identifier.isLoading,
                    trailingIcon = R.drawable.ic_arrow_right,
                )
                Spacer(Modifier.height(24.dp))
                TermsText()
            }
        }
    }
}

@Composable
private fun IdentifierField(identifier: IdentifierUiState, onIntent: (LoginIntent) -> Unit) {
    val onChange: (String) -> Unit = { onIntent(LoginIntent.IdentifierChanged(it)) }
    val onSubmit = { onIntent(LoginIntent.SubmitIdentifier) }
    when (identifier.selectedType) {
        IdentifierType.EMAIL -> LoginTextField(
            value = identifier.email,
            onValueChange = onChange,
            placeholder = stringResource(R.string.login_hint_email),
            leadingIcon = R.drawable.ic_mail,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Go,
            onImeAction = onSubmit,
            isError = identifier.error != null,
            enabled = !identifier.isLoading,
        )

        IdentifierType.PHONE -> {
            LoginTextField(
                value = identifier.phone,
                onValueChange = onChange,
                placeholder = stringResource(R.string.login_hint_phone),
                leadingIcon = R.drawable.ic_phone,
                prefix = identifier.dialCode,
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Go,
                onImeAction = onSubmit,
                isError = identifier.error != null,
                enabled = !identifier.isLoading,
            )
        }
    }
}

@Preview(heightDp = 900)
@Composable
private fun IdentifierScreenEmailPreview() {
    TheRidersTheme { IdentifierScreen(state = LoginState(), onIntent = {}) }
}

@Preview(heightDp = 900)
@Composable
private fun IdentifierScreenPhoneErrorPreview() {
    TheRidersTheme {
        IdentifierScreen(
            state = LoginState(
                identifier = IdentifierUiState(
                    availableTypes = listOf(IdentifierType.EMAIL, IdentifierType.PHONE),
                    selectedType = IdentifierType.PHONE,
                    phone = "98765",
                    error = AuthError.InvalidPhone,
                )
            ),
            onIntent = {},
        )
    }
}
