package com.theriders.ui.component.common.cards

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.theriders.ui.theme.contants.Teal
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.ui.component.common.ShortUserGreetingHeader
import com.theriders.ui.component.common.shimmers.GreetingHeaderShimmer
import com.theriders.ui.theme.TheRidersTheme

sealed interface GreetingHeaderState {
    data class Success(
        val firstName: String,
        val nameInitials: String,
        @param:StringRes val greetingResId: Int,
        val profileImg: String?,
        @param:DrawableRes val fallbackProfileResId: Int = R.drawable.ic_launcher_background,
    ) : GreetingHeaderState

    data object Loading : GreetingHeaderState
}

@Composable
fun GreetingHeaderCard(
    modifier: Modifier = Modifier,
    greetingHeaderState: GreetingHeaderState,
    onExploreRoutesClick: () -> Unit = {},
) {
    when (greetingHeaderState) {
        GreetingHeaderState.Loading -> {
            GreetingHeaderShimmer(modifier)
        }

        is GreetingHeaderState.Success -> {
            GreetingHeaderCardContent(
                modifier,
                greetingHeaderState,
                onExploreRoutesClick
            )
        }
    }

}

@Composable
private fun GreetingHeaderCardContent(
    modifier: Modifier,
    uiState: GreetingHeaderState.Success,
    onExploreRoutesClick: () -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        ShortUserGreetingHeader(
            firstName = uiState.firstName,
            nameInitials = uiState.nameInitials,
            greetingResId = uiState.greetingResId,
            profileImg = uiState.profileImg,
            fallbackProfileResId = uiState.fallbackProfileResId
        )
        // "Create a ride" lives in the floating button now; this is the way into ride search.
        ExploreRoutesTile(onClick = onExploreRoutesClick)
    }
}

/** Wide "Explore routes" tile: opens ride search. */
@Composable
fun ExploreRoutesTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.onTertiaryContainer, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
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
                painterResource(R.drawable.ic_explore),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.explore_routes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                stringResource(R.string.explore_routes_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        Icon(
            painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}


@Preview
@Composable
fun GreetingHeaderCardPreview() {
    TheRidersTheme() {
        GreetingHeaderCard(
            greetingHeaderState = GreetingHeaderState.Success(
                firstName = "Aryan",
                nameInitials = "AM",
                greetingResId = R.string.good_evening_x,
                profileImg = null,
                fallbackProfileResId = R.drawable.ic_launcher_background

            )
        )
    }
}

@Preview
@Composable
fun GreetingHeaderCardPreview2() {
    TheRidersTheme() {
        GreetingHeaderCard(
            greetingHeaderState = GreetingHeaderState.Loading
        )
    }
}