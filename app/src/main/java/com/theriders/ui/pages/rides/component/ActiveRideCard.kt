package com.theriders.ui.pages.rides.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SpotsGreen

/** Display-ready "Active now" card. */
data class ActiveRideUiModel(
    val id: String,
    val title: String,
    /** "Started 40 min ago · you're riding". */
    val statusLine: String,
    /** "Yelahanka → Nandi Hills · 12 riders". */
    val detailLine: String?,
    /** Null = no crew chat (or not joined): the chat button is hidden. */
    val conversationId: String?,
)

/** "● Active now" header with See all (only shown while the viewer has an ongoing ride). */
@Composable
fun ActiveRidesHeader(onSeeAll: () -> Unit, modifier: Modifier = Modifier) {
    val pulse by rememberInfiniteTransition(label = "live").animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "liveDot",
    )
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .alpha(pulse)
                .clip(CircleShape)
                .background(SpotsGreen)
        )
        Text(
            stringResource(R.string.rides_active_now),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .padding(start = 10.dp)
                .weight(1f)
                .semantics { heading() },
        )
        Text(
            stringResource(R.string.rides_see_all),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    onClickLabel = stringResource(R.string.rides_see_all_active_cd),
                    onClick = onSeeAll
                )
                .padding(horizontal = 6.dp, vertical = 10.dp),
        )
    }
}

/** A live ride the viewer is in: LIVE badge, when it started, route and riders, and Open ride / Crew chat. */
@Composable
fun ActiveRideCard(
    ride: ActiveRideUiModel,
    onOpen: () -> Unit,
    onOpenChat: (conversationId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF10302A),
                        MaterialTheme.colorScheme.surfaceContainer
                    )
                )
            )
            .border(1.dp, Color(0xFF1F5A49), shape)
            .clickable(onClick = onOpen)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                stringResource(R.string.rides_live),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = ObsidianBlack,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(SpotsGreen)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
            Text(
                ride.statusLine,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9FE8C9),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            ride.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        ride.detailLine?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onOpen,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SpotsGreen,
                    contentColor = ObsidianBlack
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
            ) { Text(stringResource(R.string.rides_open_ride), fontWeight = FontWeight.SemiBold) }
            ride.conversationId?.let { id ->
                OutlinedButton(
                    onClick = { onOpenChat(id) },
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2E6B58)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                ) {
                    Text(
                        stringResource(R.string.rides_crew_chat),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun ActiveRideCardPreview() {
    TheRidersTheme {
        Column(
            Modifier
                .background(ObsidianBlack)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ActiveRidesHeader(onSeeAll = {})
            ActiveRideCard(
                ActiveRideUiModel(
                    id = "r1",
                    title = "Nandi Hills climb",
                    statusLine = "Started 40 min ago · you're riding",
                    detailLine = "Yelahanka → Nandi Hills top · 12 riders",
                    conversationId = "c1",
                ),
                onOpen = {},
                onOpenChat = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
