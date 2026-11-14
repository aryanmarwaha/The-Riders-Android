package com.theriders.ui.mvi

/**
 * Pure state machine: `(State, Action) -> Reduction`.
 *
 * - [S] immutable UI state
 * - [A] everything that can happen: user intents and results of side effects
 * - [C] commands — side effects the ViewModel must run (network, timers, storage); their outcome comes back as an [A]
 * - [E] one-shot UI effects (navigation, snackbars) that must not live in state
 *
 * Reducers must not touch coroutines, Android or I/O, so they are fully unit-testable.
 *
 * There is no shared base ViewModel: each screen's ViewModel owns its StateFlow, effect Channel and
 * `dispatch` (reduce → state → effects → commands) and runs commands in its own `execute`.
 */
fun interface Reducer<S, A, C, E> {
    fun reduce(state: S, action: A): Reduction<S, C, E>
}

data class Reduction<out S, out C, out E>(
    val state: S,
    val commands: List<C> = emptyList(),
    val effects: List<E> = emptyList(),
)
