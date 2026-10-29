package `in`.theriders.ui.pages.bottomNavPage.usecase

import `in`.theriders.R
import `in`.theriders.ui.pages.bottomNavPage.BottomNavUiState
import `in`.theriders.ui.pages.bottomNavPage.TabType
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