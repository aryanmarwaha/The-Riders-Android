package com.theriders.ui.pages.profile.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.theriders.R
import com.theriders.domain.profile.model.RiderStats
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.AvatarPalette
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.MidnightSlate
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SpotsGreen
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.fontFamily
import java.util.Locale
import kotlin.math.abs

/** Text styles of the profile screens (Afacad, matching the "My account" artboards). */
object ProfileText {
    val title = TextStyle(
        fontFamily = fontFamily,
        fontSize = 30.sp,
        fontWeight = FontWeight.Medium,
        color = IceWhite
    )
    val header = TextStyle(
        fontFamily = fontFamily,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = IceWhite
    )
    val section = TextStyle(
        fontFamily = fontFamily,
        fontSize = 22.sp,
        fontWeight = FontWeight.Medium,
        color = IceWhite
    )
    val rowTitle = TextStyle(
        fontFamily = fontFamily,
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        color = IceWhite
    )
    val body =
        TextStyle(fontFamily = fontFamily, fontSize = 16.sp, lineHeight = 21.sp, color = IceWhite)
    val bio = TextStyle(
        fontFamily = fontFamily,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        color = Color(0xFFC9D0DA)
    )
    val small =
        TextStyle(fontFamily = fontFamily, fontSize = 13.sp, lineHeight = 17.sp, color = SteelGray)
    val label = TextStyle(
        fontFamily = fontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = SteelGray,
    )
    val stat = TextStyle(
        fontFamily = fontFamily,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        color = IceWhite
    )
    val button =
        TextStyle(fontFamily = fontFamily, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
}

val ProfileCardShape = RoundedCornerShape(20.dp)
val ProfileDivider = Color(0xFF1A2029)

fun avatarColor(seed: String): Color = AvatarPalette[abs(seed.hashCode()) % AvatarPalette.size]

/** "Aryan Marwaha" → "AM", "NightOwl" → "N". */
fun initials(name: String?): String {
    val words = name?.trim()?.split(Regex("\\s+"))?.filter { it.isNotEmpty() }.orEmpty()
    return words.take(2).joinToString("") { it.first().uppercaseChar().toString() }
}

/** Image request cached by the media key (presigned URLs change on every fetch). */
@Composable
private fun cachedModel(url: String?, cacheKey: String?): Any? {
    if (url == null) return null
    if (cacheKey == null) return url
    return ImageRequest.Builder(LocalContext.current)
        .data(url)
        .memoryCacheKey(cacheKey)
        .diskCacheKey(cacheKey)
        .build()
}

/** Photo when there is one (or a local [localUri] just picked), otherwise initials on a colour derived from [seed]. */
@Composable
fun ProfileAvatar(
    name: String?,
    seed: String,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    url: String? = null,
    cacheKey: String? = null,
    localUri: String? = null,
    borderColor: Color? = ObsidianBlack,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(avatarColor(seed))
            .then(
                if (borderColor != null) Modifier.border(
                    4.dp,
                    borderColor,
                    CircleShape
                ) else Modifier
            )
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initials(name),
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = (size.value * 0.33f).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            ),
        )
        val model = localUri ?: cachedModel(url, cacheKey)
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size),
            )
        }
    }
}

/** Cover photo, or a gradient tinted from [seed] when there is none. */
@Composable
fun ProfileCover(
    seed: String,
    modifier: Modifier = Modifier,
    url: String? = null,
    cacheKey: String? = null,
    localUri: String? = null,
    height: Dp = 150.dp,
) {
    val tint = avatarColor(seed)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        tint.copy(alpha = 0.55f),
                        KuroiBlack,
                        MidnightSlate
                    )
                )
            )
            .clearAndSetSemantics { },
    ) {
        val model = localUri ?: cachedModel(url, cacheKey)
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
fun ProfileIconButton(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
) {
    Box(
        modifier
            .size(44.dp)
            .clip(shape)
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), null, tint = IceWhite, modifier = Modifier.size(20.dp))
    }
}

/** Back button + title, as on every sub-screen. */
@Composable
fun ProfileTopBar(
    title: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProfileIconButton(R.drawable.ic_chevron_left, stringResource(R.string.profile_back), onBack)
        Text(
            title.orEmpty(),
            style = ProfileText.header,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing()
    }
}

@Composable
fun ProfilePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ElectricCyan,
            contentColor = ObsidianBlack,
            disabledContainerColor = GraphiteSlate,
            disabledContentColor = SteelGray,
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
    ) {
        if (loading) CircularProgressIndicator(
            color = SteelGray,
            strokeWidth = 2.dp,
            modifier = Modifier.size(20.dp)
        )
        else Text(text, style = ProfileText.button)
    }
}

@Composable
fun ProfileSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = ProfileText.button.copy(color = if (enabled) IceWhite else SteelGray))
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = SteelGray) {
    Text(
        text.uppercase(Locale.getDefault()),
        style = ProfileText.label.copy(color = color),
        modifier = modifier.semantics { heading() })
}

/** Rounded card holding rows separated by dividers. */
@Composable
fun ProfileCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(ProfileCardShape)
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, ProfileCardShape),
    ) { content() }
}

@Composable
fun CardDivider() = HorizontalDivider(color = GraphiteSlate, thickness = 1.dp)

/** A tappable settings/shortcut row: title, optional value, chevron. */
@Composable
fun NavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    @DrawableRes icon: Int? = null,
    titleColor: Color = IceWhite,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) Icon(
            painterResource(icon),
            null,
            tint = SteelGray,
            modifier = Modifier.size(20.dp)
        )
        Text(
            title,
            style = ProfileText.body.copy(color = titleColor),
            modifier = Modifier.weight(1f)
        )
        if (value != null) Text(value, style = ProfileText.small.copy(fontSize = 14.sp))
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            null,
            tint = SteelGray,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painterResource(R.drawable.ic_shield_check),
            null,
            tint = SpotsGreen,
            modifier = Modifier.size(16.dp)
        )
        Text(
            stringResource(R.string.profile_verified_rider),
            style = ProfileText.small.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = SpotsGreen
            )
        )
    }
}

/**
 * Rides · km ridden · Crew. With [onClick] each number is a button that explains what it counts.
 * Null [stats] shows dashes (still loading).
 */
@Composable
fun StatsRow(
    stats: RiderStats?,
    locale: Locale,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val cells = listOf(
        (stats?.let { ProfileFormat.count(it.completedRides, locale) }
            ?: "–") to stringResource(R.string.profile_stat_rides),
        (stats?.let { ProfileFormat.km(it.distanceMeters, locale) }
            ?: "–") to stringResource(R.string.profile_stat_km),
        (stats?.let { ProfileFormat.count(it.crewCount, locale) }
            ?: "–") to stringResource(R.string.profile_stat_crew),
    )
    val explain = stringResource(R.string.profile_stat_explain)
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(color = ProfileDivider)
        Row(Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp)) {
            cells.forEachIndexed { index, (value, label) ->
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .then(
                            if (onClick != null) Modifier
                                .clickable(role = Role.Button, onClick = onClick)
                                .semantics { contentDescription = "$value $label, $explain" }
                            else Modifier.semantics(mergeDescendants = true) {}
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(value, style = ProfileText.stat)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(label, style = ProfileText.small)
                        if (onClick != null) Icon(
                            painterResource(R.drawable.ic_info),
                            null,
                            tint = SteelGray,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                if (index < cells.lastIndex) Box(
                    Modifier
                        .size(width = 1.dp, height = 44.dp)
                        .background(ProfileDivider)
                        .align(Alignment.CenterVertically)
                )
            }
        }
        HorizontalDivider(color = ProfileDivider)
    }
}

/** Centered empty / error block with an optional action. */
@Composable
fun ProfileMessage(
    title: String,
    body: String?,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = ProfileText.rowTitle, textAlign = TextAlign.Center)
        if (body != null) Text(
            body,
            style = ProfileText.small.copy(fontSize = 14.sp),
            textAlign = TextAlign.Center
        )
        if (action != null) {
            Text(
                action,
                style = ProfileText.button.copy(color = ElectricCyan),
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

@Preview(widthDp = 390, backgroundColor = 0xFF0B0D10, showBackground = true)
@Composable
private fun ProfileUiPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ProfileCover(seed = "u-me", height = 100.dp)
            ProfileAvatar("Aryan Marwaha", "u-me", size = 72.dp)
            VerifiedBadge()
            StatsRow(com.theriders.ui.preview.ProfilePreviewSamples.stats, Locale.US, onClick = {})
            ProfileCard {
                NavRow("My rides", onClick = {}, value = "2 upcoming")
                CardDivider()
                NavRow("Account & settings", onClick = {})
            }
            ProfilePrimaryButton("Save", onClick = {})
        }
    }
}
