package com.theriders.ui.pages.chat.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.theriders.R
import com.theriders.domain.chat.model.ConnectionState
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.AvatarPalette
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.SpotsGreen
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.fontFamily
import kotlin.math.abs

/** Text styles of the chat screens (Afacad, matching the "Crew chat" artboards). */
object ChatText {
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
    val rowTitle = TextStyle(
        fontFamily = fontFamily,
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        color = IceWhite
    )
    val body =
        TextStyle(fontFamily = fontFamily, fontSize = 16.sp, lineHeight = 21.sp, color = IceWhite)
    val preview = TextStyle(fontFamily = fontFamily, fontSize = 15.sp, color = SteelGray)
    val small =
        TextStyle(fontFamily = fontFamily, fontSize = 13.sp, lineHeight = 17.sp, color = SteelGray)
    val tiny = TextStyle(
        fontFamily = fontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = SteelGray
    )
    val label = TextStyle(
        fontFamily = fontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = SteelGray,
    )
    val button =
        TextStyle(fontFamily = fontFamily, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
}

val ChatCardShape = RoundedCornerShape(18.dp)

/** Picture when there is one, otherwise initials on a colour derived from [seed]. */
@Composable
fun ChatAvatar(
    name: String?,
    seed: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    shape: Shape = CircleShape,
    pictureUrl: String? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(avatarColor(seed))
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials(name),
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = (size.value * 0.32f).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            ),
        )
        if (pictureUrl != null) {
            AsyncImage(
                model = pictureUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size),
            )
        }
    }
}

fun avatarColor(seed: String): Color = AvatarPalette[abs(seed.hashCode()) % AvatarPalette.size]

/** "Aryan Marwaha" → "AM", "NightOwl" → "N". */
fun initials(name: String?): String {
    val words = name?.trim()?.split(Regex("\\s+"))?.filter { it.isNotEmpty() }.orEmpty()
    return words.take(2).joinToString("") { it.first().uppercaseChar().toString() }
}

/** Live / Reconnecting / Offline dot + label (inbox header). */
@Composable
fun ConnectionPill(state: ConnectionState, modifier: Modifier = Modifier) {
    val (dot, label) = when (state) {
        ConnectionState.LIVE -> SpotsGreen to R.string.chat_connection_live
        ConnectionState.CONNECTING -> Color(0xFFFFC857) to R.string.chat_connection_connecting
        ConnectionState.OFFLINE -> SteelGray to R.string.chat_connection_offline
    }
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(dot))
        Text(stringResource(label), style = ChatText.small)
    }
}

/** 44 dp square icon button with the app's outlined dark look. */
@Composable
fun ChatIconButton(
    icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = IceWhite,
) {
    androidx.compose.material3.IconButton(
        onClick = onClick,
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(KuroiBlack)
            .border(1.dp, GraphiteSlate, RoundedCornerShape(14.dp)),
    ) {
        Icon(
            painterResource(icon),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Preview
@Composable
private fun ChatStylePreview() {
    TheRidersTheme {
        Column(
            Modifier
                .background(Color(0xFF0B0D10))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChatAvatar(
                    "Sunday Nandi Hills",
                    seed = "c1",
                    shape = RoundedCornerShape(16.dp),
                    size = 52.dp
                )
                ChatAvatar("Meera Kapoor", seed = "u2")
            }
            ConnectionState.entries.forEach { ConnectionPill(it) }
            ChatIconButton(R.drawable.ic_chevron_left, "Back", onClick = {})
        }
    }
}
