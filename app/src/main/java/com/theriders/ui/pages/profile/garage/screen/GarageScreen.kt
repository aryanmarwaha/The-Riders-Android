package com.theriders.ui.pages.profile.garage.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.profile.model.Bike
import com.theriders.ui.pages.profile.common.ProfileCardShape
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.common.ProfileMessage
import com.theriders.ui.pages.profile.common.ProfilePrimaryButton
import com.theriders.ui.pages.profile.common.ProfileText
import com.theriders.ui.pages.profile.common.ProfileTopBar
import com.theriders.ui.pages.profile.garage.contract.GarageIntent
import com.theriders.ui.pages.profile.garage.contract.GarageState
import com.theriders.ui.preview.ProfilePreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.Teal

@Composable
fun GarageScreen(
    state: GarageState,
    onIntent: (GarageIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val resources = LocalContext.current.resources
    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ProfileTopBar(
            stringResource(R.string.profile_garage_title),
            onBack = { onIntent(GarageIntent.BackClicked) })
        Box(Modifier
            .weight(1f)
            .fillMaxWidth()) {
            val bikes = state.bikes
            when {
                bikes == null && state.error != null -> ProfileMessage(
                    title = stringResource(R.string.profile_load_failed),
                    body = ProfileFormat.errorText(state.error, resources),
                    action = stringResource(R.string.profile_retry),
                    onAction = { onIntent(GarageIntent.Retry) },
                )

                bikes == null -> CircularProgressIndicator(
                    color = CyberCyan,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp)
                )

                bikes.isEmpty() -> ProfileMessage(
                    title = stringResource(R.string.profile_garage_empty_title),
                    body = stringResource(R.string.profile_garage_empty_body),
                )

                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 20.dp,
                        vertical = 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(bikes, key = { it.id }) { bike ->
                        BikeRow(bike, ProfileFormat.bikeDetails(bike, resources)) {
                            onIntent(
                                GarageIntent.BikeClicked(bike.id)
                            )
                        }
                    }
                    if (!state.canAdd) {
                        item {
                            Text(
                                stringResource(R.string.profile_error_garage_full),
                                style = ProfileText.small,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
        ProfilePrimaryButton(
            text = stringResource(R.string.profile_garage_add_bike),
            onClick = { onIntent(GarageIntent.AddClicked) },
            enabled = state.bikes != null && state.canAdd,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
        )
    }
}

@Composable
private fun BikeRow(bike: Bike, details: String, onClick: () -> Unit) {
    val border = if (bike.primary) CyberCyan else GraphiteSlate
    Row(
        Modifier
            .fillMaxWidth()
            .clip(ProfileCardShape)
            .background(KuroiBlack)
            .border(if (bike.primary) 1.5.dp else 1.dp, border, ProfileCardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 76.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Teal),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_bike),
                null,
                tint = CyberCyan,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (bike.primary) Text(
                stringResource(R.string.profile_garage_primary),
                style = ProfileText.label.copy(color = CyberCyan)
            )
            Text(
                bike.name,
                style = ProfileText.rowTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (details.isNotEmpty()) Text(
                details,
                style = ProfileText.small,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            null,
            tint = SteelGray,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun GaragePreview() {
    TheRidersTheme { GarageScreen(GarageState(bikes = ProfilePreviewSamples.bikes), onIntent = {}) }
}

@Preview(widthDp = 390, heightDp = 500)
@Composable
private fun GarageEmptyPreview() {
    TheRidersTheme { GarageScreen(GarageState(bikes = emptyList()), onIntent = {}) }
}
