package org.rider.night.ui.pages.bottomNavPage.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.rider.night.ui.pages.bottomNavPage.component.HomeTabUiSate
import javax.inject.Inject

interface HomeTabComponentViewModel {
    val homeTabUiState: StateFlow<HomeTabUiSate>
    fun handleAction(action: UiAction)

    sealed interface UiAction {
    }

    @HiltViewModel
    class Impl @Inject constructor(
        private val savedStateHandle: SavedStateHandle,
    ) : HomeTabComponentViewModel, ViewModel() {
        val mHomeTabUiState =
            MutableStateFlow<HomeTabUiSate>(HomeTabUiSate.Loading)

        override val homeTabUiState = mHomeTabUiState

        override fun handleAction(action: UiAction) {
            viewModelScope.launch {
                when (action) {
                    else -> {}
                }
            }
        }
    }
}