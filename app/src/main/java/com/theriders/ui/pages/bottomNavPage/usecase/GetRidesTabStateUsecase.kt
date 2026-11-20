package com.theriders.ui.pages.bottomNavPage.usecase

import com.theriders.R
import com.theriders.domain.model.profile.Viewer
import com.theriders.domain.profile.usecase.ObserveViewerUseCase
import com.theriders.ui.pages.bottomNavPage.BottomNavUiState
import com.theriders.ui.pages.bottomNavPage.TabType
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Rides tab action bar: the rider's home city when set (local profile snapshot), else "Community". */
class GetRidesTabStateUseCase @Inject constructor(
    private val observeViewer: ObserveViewerUseCase,
) {
    suspend fun getOrFetch(): BottomNavUiState {
        val city =
            (observeViewer().first() as? Viewer.Member)?.profile?.homeCity?.takeIf { it.isNotBlank() }
        return BottomNavUiState.Success(
            TabType.RIDES,
            BottomNavUiState.Success.ActionBarUiState(
                descriptionText = city,
                fallbackDescriptionResId = R.string.community,
                titleResId = R.string.the_riders
            )
        )
    }
}
