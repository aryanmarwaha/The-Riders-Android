package com.theriders.ui.pages.profile.myRides.reducer

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.profile.model.MyRidesRole
import com.theriders.domain.profile.model.MyRidesTab
import com.theriders.ui.mvi.Reducer
import com.theriders.ui.mvi.Reduction
import com.theriders.ui.pages.profile.myRides.contract.MyRidesAction
import com.theriders.ui.pages.profile.myRides.contract.MyRidesCommand
import com.theriders.ui.pages.profile.myRides.contract.MyRidesEffect
import com.theriders.ui.pages.profile.myRides.contract.MyRidesIntent
import com.theriders.ui.pages.profile.myRides.contract.MyRidesResult
import com.theriders.ui.pages.profile.myRides.contract.MyRidesState
import javax.inject.Inject

private typealias RidesReduction = Reduction<MyRidesState, MyRidesCommand, MyRidesEffect>

/** One page request at a time; switching tab or role restarts from the first page (new generation). */
class MyRidesReducer @Inject constructor() :
    Reducer<MyRidesState, MyRidesAction, MyRidesCommand, MyRidesEffect> {

    override fun reduce(state: MyRidesState, action: MyRidesAction): RidesReduction =
        when (action) {
            is MyRidesIntent.Opened -> restart(
                state.copy(viewerId = action.viewerId),
                action.tab,
                state.role
            )

            is MyRidesIntent.TabSelected -> if (action.tab == state.tab) RidesReduction(state) else restart(
                state,
                action.tab,
                state.role
            )

            is MyRidesIntent.RoleSelected -> if (action.role == state.role) RidesReduction(state) else restart(
                state,
                state.tab,
                action.role
            )

            MyRidesIntent.LoadMore -> {
                val cursor = state.nextCursor
                if (state.rides == null || cursor == null || state.isLoadingMore || state.error != null) RidesReduction(
                    state
                )
                else RidesReduction(
                    state.copy(isLoadingMore = true),
                    commands = listOf(
                        MyRidesCommand.LoadPage(
                            state.generation,
                            state.tab,
                            state.role,
                            cursor
                        )
                    ),
                )
            }

            MyRidesIntent.Retry ->
                if (state.rides == null) restart(state, state.tab, state.role)
                else reduce(state.copy(error = null), MyRidesIntent.LoadMore)

            is MyRidesIntent.RideClicked -> RidesReduction(
                state,
                effects = listOf(MyRidesEffect.OpenRide(action.rideId))
            )

            MyRidesIntent.BackClicked -> RidesReduction(
                state,
                effects = listOf(MyRidesEffect.Close)
            )

            is MyRidesResult.PageLoaded ->
                if (action.generation != state.generation) RidesReduction(state)
                else {
                    val rides = if (action.append) {
                        val shown = state.rides.orEmpty().mapTo(HashSet()) { it.id }
                        state.rides.orEmpty() + action.rides.filter { shown.add(it.id) }
                    } else action.rides
                    RidesReduction(
                        state.copy(
                            rides = rides,
                            nextCursor = action.nextCursor,
                            isLoadingMore = false,
                            error = null
                        )
                    )
                }

            is MyRidesResult.PageFailed ->
                if (action.generation != state.generation) RidesReduction(state)
                else RidesReduction(
                    state.copy(isLoadingMore = false, error = action.error),
                    effects = when (action.error) {
                        RemoteError.SessionExpired, RemoteError.LoginRequired -> listOf(
                            MyRidesEffect.OpenLogin
                        )

                        else -> if (state.rides != null) listOf(MyRidesEffect.ShowError(action.error)) else emptyList()
                    },
                )
        }

    private fun restart(state: MyRidesState, tab: MyRidesTab, role: MyRidesRole): RidesReduction {
        val generation = state.generation + 1
        return RidesReduction(
            state.copy(
                tab = tab,
                role = role,
                rides = null,
                nextCursor = null,
                isLoadingMore = false,
                error = null,
                generation = generation
            ),
            commands = listOf(MyRidesCommand.LoadPage(generation, tab, role, cursor = null)),
        )
    }
}
