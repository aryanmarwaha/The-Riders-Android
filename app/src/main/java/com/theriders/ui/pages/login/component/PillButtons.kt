package com.theriders.ui.pages.login.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.FieldBorder
import com.theriders.ui.theme.contants.GoogleBlue
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.fontFamily
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import androidx.compose.foundation.layout.Column

@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    @DrawableRes trailingIcon: Int? = null,
) {
    val active = enabled || isLoading
    val contentColor = ObsidianBlack.copy(alpha = if (active) 1f else 0.8f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(CircleShape)
            .background(if (active) CyberCyan else CyberCyan.copy(alpha = 0.35f))
            .clickable(enabled = enabled && !isLoading, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = ObsidianBlack,
                strokeWidth = 2.5.dp,
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = text, style = LoginButtonTextStyle, color = contentColor)
                if (trailingIcon != null) {
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        painter = painterResource(trailingIcon),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun GoogleSignInButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(CircleShape)
            .border(1.dp, FieldBorder, CircleShape)
            .clickable(enabled = enabled && !isLoading, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isLoading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = IceWhite, strokeWidth = 2.5.dp)
        } else {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "G",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = GoogleBlue,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.login_continue_with_google),
                style = LoginButtonTextStyle,
                color = IceWhite,
            )
        }
    }
}

@Composable
fun OrDivider(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = FieldBorder)
        Text(
            text = stringResource(R.string.login_or),
            fontFamily = fontFamily,
            fontSize = 13.sp,
            color = SteelGray,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        HorizontalDivider(Modifier.weight(1f), color = FieldBorder)
    }
}

@Composable
fun TermsText(modifier: Modifier = Modifier) {
    val emphasis = SpanStyle(color = IceWhite.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
    val text = buildAnnotatedString {
        append(stringResource(R.string.login_terms_prefix))
        withStyle(emphasis) { append(stringResource(R.string.login_terms)) }
        append(stringResource(R.string.login_terms_and))
        withStyle(emphasis) { append(stringResource(R.string.login_privacy_policy)) }
        append(".")
    }
    Text(
        text = text,
        fontFamily = fontFamily,
        fontSize = 12.sp,
        color = SteelGray,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun PrimaryPillButtonPreview() {
    TheRidersTheme {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryPillButton(
                text = "Continue",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = R.drawable.ic_arrow_right
            )
            PrimaryPillButton(
                text = "Continue",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                isLoading = true
            )
            PrimaryPillButton(
                text = "Continue",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                enabled = false
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun GoogleSignInButtonPreview() {
    TheRidersTheme {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GoogleSignInButton(onClick = {}, modifier = Modifier.fillMaxWidth())
            GoogleSignInButton(onClick = {}, modifier = Modifier.fillMaxWidth(), isLoading = true)
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun OrDividerPreview() {
    TheRidersTheme { OrDivider(Modifier.padding(24.dp)) }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun TermsTextPreview() {
    TheRidersTheme { TermsText(Modifier.padding(24.dp)) }
}
