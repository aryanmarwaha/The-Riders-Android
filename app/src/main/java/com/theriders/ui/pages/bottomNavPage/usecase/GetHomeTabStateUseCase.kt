package com.theriders.ui.pages.bottomNavPage.usecase

import com.theriders.R
import com.theriders.ui.pages.bottomNavPage.BottomNavUiState
import com.theriders.ui.pages.bottomNavPage.TabType
import javax.inject.Inject

class GetHomeTabStateUseCase @Inject constructor() {
    fun getOrFetch(): BottomNavUiState {
        return BottomNavUiState.Success(
            TabType.HOME,
            BottomNavUiState.Success.ActionBarUiState(
                fallbackDescriptionResId = R.string.community,
                titleResId = R.string.the_riders
            )
        )
    }
}
