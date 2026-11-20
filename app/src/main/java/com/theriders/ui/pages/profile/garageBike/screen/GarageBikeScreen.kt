package com.theriders.ui.pages.profile.garageBike.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.profile.model.BikeStyle
import com.theriders.domain.profile.model.BikeType
import com.theriders.ui.pages.profile.common.FieldTone
import com.theriders.ui.pages.profile.common.ProfileCard
import com.theriders.ui.pages.profile.common.ProfileChip
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.common.ProfilePrimaryButton
import com.theriders.ui.pages.profile.common.ProfileText
import com.theriders.ui.pages.profile.common.ProfileTextField
import com.theriders.ui.pages.profile.common.ProfileTopBar
import com.theriders.ui.pages.profile.common.SectionLabel
import com.theriders.ui.pages.profile.garageBike.contract.BikeField
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeIntent
import com.theriders.ui.pages.profile.garageBike.contract.GarageBikeState
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import java.time.Year

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GarageBikeScreen(
    state: GarageBikeState,
    onIntent: (GarageBikeIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val resources = LocalContext.current.resources
    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ProfileTopBar(
            stringResource(if (state.isNew) R.string.profile_bike_add_title else R.string.profile_bike_edit_title),
            onBack = { onIntent(GarageBikeIntent.BackClicked) },
        )
        if (state.isLoading) {
            Box(Modifier
                .weight(1f)
                .fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CyberCyan, modifier = Modifier.size(28.dp))
            }
            return@Column
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(stringResource(R.string.profile_bike_type))
                Row(
                    Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BikeType.entries.forEach { type ->
                        ProfileChip(
                            ProfileFormat.typeName(type, resources),
                            selected = state.type == type,
                            onClick = { onIntent(GarageBikeIntent.TypeSelected(type)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            ProfileTextField(
                label = stringResource(R.string.profile_bike_make),
                value = state.make,
                onValueChange = { onIntent(GarageBikeIntent.FieldChanged(BikeField.MAKE, it)) },
                placeholder = stringResource(R.string.profile_bike_make_placeholder),
                capitalization = KeyboardCapitalization.Words,
            )
            ProfileTextField(
                label = stringResource(R.string.profile_bike_model),
                value = state.model,
                onValueChange = { onIntent(GarageBikeIntent.FieldChanged(BikeField.MODEL, it)) },
                placeholder = stringResource(R.string.profile_bike_model_placeholder),
                capitalization = KeyboardCapitalization.Words,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileTextField(
                    label = stringResource(R.string.profile_bike_year),
                    value = state.year,
                    onValueChange = { onIntent(GarageBikeIntent.FieldChanged(BikeField.YEAR, it)) },
                    keyboardType = KeyboardType.Number,
                    hint = if (!state.yearValid) stringResource(
                        R.string.profile_bike_year_error,
                        GarageBikeState.MIN_YEAR,
                        Year.now().value + 1
                    ) else null,
                    tone = if (state.yearValid) FieldTone.NEUTRAL else FieldTone.BAD,
                    modifier = Modifier.weight(1f),
                )
                ProfileTextField(
                    label = stringResource(R.string.profile_bike_colour),
                    value = state.colour,
                    onValueChange = {
                        onIntent(
                            GarageBikeIntent.FieldChanged(
                                BikeField.COLOUR,
                                it
                            )
                        )
                    },
                    capitalization = KeyboardCapitalization.Words,
                    modifier = Modifier.weight(1f),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(stringResource(R.string.profile_bike_style))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BikeStyle.of(state.type).forEach { style ->
                        ProfileChip(
                            ProfileFormat.styleName(style, resources),
                            selected = state.style == style,
                            onClick = { onIntent(GarageBikeIntent.StyleSelected(style)) },
                            role = Role.Checkbox,
                        )
                    }
                }
            }
            ProfileCard {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .toggleable(
                            value = state.primary,
                            enabled = !state.wasPrimary,
                            role = Role.Switch,
                            onValueChange = { onIntent(GarageBikeIntent.PrimaryToggled(it)) },
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.profile_bike_primary),
                            style = ProfileText.body
                        )
                        Text(
                            stringResource(if (state.wasPrimary) R.string.profile_bike_primary_locked else R.string.profile_bike_primary_hint),
                            style = ProfileText.small,
                        )
                    }
                    Switch(
                        checked = state.primary,
                        onCheckedChange = null,
                        enabled = !state.wasPrimary,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBlack,
                            checkedTrackColor = CyberCyan,
                            uncheckedThumbColor = SteelGray,
                            uncheckedTrackColor = KuroiBlack,
                            uncheckedBorderColor = GraphiteSlate,
                        ),
                    )
                }
            }
            if (!state.isNew) {
                TextButton(
                    onClick = { onIntent(GarageBikeIntent.RemoveClicked) },
                    enabled = !state.isRemoving,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        stringResource(R.string.profile_bike_remove),
                        style = ProfileText.button.copy(color = CoralRed)
                    )
                }
            }
        }
        ProfilePrimaryButton(
            text = stringResource(if (state.isNew) R.string.profile_bike_add_cta else R.string.profile_bike_save_cta),
            onClick = { onIntent(GarageBikeIntent.SaveClicked) },
            enabled = state.canSave,
            loading = state.isSaving,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
        )
    }
    if (state.confirmRemove) {
        AlertDialog(
            onDismissRequest = { onIntent(GarageBikeIntent.RemoveDismissed) },
            containerColor = KuroiBlack,
            title = {
                Text(
                    stringResource(R.string.profile_bike_remove_title),
                    style = ProfileText.header
                )
            },
            text = {
                Text(
                    stringResource(if (state.wasPrimary) R.string.profile_bike_remove_body_primary else R.string.profile_bike_remove_body),
                    style = ProfileText.bio,
                )
            },
            confirmButton = {
                TextButton(onClick = { onIntent(GarageBikeIntent.RemoveConfirmed) }) {
                    Text(
                        stringResource(R.string.profile_bike_remove),
                        style = ProfileText.button.copy(color = CoralRed)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(GarageBikeIntent.RemoveDismissed) }) {
                    Text(
                        stringResource(R.string.profile_cancel),
                        style = ProfileText.button.copy(color = IceWhite)
                    )
                }
            },
        )
    }
}

@Preview(widthDp = 390, heightDp = 1060)
@Composable
private fun GarageBikeEditPreview() {
    TheRidersTheme {
        GarageBikeScreen(
            GarageBikeState(
                bikeId = "b1",
                make = "Royal Enfield",
                model = "Himalayan 450",
                year = "2024",
                colour = "Kaza Brown",
                style = BikeStyle.ADVENTURE,
                primary = true,
                wasPrimary = true,
            ),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun GarageBikeAddPreview() {
    TheRidersTheme {
        GarageBikeScreen(
            GarageBikeState(type = BikeType.BICYCLE, year = "19"),
            onIntent = {})
    }
}
