package org.rider.night.ui.pages.bottomNavPage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import org.rider.night.ui.pages.bottomNavPage.entities.UiState
import org.rider.night.ui.pages.bottomNavPage.viewModels.BottomNavViewModel
import org.rider.night.ui.theme.SystemBarsTheme

@Composable
fun BottomNavPage(onCommand: () -> Unit, navController: NavController) {
    val viewModel: BottomNavViewModel = hiltViewModel<BottomNavViewModel.Impl>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SystemBarsTheme()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .background(Color.DarkGray)
    ) {
        Text(
            when (uiState) {
                UiState.WholePageShimmer -> "Whole Page Shimmer"
                UiState.Loading -> "Loading"
            }
        )
    }
}