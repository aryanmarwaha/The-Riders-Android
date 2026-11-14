package com.theriders.ui.pages.login.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.domain.model.auth.AuthError
import com.theriders.ui.pages.login.mapper.text
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.FieldBorder
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.fontFamily
import com.theriders.ui.preview.PreviewSamples
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement

/** Rounded outlined field from the design: cyan icon, optional dial-code prefix, optional trailing action. */
@Composable
fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    @DrawableRes leadingIcon: Int,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {},
    isError: Boolean = false,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    focusRequester: FocusRequester? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> CoralRed
        isFocused -> CyberCyan.copy(alpha = 0.6f)
        else -> FieldBorder
    }
    val textStyle = TextStyle(fontFamily = fontFamily, fontSize = 17.sp, color = IceWhite)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { isFocused = it.isFocused },
        enabled = enabled,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(CyberCyan),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onAny = { onImeAction() }),
        visualTransformation = visualTransformation,
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(14.dp))
                if (prefix != null) {
                    Text(
                        text = prefix,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = IceWhite,
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(FieldBorder)
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = textStyle,
                            color = SteelGray.copy(alpha = 0.7f)
                        )
                    }
                    innerTextField()
                }
                trailing?.invoke()
            }
        },
    )
}

@Composable
fun FieldError(error: AuthError?, modifier: Modifier = Modifier) {
    if (error == null) return
    Text(
        text = error.text(),
        fontFamily = fontFamily,
        fontSize = 14.sp,
        color = CoralRed,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 10.dp),
    )
}

@Preview
@Composable
private fun LoginTextFieldPreview() {
    TheRidersTheme() {
        LoginTextField(
            value = "",
            onValueChange = {},
            placeholder = "",
            leadingIcon = 0
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun FieldErrorPreview() {
    TheRidersTheme {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldError(error = AuthError.OtpInvalid)
            FieldError(error = null)
        }
    }
}
