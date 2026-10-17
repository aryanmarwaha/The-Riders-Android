package org.rider.night.ui.pages.bottomNavPage.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.rider.night.ui.pages.bottomNavPage.entities.UiAction
import org.rider.night.ui.pages.bottomNavPage.entities.UiState
import javax.inject.Inject

interface BottomNavViewModel {
    val uiState: StateFlow<UiState>
    fun handleAction(action: UiAction)

    @HiltViewModel
    class Impl @Inject constructor() : BottomNavViewModel, ViewModel() {
        val mUiState = MutableStateFlow<UiState>(UiState.WholePageShimmer)
        override val uiState = mUiState

        override fun handleAction(action: UiAction) {
            viewModelScope.launch {
                TODO("Not yet implemented")
            }
        }

        init {
            initializeViewModel()
        }

        private fun initializeViewModel() = viewModelScope.launch(Dispatchers.Default) {
            delay(2_000)
            mUiState.emit(UiState.Loading)
        }
    }
}