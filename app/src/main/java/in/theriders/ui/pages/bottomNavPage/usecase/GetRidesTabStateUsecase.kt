package `in`.theriders.ui.pages.bottomNavPage.usecase

import `in`.theriders.R
import `in`.theriders.ui.pages.bottomNavPage.BottomNavUiState
import `in`.theriders.ui.pages.bottomNavPage.TabType
import javax.inject.Inject

class GetRidesTabStateUseCase @Inject constructor() {
    fun getOrFetch(): BottomNavUiState {
        return BottomNavUiState.Success(
            TabType.RIDES,
            BottomNavUiState.Success.ActionBarUiState(fallbackDescriptionResId = R.string.community)
        )
    }
}