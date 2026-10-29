package `in`.theriders.ui.pages.bottomNavPage.usecase

import `in`.theriders.R
import `in`.theriders.ui.pages.bottomNavPage.BottomNavUiState
import `in`.theriders.ui.pages.bottomNavPage.TabType
import javax.inject.Inject

class GetExploreTabStateUseCase @Inject constructor() {
    fun getOrFetch(): BottomNavUiState {
        return BottomNavUiState.Success(
            TabType.EXPLORE,
            BottomNavUiState.Success.ActionBarUiState(titleResId = R.string.explore)
        )
    }
}