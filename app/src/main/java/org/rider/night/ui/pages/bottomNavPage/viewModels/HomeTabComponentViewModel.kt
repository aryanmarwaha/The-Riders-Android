package org.rider.night.ui.pages.bottomNavPage.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rider.night.R
import org.rider.night.ui.component.common.cards.GreetingHeaderState
import org.rider.night.ui.pages.bottomNavPage.component.HomeTabUiSate
import javax.inject.Inject

interface HomeTabComponentViewModel {
    val homeTabUiState: StateFlow<HomeTabUiSate>
    fun handleAction(action: UiAction)

    sealed interface UiAction {
        data object ReloadPage : UiAction
    }

    @HiltViewModel
    class Impl @Inject constructor(
        private val savedStateHandle: SavedStateHandle,
    ) : HomeTabComponentViewModel, ViewModel() {
        val mHomeTabUiState =
            MutableStateFlow<HomeTabUiSate>(HomeTabUiSate.Loading)

        override val homeTabUiState = mHomeTabUiState

        init {
            handleAction(UiAction.ReloadPage)
        }

        override fun handleAction(action: UiAction) {
            viewModelScope.launch(Dispatchers.Default) {
                when (action) {
                    UiAction.ReloadPage -> {
                        reloadPage()
                    }
                }
            }
        }

        private suspend fun reloadPage() = withContext(Dispatchers.IO) {
            delay(1_000L)
            mHomeTabUiState.emit(
                HomeTabUiSate.Success(
                    greetingHeader = GreetingHeaderState.Loading
                )
            )
            delay(1_000L)
            mHomeTabUiState.emit(
                HomeTabUiSate.Success(
                    greetingHeader = GreetingHeaderState.Success(
                        firstName = "Aryan",
                        nameInitials = "AM",
                        greetingResId = R.string.good_evening_x,
                        profileImg = null,
                        fallbackProfileResId = R.drawable.ic_launcher_background

                    )
                )
            )
        }
    }
}