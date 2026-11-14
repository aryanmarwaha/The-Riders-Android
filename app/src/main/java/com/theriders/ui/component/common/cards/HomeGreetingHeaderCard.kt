package com.theriders.ui.component.common.cards

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.ui.component.common.ShortUserGreetingHeader
import com.theriders.ui.component.common.shimmers.HomeGreetingHeaderShimmer
import com.theriders.ui.component.cta.LargeActionCard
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
fun HomeGreetingHeaderCard(
    modifier: Modifier = Modifier,
    greetingHeaderState: GreetingHeaderState,
    onCreateRideClick: () -> Unit = {},
    onExploreRoutesClick: () -> Unit = {},
) {
    when (greetingHeaderState) {
        GreetingHeaderState.Loading -> {
            HomeGreetingHeaderShimmer(modifier)
        }

        is GreetingHeaderState.Success -> {
            HomeGreetingHeaderCardContent(
                modifier,
                greetingHeaderState,
                onCreateRideClick,
                onExploreRoutesClick
            )
        }
    }

}

@Composable
private fun HomeGreetingHeaderCardContent(
    modifier: Modifier,
    uiState: GreetingHeaderState.Success,
    onCreateRideClick: () -> Unit,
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LargeActionCard(
                modifier = Modifier.weight(1f),
                iconResId = R.drawable.ic_plus,
                isPrimary = true,
                labelResId = R.string.create_a_ride,
                descriptionResId = R.string.lead_the_way,
                onClick = onCreateRideClick
            )

            LargeActionCard(
                modifier = Modifier.weight(1f),
                iconResId = R.drawable.ic_maps,
                isPrimary = false,
                labelResId = R.string.explore_routes,
                descriptionResId = R.string.find_your_next_road,
                onClick = onExploreRoutesClick
            )
        }
    }
}


@Preview
@Composable
fun HomeGreetingHeaderCardPreview() {
    TheRidersTheme() {
        HomeGreetingHeaderCard(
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
fun HomeGreetingHeaderCardPreview2() {
    TheRidersTheme() {
        HomeGreetingHeaderCard(
            greetingHeaderState = GreetingHeaderState.Loading
        )
    }
}