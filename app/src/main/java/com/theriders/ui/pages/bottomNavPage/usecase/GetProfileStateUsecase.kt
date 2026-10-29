package com.theriders.ui.pages.bottomNavPage.usecase

import com.theriders.R
import com.theriders.ui.pages.bottomNavPage.BottomNavUiState
import com.theriders.ui.pages.bottomNavPage.TabType
import javax.inject.Inject

class GetProfileTabStateUseCase @Inject constructor() {
    fun getOrFetch(): BottomNavUiState {
        return BottomNavUiState.Success(
            TabType.MY_PROFILE,
            BottomNavUiState.Success.ActionBarUiState(fallbackDescriptionResId = R.string.community)
        )
    }
}