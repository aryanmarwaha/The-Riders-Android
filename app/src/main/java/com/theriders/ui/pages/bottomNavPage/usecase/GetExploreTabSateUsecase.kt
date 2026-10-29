package com.theriders.ui.pages.bottomNavPage.usecase

import com.theriders.R
import com.theriders.ui.pages.bottomNavPage.BottomNavUiState
import com.theriders.ui.pages.bottomNavPage.TabType
import javax.inject.Inject

class GetExploreTabStateUseCase @Inject constructor() {
    fun getOrFetch(): BottomNavUiState {
        return BottomNavUiState.Success(
            TabType.EXPLORE,
            BottomNavUiState.Success.ActionBarUiState(titleResId = R.string.explore)
        )
    }
}