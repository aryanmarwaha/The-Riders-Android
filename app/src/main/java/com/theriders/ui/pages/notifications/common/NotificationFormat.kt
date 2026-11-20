package com.theriders.ui.pages.notifications.common

import android.content.res.Resources
import com.theriders.R
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.notifications.model.AppNotification
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Wording of the Notifications screen. Pure functions over [Resources]. */
object NotificationFormat {

    /** "now", "5m", "2h" today; "Yesterday"; "Mon" this week; "Nov 12" this year; "Nov 12, 2025". */
    fun time(
        at: Instant,
        now: Instant,
        resources: Resources,
        locale: Locale,
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val age = Duration.between(at, now)
        val day = at.atZone(zone).toLocalDate()
        val today = now.atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(day, today)
        return when {
            age.toMinutes() < 1 -> resources.getString(R.string.notifications_time_now)
            days == 0L && age.toHours() < 1 -> resources.getString(
                R.string.notifications_time_minutes,
                age.toMinutes()
            )

            days == 0L -> resources.getString(R.string.notifications_time_hours, age.toHours())
            days == 1L -> resources.getString(R.string.notifications_time_yesterday)
            days < 7L -> DateTimeFormatter.ofPattern("EEE", locale).format(day)
            day.year == today.year -> DateTimeFormatter.ofPattern("MMM d", locale).format(day)
            else -> DateTimeFormatter.ofPattern("MMM d, yyyy", locale).format(day)
        }
    }

    /** Today's notifications first, then everything older (each list keeps the server order). */
    fun sections(
        items: List<AppNotification>,
        now: Instant,
        zone: ZoneId = ZoneId.systemDefault()
    ): Pair<List<AppNotification>, List<AppNotification>> {
        val today: LocalDate = now.atZone(zone).toLocalDate()
        return items.partition { it.createdAt.atZone(zone).toLocalDate() == today }
    }

    fun errorText(error: RemoteError, resources: Resources): String = resources.getString(
        when (error) {
            RemoteError.Network -> R.string.notifications_error_network
            else -> R.string.notifications_error_generic
        }
    )
}
