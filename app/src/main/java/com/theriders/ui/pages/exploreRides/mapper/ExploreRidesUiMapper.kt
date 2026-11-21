package com.theriders.ui.pages.exploreRides.mapper

import android.content.res.Resources
import com.theriders.R
import com.theriders.domain.explore.model.DistanceFilter
import com.theriders.domain.explore.model.DurationFilter
import com.theriders.domain.explore.model.NearFilter
import com.theriders.domain.explore.model.RideModeFilter
import com.theriders.domain.explore.model.RideSearchFilters
import com.theriders.domain.explore.model.WhenFilter
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.domain.model.ride.VehicleType
import com.theriders.ui.pages.exploreRides.contract.FilterSection
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A filter chip on the main screen: [active] chips are filled and show their value. */
data class FilterChipUi(val section: FilterSection, val label: String, val active: Boolean)

/** Labels for Explore routes' chips and sheet options. Pure functions of resources + locale. */
object ExploreRidesUiMapper {

    fun chips(
        filters: RideSearchFilters,
        resources: Resources,
        locale: Locale
    ): List<FilterChipUi> = listOf(
        FilterChipUi(
            FilterSection.NEAR,
            nearLabel(filters.near, resources),
            filters.near != NearFilter.Anywhere
        ),
        FilterChipUi(
            FilterSection.WHEN,
            if (filters.whenFilter == WhenFilter.AnyTime) resources.getString(R.string.explore_chip_when)
            else whenLabel(filters.whenFilter, resources, locale),
            filters.whenFilter != WhenFilter.AnyTime,
        ),
        FilterChipUi(
            FilterSection.DISTANCE,
            if (filters.distance == DistanceFilter.ANY) resources.getString(R.string.explore_chip_distance)
            else resources.getString(distanceLabel(filters.distance)),
            filters.distance != DistanceFilter.ANY,
        ),
        FilterChipUi(
            FilterSection.DURATION,
            if (filters.duration == DurationFilter.ANY) resources.getString(R.string.explore_chip_duration)
            else resources.getString(durationLabel(filters.duration)),
            filters.duration != DurationFilter.ANY,
        ),
        FilterChipUi(
            FilterSection.DIFFICULTY,
            if (filters.difficulties.isEmpty()) resources.getString(R.string.explore_chip_difficulty)
            else RideDifficulty.entries.filter { it in filters.difficulties }
                .joinToString(", ") { resources.getString(difficultyLabel(it)) },
            filters.difficulties.isNotEmpty(),
        ),
    )

    fun nearLabel(near: NearFilter, resources: Resources): String = when (near) {
        NearFilter.Anywhere -> resources.getString(R.string.explore_chip_near)
        is NearFilter.Around ->
            if (near.isMyLocation || near.label.isBlank()) resources.getString(
                R.string.explore_chip_near_me,
                near.radiusKm
            )
            else resources.getString(R.string.explore_chip_near_place, near.label, near.radiusKm)
    }

    fun whenLabel(whenFilter: WhenFilter, resources: Resources, locale: Locale): String =
        when (whenFilter) {
            WhenFilter.AnyTime -> resources.getString(R.string.explore_when_any)
            WhenFilter.Today -> resources.getString(R.string.explore_when_today)
            WhenFilter.ThisWeekend -> resources.getString(R.string.explore_when_weekend)
            WhenFilter.Next7Days -> resources.getString(R.string.explore_when_next7)
            is WhenFilter.Between -> {
                val format = DateTimeFormatter.ofPattern("MMM d", locale)
                if (whenFilter.first == whenFilter.last) format.format(whenFilter.first)
                else resources.getString(
                    R.string.explore_when_range,
                    format.format(whenFilter.first),
                    format.format(whenFilter.last)
                )
            }
        }

    fun modeLabel(mode: RideModeFilter): Int = when (mode) {
        RideModeFilter.ALL -> R.string.explore_mode_all
        RideModeFilter.MOTORCYCLE -> R.string.explore_mode_motorcycle
        RideModeFilter.BICYCLE -> R.string.explore_mode_bicycle
    }

    fun vehicleLabel(type: VehicleType): Int? = when (type) {
        VehicleType.MOTORCYCLE -> R.string.explore_mode_motorcycle
        VehicleType.BICYCLE -> R.string.explore_mode_bicycle
        VehicleType.UNKNOWN -> null
    }

    fun distanceLabel(distance: DistanceFilter): Int = when (distance) {
        DistanceFilter.ANY -> R.string.explore_distance_any
        DistanceFilter.UNDER_50 -> R.string.explore_distance_under_50
        DistanceFilter.FROM_50_TO_150 -> R.string.explore_distance_50_150
        DistanceFilter.FROM_150_TO_300 -> R.string.explore_distance_150_300
        DistanceFilter.OVER_300 -> R.string.explore_distance_300_plus
    }

    fun durationLabel(duration: DurationFilter): Int = when (duration) {
        DurationFilter.ANY -> R.string.explore_duration_any
        DurationFilter.UNDER_2H -> R.string.explore_duration_under_2h
        DurationFilter.FROM_2_TO_5H -> R.string.explore_duration_2_5h
        DurationFilter.FULL_DAY -> R.string.explore_duration_full_day
        DurationFilter.MULTI_DAY -> R.string.explore_duration_multi_day
    }

    fun difficultyLabel(difficulty: RideDifficulty): Int = when (difficulty) {
        RideDifficulty.EASY -> R.string.explore_difficulty_easy
        RideDifficulty.MODERATE -> R.string.explore_difficulty_moderate
        RideDifficulty.HARD -> R.string.explore_difficulty_hard
    }
}
