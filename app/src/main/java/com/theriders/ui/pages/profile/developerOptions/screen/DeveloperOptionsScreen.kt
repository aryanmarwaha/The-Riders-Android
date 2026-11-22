package com.theriders.ui.pages.profile.developerOptions.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.devoptions.model.AuthTokenInfo
import com.theriders.domain.devoptions.model.BuildInfo
import com.theriders.domain.devoptions.model.DecodedJwt
import com.theriders.domain.devoptions.model.PushTokenInfo
import com.theriders.ui.pages.profile.common.CardDivider
import com.theriders.ui.pages.profile.common.ProfileCard
import com.theriders.ui.pages.profile.common.ProfilePrimaryButton
import com.theriders.ui.pages.profile.common.ProfileSecondaryButton
import com.theriders.ui.pages.profile.common.ProfileText
import com.theriders.ui.pages.profile.common.ProfileTopBar
import com.theriders.ui.pages.profile.common.SectionLabel
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsIntent
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsState
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SpotsGreen
import com.theriders.ui.theme.contants.SunAmber
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Stateless developer options screen. [now] drives "Expires in …" (the host ticks it). */
@Composable
fun DeveloperOptionsScreen(
    state: DeveloperOptionsState,
    onIntent: (DeveloperOptionsIntent) -> Unit,
    modifier: Modifier = Modifier,
    now: Instant = Instant.now(),
) {
    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ProfileTopBar(
            stringResource(R.string.devopt_title),
            onBack = { onIntent(DeveloperOptionsIntent.BackClicked) },
            trailing = {
                IconButton(onClick = { onIntent(DeveloperOptionsIntent.RefreshClicked) }) {
                    Icon(
                        painterResource(R.drawable.ic_chat_retry),
                        contentDescription = stringResource(R.string.devopt_refresh),
                        tint = IceWhite,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            WarningBanner()
            Section(stringResource(R.string.devopt_section_auth)) { AuthCard(state, onIntent, now) }
            Section(stringResource(R.string.devopt_section_push)) { PushCard(state, onIntent) }
            state.build?.let { build ->
                Section(stringResource(R.string.devopt_section_build)) {
                    BuildCard(
                        build
                    )
                }
            }
            if (state.alwaysOn) {
                Text(
                    stringResource(R.string.devopt_always_on_note),
                    style = ProfileText.small,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                ProfileSecondaryButton(
                    stringResource(R.string.devopt_turn_off),
                    onClick = { onIntent(DeveloperOptionsIntent.TurnOffClicked) },
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(title)
        content()
    }
}

@Composable
private fun WarningBanner() {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF2A2312))
            .border(1.dp, Color(0xFF5C4A1A), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_alert),
            contentDescription = null,
            tint = SunAmber,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
        )
        Text(
            stringResource(R.string.devopt_warning),
            style = ProfileText.small.copy(color = SunAmber, fontSize = 14.sp)
        )
    }
}

@Composable
private fun AuthCard(
    state: DeveloperOptionsState,
    onIntent: (DeveloperOptionsIntent) -> Unit,
    now: Instant
) {
    val auth = state.auth
    // Local copy: properties from another module can't be smart-cast.
    val raw = auth?.raw
    ProfileCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                auth == null -> Loading()
                raw == null -> Text(
                    stringResource(R.string.devopt_not_logged_in),
                    style = ProfileText.body
                )

                else -> {
                    val decoded = auth.decoded
                    if (decoded == null) {
                        Text(
                            stringResource(R.string.devopt_unreadable),
                            style = ProfileText.body.copy(color = CoralRed)
                        )
                    } else {
                        ExpiryLine(decoded, now)
                        Claims(decoded)
                        CardDivider()
                        Text(
                            stringResource(R.string.devopt_json),
                            style = ProfileText.body.copy(
                                color = CyberCyan,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp)
                                .clickable(role = Role.Button) { onIntent(DeveloperOptionsIntent.ToggleJson) }
                                .padding(vertical = 8.dp),
                        )
                        if (state.jsonExpanded) {
                            Text(
                                decoded.headerJson + "\n" + decoded.payloadJson,
                                style = Mono.copy(fontSize = 12.sp, lineHeight = 18.sp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianBlack)
                                    .padding(12.dp),
                            )
                        }
                    }
                    CardDivider()
                    TokenBlock(
                        label = stringResource(R.string.devopt_raw_token),
                        token = raw,
                        shown = state.showAuth,
                        onToggle = { onIntent(DeveloperOptionsIntent.ToggleAuth) },
                        onCopy = { onIntent(DeveloperOptionsIntent.CopyAuthClicked) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpiryLine(decoded: DecodedJwt, now: Instant) {
    val expires = decoded.expiresAt
    val expired = expires != null && !now.isBefore(expires)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (expires != null) {
            Text(
                stringResource(if (expired) R.string.devopt_expired else R.string.devopt_valid),
                style = ProfileText.label.copy(
                    color = ObsidianBlack,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (expired) CoralRed else SpotsGreen)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Text(
            when {
                expires == null -> stringResource(R.string.devopt_no_expiry)
                expired -> stringResource(
                    R.string.devopt_expired_ago,
                    span(Duration.between(expires, now))
                )

                else -> stringResource(
                    R.string.devopt_expires_in,
                    span(Duration.between(now, expires))
                )
            },
            style = ProfileText.small.copy(color = IceWhite, fontSize = 14.sp),
        )
    }
}

/** "42 min", "3 h 5 min", "2 d 4 h". */
@Composable
private fun span(duration: Duration): String {
    val minutes = duration.toMinutes().coerceAtLeast(0)
    return when {
        minutes < 60 -> stringResource(R.string.devopt_min, minutes.toInt())
        minutes < 24 * 60 -> stringResource(
            R.string.devopt_hours,
            (minutes / 60).toInt(),
            (minutes % 60).toInt()
        )

        else -> stringResource(
            R.string.devopt_days,
            (minutes / (24 * 60)).toInt(),
            ((minutes / 60) % 24).toInt()
        )
    }
}

/** Readable claims; ids and codes in monospace, dates in the normal font. */
@Composable
private fun Claims(decoded: DecodedJwt) {
    val locale = LocalConfiguration.current.locales[0]
    val rows = buildList {
        decoded.subject?.let { add(Triple(stringResource(R.string.devopt_subject), it, true)) }
        decoded.issuedAt?.let {
            add(
                Triple(
                    stringResource(R.string.devopt_issued),
                    dateTime(it, locale),
                    false
                )
            )
        }
        decoded.expiresAt?.let {
            add(
                Triple(
                    stringResource(R.string.devopt_expires),
                    dateTime(it, locale),
                    false
                )
            )
        }
        decoded.issuer?.let { add(Triple(stringResource(R.string.devopt_issuer), it, true)) }
        decoded.algorithm?.let { add(Triple(stringResource(R.string.devopt_algorithm), it, true)) }
        decoded.otherClaims.forEach { (key, value) -> add(Triple(key, value, true)) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { (label, value, mono) -> KeyValue(label, value, mono) }
    }
}

@Composable
private fun KeyValue(label: String, value: String, mono: Boolean = false) {
    Row(Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            label,
            style = ProfileText.small.copy(fontSize = 14.sp),
            modifier = Modifier.width(100.dp)
        )
        Text(
            value,
            style = if (mono) Mono.copy(fontSize = 13.sp) else ProfileText.body.copy(fontSize = 14.sp)
        )
    }
}

@Composable
private fun PushCard(state: DeveloperOptionsState, onIntent: (DeveloperOptionsIntent) -> Unit) {
    val push = state.push
    ProfileCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (push == null) {
                Loading()
                return@Column
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (push.notificationsAllowed) SpotsGreen else CoralRed)
                )
                Text(
                    stringResource(if (push.notificationsAllowed) R.string.devopt_push_allowed else R.string.devopt_push_blocked),
                    style = ProfileText.small.copy(color = IceWhite, fontSize = 14.sp),
                )
            }
            val token = push.token
            if (token == null) {
                Text(stringResource(R.string.devopt_push_missing), style = ProfileText.small)
            } else {
                TokenBlock(
                    label = null,
                    token = token,
                    shown = state.showPush,
                    onToggle = { onIntent(DeveloperOptionsIntent.TogglePush) },
                    onCopy = { onIntent(DeveloperOptionsIntent.CopyPushClicked) },
                )
            }
            TextButton(
                onClick = { onIntent(DeveloperOptionsIntent.ReRegisterClicked) },
                enabled = !state.reRegistering,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(R.string.devopt_reregister),
                    style = ProfileText.button.copy(color = CyberCyan, fontSize = 15.sp),
                )
            }
        }
    }
}

/** Masked token with Show / Copy. */
@Composable
private fun TokenBlock(
    label: String?,
    token: String,
    shown: Boolean,
    onToggle: () -> Unit,
    onCopy: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        label?.let { Text(it, style = ProfileText.small) }
        Text(
            if (shown) token else mask(token),
            style = Mono.copy(fontSize = 12.sp, lineHeight = 18.sp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileSecondaryButton(
                stringResource(if (shown) R.string.devopt_hide else R.string.devopt_show),
                onClick = onToggle,
                modifier = Modifier.weight(1f),
            )
            ProfilePrimaryButton(
                stringResource(R.string.devopt_copy),
                onClick = onCopy,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BuildCard(build: BuildInfo) {
    ProfileCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyValue(stringResource(R.string.devopt_version), build.version)
            KeyValue(stringResource(R.string.devopt_build_type), build.buildType)
            KeyValue(stringResource(R.string.devopt_api), build.apiBaseUrl, mono = true)
            KeyValue(stringResource(R.string.devopt_device), build.device)
            KeyValue(stringResource(R.string.devopt_android), build.androidVersion)
        }
    }
}

@Composable
private fun Loading() {
    CircularProgressIndicator(
        color = CyberCyan,
        strokeWidth = 2.dp,
        modifier = Modifier.size(22.dp)
    )
}

private val Mono = TextStyle(fontFamily = FontFamily.Monospace, color = Color(0xFFC9D0DA))

/** First 10 and last 6 characters; the rest hidden. */
private fun mask(token: String): String =
    if (token.length <= 20) "•".repeat(token.length) else token.take(10) + " •••••••••••• " + token.takeLast(
        6
    )

private fun dateTime(instant: Instant, locale: Locale): String =
    DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", locale)
        .format(instant.atZone(ZoneId.systemDefault()))

// ---------------------------------------------------------------- previews

private val previewNow = Instant.parse("2026-11-21T09:20:00Z")

private val previewJwt = DecodedJwt(
    headerJson = "{\n  \"alg\": \"HS256\",\n  \"typ\": \"JWT\"\n}",
    payloadJson = "{\n  \"sub\": \"0193f0a1-7c2e-7b1a-9d44-5e1f2c3b4a59\",\n  \"iss\": \"theriders\",\n  \"iat\": 1795251600,\n  \"exp\": 1795255200\n}",
    algorithm = "HS256",
    subject = "0193f0a1-7c2e-7b1a-9d44-5e1f2c3b4a59",
    issuer = "theriders",
    issuedAt = Instant.parse("2026-11-21T09:00:00Z"),
    expiresAt = Instant.parse("2026-11-21T10:00:00Z"),
    otherClaims = listOf("typ" to "access"),
)

private val previewState = DeveloperOptionsState(
    auth = AuthTokenInfo(
        raw = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIwMTkzZjBhMSJ9.signature-goes-here",
        decoded = previewJwt
    ),
    push = PushTokenInfo(token = "fMq3x9AbCd:APA91bH7kQ2vV0t8yZr4Lw", notificationsAllowed = true),
    build = BuildInfo(
        "1.0 (1)",
        "release",
        "https://api.theriders.in/",
        "Google Pixel 8",
        "Android 16 (API 36)"
    ),
    jsonExpanded = true,
)

@Preview(widthDp = 390, heightDp = 1500)
@Composable
private fun DeveloperOptionsPreview() {
    TheRidersTheme { DeveloperOptionsScreen(previewState, onIntent = {}, now = previewNow) }
}

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun DeveloperOptionsExpiredGuestPreview() {
    TheRidersTheme {
        DeveloperOptionsScreen(
            previewState.copy(
                auth = AuthTokenInfo(raw = null, decoded = null),
                push = PushTokenInfo(token = null, notificationsAllowed = false),
                alwaysOn = true,
            ),
            onIntent = {},
            now = previewNow,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun DeveloperOptionsExpiredPreview() {
    TheRidersTheme {
        DeveloperOptionsScreen(
            previewState.copy(jsonExpanded = false, showAuth = true),
            onIntent = {},
            now = Instant.parse("2026-11-21T10:12:00Z"),
        )
    }
}
