package com.theriders.ui.pages.profile.settings.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.ui.pages.profile.common.CardDivider
import com.theriders.ui.pages.profile.common.NavRow
import com.theriders.ui.pages.profile.common.ProfileCard
import com.theriders.ui.pages.profile.common.ProfilePrimaryButton
import com.theriders.ui.pages.profile.common.ProfileSecondaryButton
import com.theriders.ui.pages.profile.common.ProfileText
import com.theriders.ui.pages.profile.common.ProfileTextField
import com.theriders.ui.pages.profile.common.ProfileTopBar
import com.theriders.ui.pages.profile.common.SectionLabel
import com.theriders.ui.pages.profile.settings.contract.SettingsIntent
import com.theriders.ui.pages.profile.settings.contract.SettingsState
import com.theriders.ui.preview.ProfilePreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SpotsGreen

/** @param appVersion e.g. "1.0 (1)", from BuildConfig in the host. */
@Composable
fun SettingsScreen(
    state: SettingsState,
    appVersion: String,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile
    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ProfileTopBar(
            stringResource(R.string.profile_settings),
            onBack = { onIntent(SettingsIntent.BackClicked) })
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(stringResource(R.string.profile_settings_account))
                ProfileCard {
                    IdentifierRow(
                        stringResource(R.string.profile_settings_email),
                        profile?.email,
                        profile?.emailVerified == true
                    )
                    CardDivider()
                    IdentifierRow(
                        stringResource(R.string.profile_settings_phone),
                        profile?.phoneNumber,
                        profile?.phoneVerified == true
                    )
                    CardDivider()
                    NavRow(
                        stringResource(if (state.passwordSet == false) R.string.profile_settings_set_password else R.string.profile_settings_change_password),
                        onClick = { onIntent(SettingsIntent.PasswordRowClicked) },
                    )
                }
                if (state.showPasswordForm) PasswordForm(state, onIntent)
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(stringResource(R.string.profile_settings_app))
                ProfileCard {
                    NavRow(
                        stringResource(R.string.profile_settings_notifications),
                        onClick = { onIntent(SettingsIntent.NotificationsClicked) })
                    CardDivider()
                    NavRow(
                        stringResource(R.string.profile_edit),
                        onClick = { onIntent(SettingsIntent.EditProfileClicked) })
                    CardDivider()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .padding(horizontal = 16.dp)
                            .semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.profile_settings_version),
                            style = ProfileText.body,
                            modifier = Modifier.weight(1f)
                        )
                        Text(appVersion, style = ProfileText.small.copy(fontSize = 14.sp))
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileSecondaryButton(
                    stringResource(R.string.profile_settings_logout),
                    onClick = { onIntent(SettingsIntent.LogoutClicked) },
                    enabled = !state.isBusy,
                )
                TextButton(
                    onClick = { onIntent(SettingsIntent.DeleteClicked) },
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    Text(
                        stringResource(if (state.isDeleting) R.string.profile_settings_deleting else R.string.profile_settings_delete),
                        style = ProfileText.button.copy(fontSize = 15.sp, color = DeleteRed),
                    )
                }
                Text(
                    stringResource(R.string.profile_settings_delete_note),
                    style = ProfileText.small,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    if (state.confirmDelete) {
        AlertDialog(
            onDismissRequest = { onIntent(SettingsIntent.DeleteDismissed) },
            containerColor = KuroiBlack,
            title = {
                Text(
                    stringResource(R.string.profile_delete_title),
                    style = ProfileText.header
                )
            },
            text = { Text(stringResource(R.string.profile_delete_body), style = ProfileText.bio) },
            confirmButton = {
                TextButton(onClick = { onIntent(SettingsIntent.DeleteConfirmed) }) {
                    Text(
                        stringResource(R.string.profile_delete_confirm),
                        style = ProfileText.button.copy(color = CoralRed)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(SettingsIntent.DeleteDismissed) }) {
                    Text(
                        stringResource(R.string.profile_cancel),
                        style = ProfileText.button.copy(color = IceWhite)
                    )
                }
            },
        )
    }
}

private val DeleteRed = Color(0xFFFF8A8A)

@Composable
private fun IdentifierRow(label: String, value: String?, verified: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = ProfileText.small)
            Text(
                value ?: stringResource(R.string.profile_settings_not_added),
                style = ProfileText.body.copy(color = if (value == null) ProfileText.small.color else IceWhite),
            )
        }
        if (value != null && verified) {
            Text(
                stringResource(R.string.profile_settings_verified),
                style = ProfileText.label.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = SpotsGreen,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(SpotsGreen.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun PasswordForm(state: SettingsState, onIntent: (SettingsIntent) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(KuroiBlack)
            .border(1.5.dp, CyberCyan, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.passwordSet == true) {
            ProfileTextField(
                label = stringResource(R.string.profile_password_current),
                value = state.currentPassword,
                onValueChange = { onIntent(SettingsIntent.CurrentPasswordChanged(it)) },
                password = true,
            )
        }
        ProfileTextField(
            label = stringResource(R.string.profile_password_new),
            value = state.newPassword,
            onValueChange = { onIntent(SettingsIntent.NewPasswordChanged(it)) },
            placeholder = stringResource(
                R.string.profile_password_new_hint,
                SettingsState.MIN_PASSWORD
            ),
            password = true,
        )
        ProfilePrimaryButton(
            stringResource(if (state.passwordSet == true) R.string.profile_password_update else R.string.profile_password_set),
            onClick = { onIntent(SettingsIntent.SavePasswordClicked) },
            enabled = state.canSavePassword,
            loading = state.isSavingPassword,
        )
    }
}

@Preview(widthDp = 390, heightDp = 1180)
@Composable
private fun SettingsPreview() {
    TheRidersTheme {
        SettingsScreen(
            SettingsState(
                profile = ProfilePreviewSamples.me,
                passwordSet = true,
                showPasswordForm = true
            ), "1.0 (1)", onIntent = {})
    }
}

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun SettingsPasswordlessPreview() {
    TheRidersTheme {
        SettingsScreen(
            SettingsState(
                profile = ProfilePreviewSamples.me,
                passwordSet = false
            ), "1.0 (1)", onIntent = {})
    }
}
