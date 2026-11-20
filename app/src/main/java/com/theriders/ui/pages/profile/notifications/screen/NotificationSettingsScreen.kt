package com.theriders.ui.pages.profile.notifications.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.profile.model.NotificationSettings
import com.theriders.ui.pages.profile.common.CardDivider
import com.theriders.ui.pages.profile.common.ProfileCard
import com.theriders.ui.pages.profile.common.ProfileFormat
import com.theriders.ui.pages.profile.common.ProfileMessage
import com.theriders.ui.pages.profile.common.ProfileText
import com.theriders.ui.pages.profile.common.ProfileTopBar
import com.theriders.ui.pages.profile.common.SectionLabel
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsIntent
import com.theriders.ui.pages.profile.notifications.contract.NotificationSettingsState
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray

private val WarnFill = Color(0xFF2A2410)
private val WarnBorder = Color(0xFF4A3E14)
private val WarnTitle = Color(0xFFFFC857)
private val WarnBody = Color(0xFFE8D9A8)

@Composable
fun NotificationSettingsScreen(
    state: NotificationSettingsState,
    onIntent: (NotificationSettingsIntent) -> Unit,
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
            stringResource(R.string.profile_settings_notifications),
            onBack = { onIntent(NotificationSettingsIntent.BackClicked) })
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            if (state.systemBlocked) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(WarnFill)
                        .border(1.dp, WarnBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        stringResource(R.string.profile_notif_blocked_title),
                        style = ProfileText.rowTitle.copy(color = WarnTitle)
                    )
                    Text(
                        stringResource(R.string.profile_notif_blocked_body),
                        style = ProfileText.bio.copy(color = WarnBody)
                    )
                    Button(
                        onClick = { onIntent(NotificationSettingsIntent.OpenSystemSettingsClicked) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarnTitle,
                            contentColor = ObsidianBlack
                        ),
                    ) {
                        Text(
                            stringResource(R.string.profile_notif_open_settings),
                            style = ProfileText.button
                        )
                    }
                }
            }
            val settings = state.settings
            when {
                settings == null && state.loadError != null -> ProfileMessage(
                    title = stringResource(R.string.profile_load_failed),
                    body = ProfileFormat.errorText(state.loadError, resources),
                    action = stringResource(R.string.profile_retry),
                    onAction = { onIntent(NotificationSettingsIntent.Retry) },
                )

                settings == null -> Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CyberCyan, modifier = Modifier.size(28.dp))
                }

                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.profile_notif_push))
                    ProfileCard {
                        ToggleRow(
                            stringResource(R.string.profile_notif_chat),
                            stringResource(R.string.profile_notif_chat_sub),
                            settings.chatPush,
                        ) { onIntent(NotificationSettingsIntent.ChatPushToggled(it)) }
                        CardDivider()
                        ToggleRow(
                            stringResource(R.string.profile_notif_preview),
                            stringResource(R.string.profile_notif_preview_sub),
                            settings.showPreview,
                            enabled = settings.chatPush,
                        ) { onIntent(NotificationSettingsIntent.PreviewToggled(it)) }
                    }
                    Text(
                        stringResource(R.string.profile_notif_mute_note),
                        style = ProfileText.small
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onChange
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = ProfileText.body.copy(color = if (enabled) ProfileText.body.color else SteelGray)
            )
            Text(subtitle, style = ProfileText.small)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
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

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun NotificationSettingsPreview() {
    TheRidersTheme {
        NotificationSettingsScreen(
            NotificationSettingsState(settings = NotificationSettings()),
            onIntent = {})
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun NotificationSettingsBlockedPreview() {
    TheRidersTheme {
        NotificationSettingsScreen(
            NotificationSettingsState(
                settings = NotificationSettings(
                    chatPush = true,
                    showPreview = false
                ), systemBlocked = true
            ),
            onIntent = {},
        )
    }
}
