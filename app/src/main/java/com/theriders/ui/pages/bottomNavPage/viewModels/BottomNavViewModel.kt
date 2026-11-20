package com.theriders.ui.pages.bottomNavPage.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import com.theriders.domain.notifications.model.BadgeTarget
import com.theriders.domain.notifications.model.NotificationSummary
import com.theriders.domain.notifications.usecase.ClearTabBadgeUseCase
import com.theriders.domain.notifications.usecase.ObserveNotificationSummaryUseCase
import kotlinx.coroutines.launch
import com.theriders.ui.pages.bottomNavPage.BottomNavUiState
import com.theriders.ui.pages.bottomNavPage.TabType
import com.theriders.ui.pages.bottomNavPage.usecase.GetCommunityTabStateUseCase
import com.theriders.ui.pages.bottomNavPage.usecase.GetExploreTabStateUseCase
import com.theriders.ui.pages.bottomNavPage.usecase.GetHomeTabStateUseCase
import com.theriders.ui.pages.bottomNavPage.usecase.GetProfileTabStateUseCase
import com.theriders.ui.pages.bottomNavPage.usecase.GetRidesTabStateUseCase
import com.theriders.ui.pages.bottomNavPage.utils.Constants
import javax.inject.Inject

interface BottomNavViewModel {
    val bottomNavUiState: StateFlow<BottomNavUiState>

    /** Bell + tab dots (dots only, never counts). */
    val notificationSummary: StateFlow<NotificationSummary>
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
        observeNotificationSummary: ObserveNotificationSummaryUseCase,
        private val clearTabBadge: ClearTabBadgeUseCase,
    ) : BottomNavViewModel, ViewModel() {
        val mBottomNavBottomNavUiState =
            MutableStateFlow<BottomNavUiState>(BottomNavUiState.Loading)

        override val bottomNavUiState = mBottomNavBottomNavUiState

        override val notificationSummary: StateFlow<NotificationSummary> =
            observeNotificationSummary()
                .stateIn(viewModelScope, SharingStarted.Eagerly, NotificationSummary.EMPTY)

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
            // A dot on the tab the rider is already looking at is cleared right away.
            viewModelScope.launch {
                combine(mBottomNavBottomNavUiState, notificationSummary) { ui, summary ->
                    (ui as? BottomNavUiState.Success)?.activeTabType?.badgeTarget()
                        ?.takeIf(summary::hasDot)
                }.collect { target -> if (target != null) clearTabBadge(target) }
            }
        }

        private fun resolveInitialActiveTab(): TabType {
            return when (savedStateHandle.get<String?>(Constants.NAVIGATION_SUB_ROUTE)) {
                Constants.HandledSubRoutes.HOME -> TabType.HOME
                Constants.HandledSubRoutes.EXPLORE -> TabType.EXPLORE
                Constants.HandledSubRoutes.RIDES -> TabType.RIDES
                Constants.HandledSubRoutes.COMMUNITY -> TabType.COMMUNITY
                Constants.HandledSubRoutes.PROFILE -> TabType.MY_PROFILE
                // The rides feed is the app's landing tab.
                else -> TabType.RIDES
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

        private fun TabType.badgeTarget(): BadgeTarget = when (this) {
            TabType.HOME -> BadgeTarget.HOME
            TabType.EXPLORE -> BadgeTarget.EXPLORE
            TabType.RIDES -> BadgeTarget.RIDES
            TabType.COMMUNITY -> BadgeTarget.CHAT
            TabType.MY_PROFILE -> BadgeTarget.PROFILE
        }
    }
}