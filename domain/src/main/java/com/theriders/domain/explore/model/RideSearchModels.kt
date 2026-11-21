package com.theriders.domain.explore.model

import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.VehicleType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Mode chips on Explore routes. */
enum class RideModeFilter { ALL, MOTORCYCLE, BICYCLE }

/** "Starts near" filter. */
sealed interface NearFilter {
    data object Anywhere : NearFilter

    /**
     * Rides starting within [radiusKm] of [point].
     * @param label shown on the chip ("Bengaluru", "Near me").
     * @param isMyLocation picked through "Near me" (the device location).
     */
    data class Around(
        val label: String,
        val point: GeoPoint,
        val radiusKm: Int = DEFAULT_RADIUS_KM,
        val isMyLocation: Boolean = false,
    ) : NearFilter

    companion object {
        const val DEFAULT_RADIUS_KM = 50
        val RADII_KM = listOf(10, 25, 50, 100)
    }
}

/** "When" filter; ranges are in the device's time zone. */
sealed interface WhenFilter {
    data object AnyTime : WhenFilter
    data object Today : WhenFilter

    /** Saturday and Sunday (the current ones while it is the weekend). */
    data object ThisWeekend : WhenFilter
    data object Next7Days : WhenFilter

    /** Picked dates, both included. */
    data class Between(val first: LocalDate, val last: LocalDate) : WhenFilter
}

/** Route distance presets (km, inclusive; null = open end). */
enum class DistanceFilter(val minKm: Int?, val maxKm: Int?) {
    ANY(null, null),
    UNDER_50(null, 50),
    FROM_50_TO_150(50, 150),
    FROM_150_TO_300(150, 300),
    OVER_300(300, null),
}

/** Duration presets (minutes, inclusive; null = open end). */
enum class DurationFilter(val minMinutes: Int?, val maxMinutes: Int?) {
    ANY(null, null),
    UNDER_2H(null, 120),
    FROM_2_TO_5H(120, 300),
    FULL_DAY(300, 720),
    MULTI_DAY(720, null),
}

/** Everything on the Explore routes filter sheet plus the mode chips. Remembered on the device. */
data class RideSearchFilters(
    val mode: RideModeFilter = RideModeFilter.ALL,
    val near: NearFilter = NearFilter.Anywhere,
    val whenFilter: WhenFilter = WhenFilter.AnyTime,
    val distance: DistanceFilter = DistanceFilter.ANY,
    val duration: DurationFilter = DurationFilter.ANY,
    val difficulties: Set<RideDifficulty> = emptySet(),
    val hasSpotsOnly: Boolean = false,
) {
    /** Sheet filters that are on (mode chips not counted): the badge on the filters button. */
    val activeCount: Int
        get() = listOf(
            near != NearFilter.Anywhere,
            whenFilter != WhenFilter.AnyTime,
            distance != DistanceFilter.ANY,
            duration != DurationFilter.ANY,
            difficulties.isNotEmpty(),
            hasSpotsOnly,
        ).count { it }

    /** Same as now but with the sheet cleared (the mode chips are kept). */
    fun resetSheet(): RideSearchFilters = RideSearchFilters(mode = mode)
}

/** What gets sent to the backend (`GET /rides`, `GET /rides/count`). Null = not filtered. */
data class RideSearchParams(
    val text: String?,
    val near: GeoPoint?,
    val radiusKm: Int?,
    val from: Instant?,
    val to: Instant?,
    val vehicleType: VehicleType?,
    val minKm: Int?,
    val maxKm: Int?,
    val minDurationMinutes: Int?,
    val maxDurationMinutes: Int?,
    val difficulties: Set<RideDifficulty>,
    val hasSpotsOnly: Boolean,
)

/** "Show N rides": [count] stops at the server's cap; [capped] means "N+". */
data class RideCount(val count: Int, val capped: Boolean)

/** Turns the chips / presets into backend parameters. The one place where "This weekend" etc. become dates. */
fun RideSearchFilters.toParams(text: String, now: Instant, zone: ZoneId): RideSearchParams {
    val (from, to) = whenFilter.range(now, zone)
    val around = near as? NearFilter.Around
    return RideSearchParams(
        text = text.trim().takeIf { it.isNotEmpty() }?.take(MAX_QUERY_LENGTH),
        near = around?.point,
        radiusKm = around?.radiusKm,
        from = from,
        to = to,
        vehicleType = when (mode) {
            RideModeFilter.ALL -> null
            RideModeFilter.MOTORCYCLE -> VehicleType.MOTORCYCLE
            RideModeFilter.BICYCLE -> VehicleType.BICYCLE
        },
        minKm = distance.minKm,
        maxKm = distance.maxKm,
        minDurationMinutes = duration.minMinutes,
        maxDurationMinutes = duration.maxMinutes,
        difficulties = difficulties,
        hasSpotsOnly = hasSpotsOnly,
    )
}

/** Longest search text the backend accepts. */
const val MAX_QUERY_LENGTH = 100

/** [from, to) for a when-filter; null = open. `from` is never before [now] (passed rides are hidden anyway). */
internal fun WhenFilter.range(now: Instant, zone: ZoneId): Pair<Instant?, Instant?> {
    val today = now.atZone(zone).toLocalDate()
    fun startOf(day: LocalDate): Instant = day.atStartOfDay(zone).toInstant()
    fun notBeforeNow(instant: Instant): Instant = if (instant.isBefore(now)) now else instant
    return when (this) {
        WhenFilter.AnyTime -> null to null
        WhenFilter.Today -> now to startOf(today.plusDays(1))
        WhenFilter.Next7Days -> now to startOf(today.plusDays(7))
        WhenFilter.ThisWeekend -> {
            val saturday = when (today.dayOfWeek) {
                DayOfWeek.SATURDAY -> today
                DayOfWeek.SUNDAY -> today.minusDays(1)
                else -> today.with(TemporalAdjusters.next(DayOfWeek.SATURDAY))
            }
            notBeforeNow(startOf(saturday)) to startOf(saturday.plusDays(2))
        }

        is WhenFilter.Between -> {
            val firstDay = minOf(first, last)
            val lastDay = maxOf(first, last)
            notBeforeNow(startOf(firstDay)) to startOf(lastDay.plusDays(1))
        }
    }
}
