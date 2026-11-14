package com.theriders.ui.pages.login.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.FieldBorder
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.fontFamily
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding

@Composable
fun IdentifierTabs(
    selected: IdentifierType,
    onSelect: (IdentifierType) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(
        IdentifierType.EMAIL to R.string.login_tab_email,
        IdentifierType.PHONE to R.string.login_tab_phone,
    )
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val tabWidth = maxWidth / tabs.size
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * tabs.indexOfFirst { it.first == selected },
            label = "identifierTabIndicator",
        )
        Column {
            Row(Modifier.fillMaxWidth()) {
                tabs.forEach { (type, label) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clickable(enabled = enabled, role = Role.Tab) { onSelect(type) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(label),
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = if (type == selected) IceWhite else SteelGray,
                        )
                    }
                }
            }
            Box(Modifier
                .fillMaxWidth()
                .height(3.dp)) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(FieldBorder)
                )
                Box(
                    Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .height(3.dp)
                        .background(CyberCyan)
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun IdentifierTabsPreview() {
    TheRidersTheme {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            IdentifierTabs(selected = IdentifierType.EMAIL, onSelect = {}, enabled = true)
            IdentifierTabs(selected = IdentifierType.PHONE, onSelect = {}, enabled = false)
        }
    }
}
