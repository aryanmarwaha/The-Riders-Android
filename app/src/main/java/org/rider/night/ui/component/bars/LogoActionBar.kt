package org.rider.night.ui.component.bars

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.rider.night.R
import org.rider.night.ui.component.cta.ActionableIcon
import org.rider.night.ui.pages.bottomNavPage.BottomNavUiState
import org.rider.night.ui.pages.bottomNavPage.TabType
import org.rider.night.ui.theme.NightRiderTheme
import org.rider.night.ui.theme.contants.LogoTextTextStyle

@Composable
fun LogoActionBar(
    modifier: Modifier = Modifier,
    bottomNavUiState: BottomNavUiState,
    endActionableIcon: (@Composable (modifier: Modifier) -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(vertical = 16.dp)
    ) {
        // Center Content
        val description =
            (bottomNavUiState as? BottomNavUiState.Success)?.actionBarState?.descriptionText
        val fallbackDescriptionResId =
            (bottomNavUiState as? BottomNavUiState.Success)?.actionBarState?.fallbackDescriptionResId
        val titleResId =
            (bottomNavUiState as? BottomNavUiState.Success)?.actionBarState?.titleResId

        Column(
            modifier = Modifier
                .align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                description != null -> {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                fallbackDescriptionResId != null && fallbackDescriptionResId > 0 -> {
                    Text(
                        text = stringResource(fallbackDescriptionResId),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
            titleResId?.takeIf { it > 0 }?.let {
                Text(
                    text = stringResource(it),
                    style = LogoTextTextStyle,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }

        // End Content
        endActionableIcon?.invoke(
            Modifier
                .align(Alignment.CenterEnd)
        )
    }
}


@Preview
@Composable
private fun LogoActionBarPreview2() {
    NightRiderTheme() {
        LogoActionBar(
            bottomNavUiState = BottomNavUiState.Success(
                TabType.HOME,
                BottomNavUiState.Success.ActionBarUiState(descriptionText = "SANS FRANCISCO")
            )
        )
    }
}

@Preview
@Composable
private fun LogoActionBarPreview1() {
    NightRiderTheme() {
        LogoActionBar(
            bottomNavUiState = BottomNavUiState.Success(
                TabType.HOME,
                BottomNavUiState.Success.ActionBarUiState(fallbackDescriptionResId = R.string.community)
            )
        )
    }
}

@Preview
@Composable
private fun LogoActionBarPreview3() {
    NightRiderTheme() {
        LogoActionBar(
            modifier = Modifier.padding(horizontal = 24.dp),
            bottomNavUiState = BottomNavUiState.Success(
                TabType.HOME,
                BottomNavUiState.Success.ActionBarUiState(fallbackDescriptionResId = R.string.community)
            ),
            endActionableIcon = { innerModifier ->
                ActionableIcon(
                    modifier = innerModifier,
                    shape = RoundedCornerShape(0.5f),
                    tint = MaterialTheme.colorScheme.secondary,
                    icon = R.drawable.ic_bell_filled
                ) { }
            })
    }
}