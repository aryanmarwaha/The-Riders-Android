package com.theriders.ui.pages.createRide.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.model.createride.DraftIssue
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.Teal
import com.theriders.ui.theme.contants.fontFamily
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.VehicleType

/** Text styles of the create-ride screens (Afacad, matching the design). */
object CreateRideText {
    val heading = TextStyle(
        fontFamily = fontFamily,
        fontSize = 30.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 33.sp,
        color = IceWhite
    )
    val sub =
        TextStyle(fontFamily = fontFamily, fontSize = 15.sp, lineHeight = 20.sp, color = SteelGray)
    val label = TextStyle(
        fontFamily = fontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = SteelGray
    )
    val body = TextStyle(fontFamily = fontFamily, fontSize = 16.sp, color = IceWhite)
    val bodyStrong = TextStyle(
        fontFamily = fontFamily,
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        color = IceWhite
    )
    val small =
        TextStyle(fontFamily = fontFamily, fontSize = 13.sp, lineHeight = 17.sp, color = SteelGray)
    val button =
        TextStyle(fontFamily = fontFamily, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    val link = TextStyle(
        fontFamily = fontFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = CyberCyan
    )
}

val CardShape = RoundedCornerShape(18.dp)

/** Back button, title and "Step n of 4 · Name", plus the 4-segment progress bar when [step] is set. */
@Composable
fun StepHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    step: Int?,
    @DrawableRes backIcon: Int = R.drawable.ic_chevron_left,
    backDescription: String = stringResource(R.string.create_ride_back),
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(KuroiBlack)
                    .border(1.dp, GraphiteSlate, RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClickLabel = backDescription, onClick = onBack)
                    .semantics { contentDescription = backDescription },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(backIcon),
                    contentDescription = null,
                    tint = IceWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = CreateRideText.bodyStrong.copy(fontSize = 18.sp),
                    modifier = Modifier.semantics { heading() })
                Text(subtitle, style = CreateRideText.small)
            }
        }
        if (step != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(4) { i ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (i < step) CyberCyan else GraphiteSlate)
                    )
                }
            }
        }
    }
}

/** Secondary "Back" + primary action, laid over a fade so content can scroll beneath. */
@Composable
fun StepBottomBar(
    primaryText: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    onSecondary: (() -> Unit)? = null,
    secondaryText: String = stringResource(R.string.create_ride_back),
    @DrawableRes primaryIcon: Int? = R.drawable.ic_arrow_right,
    isLoading: Boolean = false,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBlack)
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onSecondary != null) {
            Box(
                modifier = Modifier
                    .width(112.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(KuroiBlack)
                    .border(1.dp, GraphiteSlate, RoundedCornerShape(18.dp))
                    .clickable(
                        role = Role.Button,
                        enabled = enabled && !isLoading,
                        onClick = onSecondary
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(secondaryText, style = CreateRideText.button.copy(color = IceWhite))
            }
        }
        PrimaryButton(
            text = primaryText,
            onClick = onPrimary,
            modifier = Modifier.weight(1f),
            icon = primaryIcon,
            isLoading = isLoading,
            enabled = enabled,
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true,
) {
    val active = enabled && !isLoading
    Row(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (enabled) ElectricCyan else ElectricCyan.copy(alpha = 0.4f))
            .clickable(role = Role.Button, enabled = active, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = ObsidianBlack,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = CreateRideText.button.copy(color = ObsidianBlack))
        if (icon != null && !isLoading) {
            Spacer(Modifier.width(10.dp))
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = ObsidianBlack,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = IceWhite,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = CreateRideText.button.copy(fontSize = 16.sp, color = IceWhite))
    }
}

@Composable
fun StepIntro(title: String, sub: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = CreateRideText.heading, modifier = Modifier.semantics { heading() })
        Text(sub, style = CreateRideText.sub)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(text, style = CreateRideText.label)
        if (trailing != null) Text(trailing, style = CreateRideText.small)
    }
}

/** Blocking problems of the step, announced politely to screen readers. */
@Composable
fun IssueList(issues: List<DraftIssue>, modifier: Modifier = Modifier) {
    if (issues.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CoralRed.copy(alpha = 0.10f))
            .border(1.dp, CoralRed.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        issues.forEach { issue ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    painterResource(R.drawable.ic_alert),
                    contentDescription = null,
                    tint = CoralRed,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(CreateRideUiMapper.issueText(issue)),
                    style = CreateRideText.body.copy(fontSize = 15.sp)
                )
            }
        }
    }
}

/** Two-way segmented control (e.g. Motorcycle / Bicycle). */
@Composable
fun <T> SegmentedPicker(
    options: List<SegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, CardShape)
            .padding(5.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            val on = option.value == selected
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) ElectricCyan else Color.Transparent)
                    .selectable(
                        selected = on,
                        role = Role.RadioButton,
                        onClick = { onSelect(option.value) }),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (option.icon != null) {
                    Icon(
                        painterResource(option.icon),
                        contentDescription = null,
                        tint = if (on) ObsidianBlack else IceWhite,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    option.label,
                    style = CreateRideText.bodyStrong.copy(
                        fontSize = 16.sp,
                        color = if (on) ObsidianBlack else IceWhite
                    )
                )
            }
        }
    }
}

data class SegmentOption<T>(val value: T, val label: String, @DrawableRes val icon: Int? = null)

/** Equal-width cards with a title and hint (pace, visibility, joining). */
@Composable
fun <T> ChipChoice(
    options: List<ChipOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val on = option.value == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 84.dp)
                    .clip(CardShape)
                    .background(if (on) Teal else KuroiBlack)
                    .border(
                        if (on) BorderStroke(1.5.dp, CyberCyan) else BorderStroke(
                            1.dp,
                            GraphiteSlate
                        ), CardShape
                    )
                    .selectable(
                        selected = on,
                        role = Role.RadioButton,
                        onClick = { onSelect(option.value) })
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                Text(option.label, style = CreateRideText.bodyStrong.copy(fontSize = 16.sp))
                Text(option.hint, style = CreateRideText.small)
            }
        }
    }
}

data class ChipOption<T>(val value: T, val label: String, val hint: String)

/** Full-width radio card (crew chat options). [content] shows under the selected card. */
@Composable
fun OptionCard(
    title: String,
    hint: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(CardShape)
            .background(if (selected) Teal else KuroiBlack)
            .border(
                if (selected) BorderStroke(1.5.dp, CyberCyan) else BorderStroke(
                    1.dp,
                    GraphiteSlate
                ), CardShape
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(20.dp)
                .clip(CircleShape)
                .then(
                    if (selected) Modifier
                        .border(6.dp, CyberCyan, CircleShape)
                        .background(ObsidianBlack)
                    else Modifier.border(2.dp, Color(0xFF4A5361), CircleShape)
                )
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(title, style = CreateRideText.bodyStrong)
                if (badge != null) {
                    Text(
                        badge,
                        style = CreateRideText.label.copy(
                            fontSize = 11.sp,
                            color = CyberCyan,
                            letterSpacing = 0.8.sp
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Teal)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(hint, style = CreateRideText.small.copy(fontSize = 14.sp))
        }
    }
}

/** − value + control. */
@Composable
fun Stepper(
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusDescription: String,
    plusDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, CardShape)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepperButton(R.drawable.ic_minus, minusDescription, enabled, onMinus)
        Text(
            value,
            style = CreateRideText.bodyStrong.copy(color = if (enabled) IceWhite else SteelGray),
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        StepperButton(R.drawable.ic_plus, plusDescription, enabled, onPlus)
    }
}

@Composable
private fun StepperButton(
    @DrawableRes icon: Int,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(GraphiteSlate.copy(alpha = if (enabled) 1f else 0.4f))
            .clickable(
                role = Role.Button,
                enabled = enabled,
                onClickLabel = description,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = IceWhite,
            modifier = Modifier.size(16.dp)
        )
    }
}

/** A tappable field that opens a picker (date / time). */
@Composable
fun PickerField(
    label: String,
    value: String?,
    placeholder: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = CreateRideText.label)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(KuroiBlack)
                .border(1.dp, GraphiteSlate, RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(18.dp)
            )
            Text(
                value ?: placeholder,
                style = CreateRideText.body.copy(color = if (value == null) SteelGray else IceWhite)
            )
        }
    }
}

/** Rounded surface used for grouped rows. */
@Composable
fun CardSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, RoundedCornerShape(22.dp)),
        content = content,
    )
}

// ---------------------------------------------------------------- previews

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun StepHeaderPreview() {
    TheRidersTheme {
        StepHeader(
            title = "Create a ride",
            subtitle = "Step 2 of 4 · Details",
            onBack = {},
            step = 2
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun StepHeaderReviewPreview() {
    TheRidersTheme {
        StepHeader(
            title = "Review",
            subtitle = "Check it before it goes live",
            onBack = {},
            step = null
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun StepBottomBarPreview() {
    TheRidersTheme {
        StepBottomBar(primaryText = "Continue", onPrimary = {}, onSecondary = {})
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun StepBottomBarLoadingPreview() {
    TheRidersTheme {
        StepBottomBar(
            primaryText = "Publishing…",
            onPrimary = {},
            primaryIcon = null,
            isLoading = true
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 360)
@Composable
private fun PrimaryButtonPreview() {
    TheRidersTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(
                text = "Publish ride",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                icon = R.drawable.ic_send
            )
            PrimaryButton(
                text = "Publishing…",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                isLoading = true
            )
            PrimaryButton(
                text = "Disabled",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                enabled = false
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 360)
@Composable
private fun SecondaryButtonPreview() {
    TheRidersTheme {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(
                text = "Share",
                onClick = {},
                icon = R.drawable.ic_share,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = "Open chat",
                onClick = {},
                icon = R.drawable.ic_message,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun StepIntroPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp)) {
            StepIntro(
                title = "Tell riders about it",
                sub = "A good name and cover photo make your ride stand out in Upcoming rides."
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun SectionLabelPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("PHOTOS", trailing = "2 of 10 · first is the cover")
            SectionLabel("PACE")
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun IssueListPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp)) {
            IssueList(listOf(DraftIssue.DATE_MISSING, DraftIssue.START_TOO_SOON))
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun SegmentedPickerPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp)) {
            SegmentedPicker(
                options = listOf(
                    SegmentOption(VehicleType.MOTORCYCLE, "Motorcycle", R.drawable.ic_bike),
                    SegmentOption(VehicleType.BICYCLE, "Bicycle", R.drawable.ic_route),
                ),
                selected = VehicleType.MOTORCYCLE,
                onSelect = {},
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun ChipChoicePreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp)) {
            ChipChoice(
                options = listOf(
                    ChipOption(RideDifficulty.EASY, "Chill", "Relaxed, regroup often"),
                    ChipOption(RideDifficulty.MODERATE, "Steady", "Keep a good rhythm"),
                    ChipOption(RideDifficulty.HARD, "Fast", "Experienced riders"),
                ),
                selected = RideDifficulty.EASY,
                onSelect = {},
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun OptionCardPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OptionCard(
                title = "Create a group chat",
                hint = "Named after the ride. You are the owner.",
                selected = true,
                onClick = {},
                badge = "RECOMMENDED",
            )
            OptionCard(
                title = "No chat for now",
                hint = "Riders can still join the ride.",
                selected = false,
                onClick = {})
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun StepperPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Stepper(
                value = "about 2h 30m",
                onMinus = {},
                onPlus = {},
                minusDescription = "Shorter",
                plusDescription = "Longer"
            )
            Stepper(
                value = "No limit",
                onMinus = {},
                onPlus = {},
                minusDescription = "Fewer",
                plusDescription = "More",
                enabled = false
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun PickerFieldPreview() {
    TheRidersTheme {
        Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PickerField(
                "DATE",
                "Sun, Nov 16",
                "Pick a date",
                R.drawable.ic_calendar,
                onClick = {},
                modifier = Modifier.weight(1f)
            )
            PickerField(
                "MEET-UP TIME",
                null,
                "Pick a time",
                R.drawable.ic_clock,
                onClick = {},
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun CardSurfacePreview() {
    TheRidersTheme {
        CardSurface(Modifier.padding(20.dp)) {
            Text(
                "Grouped rows live in here",
                style = CreateRideText.body,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
