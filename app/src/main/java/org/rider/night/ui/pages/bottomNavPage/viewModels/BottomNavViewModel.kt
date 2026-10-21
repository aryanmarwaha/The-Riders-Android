package org.rider.night.ui.pages.bottomNavPage.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.rider.night.ui.pages.bottomNavPage.BottomNavUiState
import org.rider.night.ui.pages.bottomNavPage.TabType
import org.rider.night.ui.pages.bottomNavPage.usecase.GetCommunityTabStateUseCase
import org.rider.night.ui.pages.bottomNavPage.usecase.GetExploreTabStateUseCase
import org.rider.night.ui.pages.bottomNavPage.usecase.GetHomeTabStateUseCase
import org.rider.night.ui.pages.bottomNavPage.usecase.GetProfileTabStateUseCase
import org.rider.night.ui.pages.bottomNavPage.usecase.GetRidesTabStateUseCase
import org.rider.night.ui.pages.bottomNavPage.utils.Constants
import javax.inject.Inject

interface BottomNavViewModel {
    val bottomNavUiState: StateFlow<BottomNavUiState>
    fun handleAction(action: UiAction)

    sealed interface UiAction {
        data class OpenTab(val tab: TabType) : UiAction
    }

    @HiltViewModel
    class Impl @Inject constructor(
        private val savedStateHandle: SavedStateHandle,
        private val getHomeTabStateUseCase: GetHomeTabStateUseCase,
        private val getExploreTabStateUseCase: GetExploreTabStateUseCase,
        private val getRidesTabStateUseCase: GetRidesTabStateUseCase,
        private val getCommunityTabStateUseCase: GetCommunityTabStateUseCase,
        private val getProfileTabStateUseCase: GetProfileTabStateUseCase,
    ) : BottomNavViewModel, ViewModel() {
        val mBottomNavBottomNavUiState =
            MutableStateFlow<BottomNavUiState>(BottomNavUiState.Loading)

        override val bottomNavUiState = mBottomNavBottomNavUiState

        override fun handleAction(action: UiAction) {
            viewModelScope.launch {
                when (action) {
                    is UiAction.OpenTab -> {
                        launchTab(action.tab)
                    }
                }
            }
        }

        init {
            launchTab(resolveInitialActiveTab())
        }

        private fun resolveInitialActiveTab(): TabType {
            return when (savedStateHandle.get<String?>(Constants.NAVIGATION_SUB_ROUTE)) {
                Constants.HandledSubRoutes.HOME -> TabType.HOME
                Constants.HandledSubRoutes.EXPLORE -> TabType.EXPLORE
                Constants.HandledSubRoutes.RIDES -> TabType.RIDES
                Constants.HandledSubRoutes.COMMUNITY -> TabType.COMMUNITY
                Constants.HandledSubRoutes.PROFILE -> TabType.MY_PROFILE
                else -> TabType.HOME
            }
        }

        private fun launchTab(openTab: TabType) = viewModelScope.launch(Dispatchers.Default) {
            val bottomNavUiState = when (openTab) {
                TabType.HOME -> {
                    getHomeTabStateUseCase.getOrFetch()
                }

                TabType.EXPLORE -> {
                    getExploreTabStateUseCase.getOrFetch()
                }

                TabType.RIDES -> {
                    getRidesTabStateUseCase.getOrFetch()
                }

                TabType.COMMUNITY -> {
                    getCommunityTabStateUseCase.getOrFetch()
                }

                TabType.MY_PROFILE -> {
                    getProfileTabStateUseCase.getOrFetch()
                }
            }
            mBottomNavBottomNavUiState.emit(bottomNavUiState)
        }
    }
}