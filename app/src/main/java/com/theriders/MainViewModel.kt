package com.theriders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.usecase.session.ObserveSessionStateUseCase
import com.theriders.graph.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Decides the NavHost start destination once, while the splash screen is still showing. */
@HiltViewModel
class MainViewModel @Inject constructor(
    observeSessionState: ObserveSessionStateUseCase,
) : ViewModel() {

    private val mutableStartDestination = MutableStateFlow<Routes?>(null)

    /** null until the persisted session has been read. */
    val startDestination: StateFlow<Routes?> = mutableStartDestination.asStateFlow()

    init {
        viewModelScope.launch {
            mutableStartDestination.value = when (observeSessionState().first()) {
                is SessionState.LoggedIn, SessionState.Guest -> Routes.BottomNav

                SessionState.LoggedOut -> Routes.Login
            }
        }
    }
}
