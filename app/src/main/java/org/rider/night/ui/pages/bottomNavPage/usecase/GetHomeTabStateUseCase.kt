package org.rider.night.ui.pages.bottomNavPage.usecase

import org.rider.night.R
import org.rider.night.ui.pages.bottomNavPage.BottomNavUiState
import org.rider.night.ui.pages.bottomNavPage.TabType
import javax.inject.Inject

class GetHomeTabStateUseCase @Inject constructor() {
    fun getOrFetch(): BottomNavUiState {
        return BottomNavUiState.Success(
            TabType.HOME,
            BottomNavUiState.Success.ActionBarUiState(
                fallbackDescriptionResId = R.string.community,
                titleResId = R.string.night_rider
            )
        )
    }
}