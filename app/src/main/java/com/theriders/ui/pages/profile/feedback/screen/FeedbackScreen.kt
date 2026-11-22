package com.theriders.ui.pages.profile.feedback.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.feedback.model.FeedbackConfig
import com.theriders.domain.feedback.model.FeedbackLimits
import com.theriders.domain.feedback.model.MyRating
import com.theriders.domain.feedback.model.ReportType
import com.theriders.ui.pages.profile.common.FieldTone
import com.theriders.ui.pages.profile.common.ProfileCard
import com.theriders.ui.pages.profile.common.ProfilePrimaryButton
import com.theriders.ui.pages.profile.common.ProfileText
import com.theriders.ui.pages.profile.common.ProfileTextField
import com.theriders.ui.pages.profile.common.ProfileTopBar
import com.theriders.ui.pages.profile.common.SectionLabel
import com.theriders.ui.pages.profile.feedback.contract.FeedbackIntent
import com.theriders.ui.pages.profile.feedback.contract.FeedbackState
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.SunAmber
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Stateless Feedback screen. Nothing below the top bar until the session is known and logged in. */
@Composable
fun FeedbackScreen(
    state: FeedbackState,
    onIntent: (FeedbackIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ProfileTopBar(
            stringResource(R.string.feedback_title),
            onBack = { onIntent(FeedbackIntent.BackClicked) })
        if (state.isGuest != false) return@Column
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            RatingSection(state, onIntent)
            WriteSection(state, onIntent)
            state.config?.developerLinkedInUrl?.let { ContactSection(onIntent) }
        }
    }
}

@Composable
private fun RatingSection(state: FeedbackState, onIntent: (FeedbackIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(stringResource(R.string.feedback_rate_title))
        ProfileCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.feedback_rate_body), style = ProfileText.body)
                Stars(state.stars, onSelect = { onIntent(FeedbackIntent.StarSelected(it)) })
                Text(
                    if (state.stars == 0) " " else stringResource(starLabel(state.stars)),
                    style = ProfileText.small.copy(
                        color = SunAmber,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                if (state.ratingError != null && state.rating == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.feedback_load_failed),
                            style = ProfileText.small,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onIntent(FeedbackIntent.RetryRating) }) {
                            Text(stringResource(R.string.feedback_retry), color = CyberCyan)
                        }
                    }
                }
                if (state.stars > 0) {
                    ProfileTextField(
                        label = stringResource(R.string.feedback_rate_comment),
                        value = state.ratingComment,
                        onValueChange = { onIntent(FeedbackIntent.RatingCommentChanged(it)) },
                        singleLine = false,
                        minLines = 2,
                        maxLength = FeedbackLimits.MAX_RATING_COMMENT_LENGTH,
                    )
                    ProfilePrimaryButton(
                        stringResource(if (state.rating?.stars != null) R.string.feedback_rate_update else R.string.feedback_rate_save),
                        onClick = { onIntent(FeedbackIntent.SaveRatingClicked) },
                        enabled = state.canSaveRating,
                        loading = state.savingRating,
                    )
                }
                state.rating?.updatedAt?.let { at ->
                    val locale = LocalConfiguration.current.locales[0]
                    Text(
                        stringResource(
                            R.string.feedback_rated_on,
                            DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
                                .format(at.atZone(ZoneId.systemDefault())),
                        ),
                        style = ProfileText.small,
                    )
                }
            }
        }
    }
}

/** Five 48dp star buttons (one radio group). */
@Composable
private fun Stars(selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..5).forEach { star ->
            val filled = star <= selected
            val description = pluralStringResource(R.plurals.feedback_star_cd, star, star)
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .selectable(selected = star == selected, role = Role.RadioButton) {
                        onSelect(
                            star
                        )
                    }
                    .semantics { this.contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(if (filled) R.drawable.ic_star_filled else R.drawable.ic_star),
                    contentDescription = null,
                    tint = if (filled) SunAmber else SteelGray,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}

private fun starLabel(stars: Int): Int = when (stars) {
    1 -> R.string.feedback_star_1
    2 -> R.string.feedback_star_2
    3 -> R.string.feedback_star_3
    4 -> R.string.feedback_star_4
    else -> R.string.feedback_star_5
}

@Composable
private fun WriteSection(state: FeedbackState, onIntent: (FeedbackIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(stringResource(R.string.feedback_write_title))
        ProfileCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBlack)
                        .border(1.dp, GraphiteSlate, RoundedCornerShape(14.dp))
                        .padding(4.dp)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ReportType.entries.forEach { type ->
                        val selected = state.reportType == type
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (selected) ElectricCyan else Color.Transparent)
                                .selectable(selected = selected, role = Role.Tab) {
                                    onIntent(FeedbackIntent.ReportTypeSelected(type))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                stringResource(if (type == ReportType.BUG) R.string.feedback_type_bug else R.string.feedback_type_suggestion),
                                style = ProfileText.body.copy(
                                    color = if (selected) ObsidianBlack else IceWhite,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                ),
                            )
                        }
                    }
                }
                val length = state.reportText.trim().length
                val tooShort = length in 1 until FeedbackLimits.MIN_REPORT_LENGTH
                ProfileTextField(
                    label = stringResource(R.string.feedback_message_label),
                    value = state.reportText,
                    onValueChange = { onIntent(FeedbackIntent.ReportTextChanged(it)) },
                    placeholder = stringResource(
                        if (state.reportType == ReportType.BUG) R.string.feedback_bug_hint else R.string.feedback_suggestion_hint
                    ),
                    hint = if (tooShort) stringResource(
                        R.string.feedback_message_too_short,
                        FeedbackLimits.MIN_REPORT_LENGTH
                    ) else null,
                    tone = if (tooShort) FieldTone.BAD else FieldTone.NEUTRAL,
                    singleLine = false,
                    minLines = 5,
                    maxLength = FeedbackLimits.MAX_REPORT_LENGTH,
                )
                Text(stringResource(R.string.feedback_device_note), style = ProfileText.small)
                ProfilePrimaryButton(
                    stringResource(R.string.feedback_send),
                    onClick = { onIntent(FeedbackIntent.SendReportClicked) },
                    enabled = state.canSendReport,
                    loading = state.sendingReport,
                )
            }
        }
    }
}

@Composable
private fun ContactSection(onIntent: (FeedbackIntent) -> Unit) {
    ProfileCard {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable(role = Role.Button) { onIntent(FeedbackIntent.ContactClicked) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.feedback_contact_title),
                    style = ProfileText.body.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(stringResource(R.string.feedback_contact_body), style = ProfileText.small)
            }
            Icon(
                painterResource(R.drawable.ic_external_link),
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 1200)
@Composable
private fun FeedbackScreenPreview() {
    TheRidersTheme {
        FeedbackScreen(
            FeedbackState(
                isGuest = false,
                config = FeedbackConfig("https://www.linkedin.com/in/example"),
                rating = MyRating(4, "Love the crew chats", Instant.parse("2026-11-20T10:00:00Z")),
                stars = 5,
                ratingComment = "Love the crew chats",
                reportText = "Map",
            ),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun FeedbackScreenFirstTimePreview() {
    TheRidersTheme {
        FeedbackScreen(
            FeedbackState(
                isGuest = false,
                rating = MyRating.NONE,
                reportType = ReportType.SUGGESTION
            ),
            onIntent = {},
        )
    }
}
