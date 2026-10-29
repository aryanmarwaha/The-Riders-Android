package `in`.theriders.ui.pages.bottomNavPage.usecase

import `in`.theriders.R
import `in`.theriders.ui.pages.bottomNavPage.BottomNavUiState
import `in`.theriders.ui.pages.bottomNavPage.TabType
import javax.inject.Inject

class GetProfileTabStateUseCase @Inject constructor() {
    fun getOrFetch(): BottomNavUiState {
        return BottomNavUiState.Success(
            TabType.MY_PROFILE,
            BottomNavUiState.Success.ActionBarUiState(fallbackDescriptionResId = R.string.community)
        )
    }
}