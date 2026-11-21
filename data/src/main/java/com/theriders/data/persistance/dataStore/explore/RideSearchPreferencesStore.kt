package com.theriders.data.persistance.dataStore.explore

import android.content.Context
import androidx.core.content.edit
import com.theriders.domain.explore.model.DistanceFilter
import com.theriders.domain.explore.model.DurationFilter
import com.theriders.domain.explore.model.NearFilter
import com.theriders.domain.explore.model.RideModeFilter
import com.theriders.domain.explore.model.RideSearchFilters
import com.theriders.domain.explore.model.WhenFilter
import com.theriders.domain.explore.repository.RideSearchPreferencesRepository
import com.theriders.domain.explore.repository.RideSearchPreferencesRepository.Companion.MAX_RECENT_SEARCHES
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.ride.RideDifficulty
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Explore routes memory in SharedPreferences: the last filters and recent search texts. Per device (like the
 * notification prompt flag): nothing here is private to an account beyond what the user typed.
 */
@Singleton
class RideSearchPreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : RideSearchPreferencesRepository {

    private val prefs get() = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val recent = MutableStateFlow<List<String>?>(null)

    override suspend fun loadFilters(): RideSearchFilters? = withContext(Dispatchers.IO) {
        val p = prefs
        if (!p.getBoolean(KEY_SAVED, false)) return@withContext null
        RideSearchFilters(
            mode = enumOr(p.getString(KEY_MODE, null), RideModeFilter.ALL),
            near = when (p.getString(KEY_NEAR_KIND, null)) {
                NEAR_AROUND -> {
                    val lat = p.getString(KEY_NEAR_LAT, null)?.toDoubleOrNull()
                    val lng = p.getString(KEY_NEAR_LNG, null)?.toDoubleOrNull()
                    if (lat == null || lng == null) NearFilter.Anywhere
                    else NearFilter.Around(
                        label = p.getString(KEY_NEAR_LABEL, null).orEmpty(),
                        point = GeoPoint(lat, lng),
                        radiusKm = p.getInt(KEY_NEAR_RADIUS, NearFilter.DEFAULT_RADIUS_KM),
                        isMyLocation = p.getBoolean(KEY_NEAR_ME, false),
                    )
                }

                else -> NearFilter.Anywhere
            },
            whenFilter = when (p.getString(KEY_WHEN, null)) {
                WHEN_TODAY -> WhenFilter.Today
                WHEN_WEEKEND -> WhenFilter.ThisWeekend
                WHEN_NEXT_7 -> WhenFilter.Next7Days
                WHEN_BETWEEN -> {
                    val first = p.getLong(KEY_WHEN_FIRST, Long.MIN_VALUE)
                    val last = p.getLong(KEY_WHEN_LAST, Long.MIN_VALUE)
                    // Picked dates that are already over are not worth restoring.
                    if (first == Long.MIN_VALUE || last == Long.MIN_VALUE || LocalDate.ofEpochDay(
                            last
                        ).isBefore(LocalDate.now())
                    ) {
                        WhenFilter.AnyTime
                    } else WhenFilter.Between(
                        LocalDate.ofEpochDay(first),
                        LocalDate.ofEpochDay(last)
                    )
                }

                else -> WhenFilter.AnyTime
            },
            distance = enumOr(p.getString(KEY_DISTANCE, null), DistanceFilter.ANY),
            duration = enumOr(p.getString(KEY_DURATION, null), DurationFilter.ANY),
            difficulties = p.getString(KEY_DIFFICULTIES, null).orEmpty().split(',')
                .mapNotNull { name -> RideDifficulty.entries.firstOrNull { it.name == name } }
                .toSet(),
            hasSpotsOnly = p.getBoolean(KEY_HAS_SPOTS, false),
        )
    }

    override suspend fun saveFilters(filters: RideSearchFilters) {
        withContext(Dispatchers.IO) {
            prefs.edit {
                putBoolean(KEY_SAVED, true)
                putString(KEY_MODE, filters.mode.name)
                when (val near = filters.near) {
                    NearFilter.Anywhere -> putString(KEY_NEAR_KIND, NEAR_ANYWHERE)
                    is NearFilter.Around -> {
                        putString(KEY_NEAR_KIND, NEAR_AROUND)
                        putString(KEY_NEAR_LABEL, near.label)
                        putString(KEY_NEAR_LAT, near.point.lat.toString())
                        putString(KEY_NEAR_LNG, near.point.lng.toString())
                        putInt(KEY_NEAR_RADIUS, near.radiusKm)
                        putBoolean(KEY_NEAR_ME, near.isMyLocation)
                    }
                }
                when (val whenFilter = filters.whenFilter) {
                    WhenFilter.AnyTime -> putString(KEY_WHEN, WHEN_ANY)
                    WhenFilter.Today -> putString(KEY_WHEN, WHEN_TODAY)
                    WhenFilter.ThisWeekend -> putString(KEY_WHEN, WHEN_WEEKEND)
                    WhenFilter.Next7Days -> putString(KEY_WHEN, WHEN_NEXT_7)
                    is WhenFilter.Between -> {
                        putString(KEY_WHEN, WHEN_BETWEEN)
                        putLong(KEY_WHEN_FIRST, whenFilter.first.toEpochDay())
                        putLong(KEY_WHEN_LAST, whenFilter.last.toEpochDay())
                    }
                }
                putString(KEY_DISTANCE, filters.distance.name)
                putString(KEY_DURATION, filters.duration.name)
                putString(KEY_DIFFICULTIES, filters.difficulties.joinToString(",") { it.name })
                putBoolean(KEY_HAS_SPOTS, filters.hasSpotsOnly)
            }
        }
    }

    override fun observeRecentSearches(): Flow<List<String>> = recent
        .onStart {
            if (recent.value == null) recent.value = withContext(Dispatchers.IO) { readRecent() }
        }
        .filterNotNull()

    override suspend fun addRecentSearch(text: String) {
        withContext(Dispatchers.IO) {
            val current = recent.value ?: readRecent()
            val updated = (listOf(text) + current.filterNot { it.equals(text, ignoreCase = true) })
                .take(MAX_RECENT_SEARCHES)
            prefs.edit { putString(KEY_RECENT, updated.joinToString(RECENT_SEPARATOR)) }
            recent.value = updated
        }
    }

    override suspend fun clearRecentSearches() {
        withContext(Dispatchers.IO) {
            prefs.edit { remove(KEY_RECENT) }
            recent.value = emptyList()
        }
    }

    private fun readRecent(): List<String> =
        prefs.getString(KEY_RECENT, null).orEmpty().split(RECENT_SEPARATOR)
            .filter { it.isNotBlank() }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: fallback

    private companion object {
        const val FILE_NAME = "explore_routes"
        const val KEY_SAVED = "saved"
        const val KEY_MODE = "mode"
        const val KEY_NEAR_KIND = "near_kind"
        const val KEY_NEAR_LABEL = "near_label"
        const val KEY_NEAR_LAT = "near_lat"
        const val KEY_NEAR_LNG = "near_lng"
        const val KEY_NEAR_RADIUS = "near_radius_km"
        const val KEY_NEAR_ME = "near_me"
        const val KEY_WHEN = "when"
        const val KEY_WHEN_FIRST = "when_first_day"
        const val KEY_WHEN_LAST = "when_last_day"
        const val KEY_DISTANCE = "distance"
        const val KEY_DURATION = "duration"
        const val KEY_DIFFICULTIES = "difficulties"
        const val KEY_HAS_SPOTS = "has_spots"
        const val KEY_RECENT = "recent_searches"
        const val NEAR_ANYWHERE = "anywhere"
        const val NEAR_AROUND = "around"
        const val WHEN_ANY = "any"
        const val WHEN_TODAY = "today"
        const val WHEN_WEEKEND = "weekend"
        const val WHEN_NEXT_7 = "next7"
        const val WHEN_BETWEEN = "between"

        /** Unit separator: can't be typed into the search field. */
        const val RECENT_SEPARATOR = "\u001F"
    }
}
