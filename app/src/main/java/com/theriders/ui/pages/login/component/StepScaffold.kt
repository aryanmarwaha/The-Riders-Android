package com.theriders.ui.pages.login.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.SheetBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.fontFamily
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import androidx.compose.foundation.layout.Arrangement

/** Shared layout of the step-2 screens: Back, eyebrow, big headline, content, bottom CTA. */
@Composable
fun StepScaffold(
    eyebrow: String,
    headline: String,
    onBack: () -> Unit,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SheetBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onBack)
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_left),
                contentDescription = null,
                tint = IceWhite,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.login_back),
                fontFamily = fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = IceWhite,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(56.dp))
            Text(text = eyebrow, style = LoginEyebrowStyle, color = SteelGray)
            Spacer(Modifier.height(12.dp))
            Text(text = headline, style = LoginHeadlineStyle, color = IceWhite)
            Spacer(Modifier.height(12.dp))
            content()
        }
        bottomBar()
        Spacer(Modifier.height(16.dp))
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 640
)
@Composable
private fun StepScaffoldPreview() {
    TheRidersTheme {
        StepScaffold(
            eyebrow = "STEP 2 OF 2",
            headline = "Enter the code we sent",
            onBack = {},
            bottomBar = {
                PrimaryPillButton(
                    text = "Verify",
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
            },
        ) {
            Text("Step content goes here", modifier = Modifier.padding(vertical = 16.dp))
        }
    }
}
