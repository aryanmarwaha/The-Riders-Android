package com.theriders.domain.usecase.home

import com.theriders.domain.model.home.GreetingPeriod
import java.time.LocalTime
import javax.inject.Inject

/** Morning 05:00–11:59, afternoon 12:00–16:59, evening otherwise (device local time). */
class GetGreetingPeriodUseCase @Inject constructor() {
    operator fun invoke(now: LocalTime = LocalTime.now()): GreetingPeriod = when (now.hour) {
        in 5..11 -> GreetingPeriod.MORNING
        in 12..16 -> GreetingPeriod.AFTERNOON
        else -> GreetingPeriod.EVENING
    }
}
