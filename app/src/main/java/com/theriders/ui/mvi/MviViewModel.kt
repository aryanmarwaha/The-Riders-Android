package com.theriders.ui.mvi

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Unidirectional loop:
 * `dispatch(action)` → [Reducer] → new state + effects + commands → [execute] → result action → `dispatch(...)`.
 *
 * Call [dispatch] from the main thread only (Compose callbacks and viewModelScope both are),
 * which keeps reductions strictly sequential without locks.
 */
abstract class MviViewModel<S, A, C, E>(
    initialState: S,
    private val reducer: Reducer<S, A, C, E>,
) : ViewModel() {

    private val mutableState = MutableStateFlow(initialState)
    protected val state: StateFlow<S> = mutableState.asStateFlow()

    private val effectChannel = Channel<E>(Channel.BUFFERED)
    protected val effectFlow: Flow<E> = effectChannel.receiveAsFlow()

    protected fun dispatch(action: A) {
        val reduction = reducer.reduce(mutableState.value, action)
        mutableState.value = reduction.state
        reduction.effects.forEach { effectChannel.trySend(it) }
        reduction.commands.forEach(::execute)
    }

    /** Run a side effect. Report its outcome by calling [dispatch] with a result action. */
    protected abstract fun execute(command: C)

    override fun onCleared() {
        effectChannel.close()
        super.onCleared()
    }
}
