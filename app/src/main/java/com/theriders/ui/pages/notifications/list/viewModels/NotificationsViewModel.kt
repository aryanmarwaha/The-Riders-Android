package com.theriders.ui.pages.notifications.list.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.session.SessionState
import com.theriders.domain.notifications.usecase.GetNotificationsPageUseCase
import com.theriders.domain.notifications.usecase.MarkAllNotificationsReadUseCase
import com.theriders.domain.notifications.usecase.MarkNotificationReadUseCase
import com.theriders.domain.notifications.usecase.RefreshNotificationSummaryUseCase
import com.theriders.domain.usecase.session.ObserveSessionStateUseCase
import com.theriders.ui.pages.notifications.list.contract.NotificationsAction
import com.theriders.ui.pages.notifications.list.contract.NotificationsCommand
import com.theriders.ui.pages.notifications.list.contract.NotificationsEffect
import com.theriders.ui.pages.notifications.list.contract.NotificationsIntent
import com.theriders.ui.pages.notifications.list.contract.NotificationsResult
import com.theriders.ui.pages.notifications.list.contract.NotificationsState
import com.theriders.ui.pages.notifications.list.reducer.NotificationsReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface NotificationsViewModel {
    val uiState: StateFlow<NotificationsState>
    val effects: Flow<NotificationsEffect>
    fun handleIntent(intent: NotificationsIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: NotificationsReducer,
        private val observeSession: ObserveSessionStateUseCase,
        private val getPage: GetNotificationsPageUseCase,
        private val markRead: MarkNotificationReadUseCase,
        private val markAllRead: MarkAllNotificationsReadUseCase,
        private val refreshSummary: RefreshNotificationSummaryUseCase,
    ) : ViewModel(), NotificationsViewModel {

        private val state = MutableStateFlow(NotificationsState())
        override val uiState: StateFlow<NotificationsState> = state.asStateFlow()

        private val effectChannel = Channel<NotificationsEffect>(Channel.BUFFERED)
        override val effects: Flow<NotificationsEffect> = effectChannel.receiveAsFlow()

        init {
            // Logging in from the guest state comes back here: the feed loads for the new member.
            viewModelScope.launch {
                observeSession().map { it !is SessionState.LoggedIn }.distinctUntilChanged()
                    .collect { dispatch(NotificationsResult.SessionChanged(it)) }
            }
        }

        override fun handleIntent(intent: NotificationsIntent) = dispatch(intent)

        private fun dispatch(action: NotificationsAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: NotificationsCommand) {
            when (command) {
                is NotificationsCommand.LoadPage -> viewModelScope.launch {
                    when (val result = getPage(command.cursor)) {
                        is DomainResult.Success -> dispatch(
                            NotificationsResult.PageLoaded(
                                command.generation,
                                result.data.items,
                                result.data.nextCursor,
                                append = command.cursor != null,
                            )
                        )

                        is DomainResult.Failure -> dispatch(
                            NotificationsResult.PageFailed(
                                command.generation,
                                result.error
                            )
                        )
                    }
                }

                // Best effort: the row already looks read; the next load shows the server's truth.
                is NotificationsCommand.MarkRead -> viewModelScope.launch { markRead(command.notificationId) }

                is NotificationsCommand.MarkAllRead -> viewModelScope.launch {
                    (markAllRead() as? DomainResult.Failure)?.let {
                        dispatch(NotificationsResult.MarkAllFailed(command.previous, it.error))
                    }
                }
            }
        }

        override fun onCleared() {
            // Leaving the screen: make the bell catch up with what was read here.
            refreshSummary()
            effectChannel.close()
            super.onCleared()
        }
    }
}
