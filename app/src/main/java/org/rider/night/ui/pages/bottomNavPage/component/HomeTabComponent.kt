package org.rider.night.ui.pages.bottomNavPage.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.rider.night.ui.component.common.shimmers.HomeTabShimmer
import org.rider.night.ui.pages.bottomNavPage.viewModels.HomeTabComponentViewModel
import org.rider.night.ui.theme.NightRiderTheme

sealed interface HomeTabUiSate {
    data object Loading : HomeTabUiSate
    data object NoInternetState: HomeTabUiSate
    data object InternalServerErrorState: HomeTabUiSate
    data class Success(
        val hello: String = "Hello World"
    ) : HomeTabUiSate
}

@Composable
fun HomeTabComponent(modifier: Modifier = Modifier) {
    val viewModel: HomeTabComponentViewModel = hiltViewModel<HomeTabComponentViewModel.Impl>()
    val homeTabUiSate by viewModel.homeTabUiState.collectAsStateWithLifecycle()
    if (homeTabUiSate is HomeTabUiSate.Loading) {
        HomeTabShimmer(modifier = modifier)
        return
    }
}


@Preview
@Composable
fun HomeTabComponentPreview() {
    NightRiderTheme() {
        HomeTabComponent()
    }
}