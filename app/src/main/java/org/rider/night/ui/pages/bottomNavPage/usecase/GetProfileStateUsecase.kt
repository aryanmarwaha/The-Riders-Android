package org.rider.night.ui.pages.bottomNavPage.usecase

import org.rider.night.R
import org.rider.night.ui.pages.bottomNavPage.BottomNavUiState
import org.rider.night.ui.pages.bottomNavPage.TabType
import javax.inject.Inject

class GetProfileTabStateUseCase @Inject constructor() {
    fun getOrFetch(): BottomNavUiState {
        return BottomNavUiState.Success(
            TabType.MY_PROFILE,
            BottomNavUiState.Success.ActionBarUiState(fallbackDescriptionResId = R.string.community)
        )
    }
}