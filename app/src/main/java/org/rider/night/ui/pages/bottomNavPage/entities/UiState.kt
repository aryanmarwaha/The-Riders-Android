package org.rider.night.ui.pages.bottomNavPage.entities

sealed interface UiState {
    data object WholePageShimmer: UiState
    data object Loading: UiState
}