package org.rider.night.ui.pages.bottomNavPage.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.rider.night.ui.component.common.cards.GreetingHeaderState
import org.rider.night.ui.component.common.cards.HomeGreetingHeaderCard
import org.rider.night.ui.component.common.shimmers.HomeTabShimmer
import org.rider.night.ui.pages.bottomNavPage.viewModels.HomeTabComponentViewModel
import org.rider.night.ui.theme.NightRiderTheme

sealed interface HomeTabUiSate {
    data object Loading : HomeTabUiSate
    data object NoInternetState : HomeTabUiSate
    data object InternalServerErrorState : HomeTabUiSate
    data class Success(
        val greetingHeader: GreetingHeaderState? = null
    ) : HomeTabUiSate
}

@Composable
fun ColumnScope.HomeTabComponent(modifier: Modifier = Modifier) {
    val viewModel: HomeTabComponentViewModel = hiltViewModel<HomeTabComponentViewModel.Impl>()
    val homeTabUiSate by viewModel.homeTabUiState.collectAsStateWithLifecycle()
    if (homeTabUiSate is HomeTabUiSate.Loading) {
        HomeTabShimmer(modifier = modifier)
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .weight(1f)
            .background(MaterialTheme.colorScheme.background)
            .padding(vertical = 24.dp)
    ) {
        (homeTabUiSate as? HomeTabUiSate.Success)?.greetingHeader?.let { state ->
            item {
                HomeGreetingHeaderCard(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    greetingHeaderState = state
                )
            }
        }
    }
}


@Preview
@Composable
fun HomeTabComponentPreview() {
    NightRiderTheme() {
        Column() {
            HomeTabComponent()
        }
    }
}