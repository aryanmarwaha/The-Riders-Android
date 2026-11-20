package com.theriders.ui.pages.profile.common

import android.content.res.Resources
import com.theriders.R
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.profile.model.Bike
import com.theriders.domain.profile.model.BikeStyle
import com.theriders.domain.profile.model.BikeType
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

/** Wording shared by the profile screens. Pure functions over [Resources] and a locale. */
object ProfileFormat {

    /** 1482 → "1,482" in the device locale. */
    fun count(value: Long, locale: Locale): String =
        NumberFormat.getIntegerInstance(locale).format(value)

    /** Metres → whole kilometres with grouping: 1_482_000 → "1,482". */
    fun km(meters: Long, locale: Locale): String = count((meters / 1000.0).roundToLong(), locale)

    /** "@meerarides · Bengaluru", "@meerarides", "Bengaluru" or null. */
    fun subline(username: String?, homeCity: String?): String? =
        listOfNotNull(
            username?.takeIf { it.isNotBlank() }?.let { "@$it" },
            homeCity?.takeIf { it.isNotBlank() })
            .joinToString(" · ")
            .ifEmpty { null }

    /** "Riding with The Riders since March 2025". */
    fun memberSince(at: Instant?, resources: Resources, locale: Locale): String? = at?.let {
        val month = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
            .format(it.atZone(ZoneId.systemDefault()))
        resources.getString(R.string.profile_member_since, month)
    }

    /** "2024 · Adventure · Kaza Brown". */
    fun bikeDetails(bike: Bike, resources: Resources): String =
        listOfNotNull(
            bike.year?.toString(),
            bike.style?.let { styleName(it, resources) },
            bike.colour
        )
            .joinToString(" · ")

    fun typeName(type: BikeType, resources: Resources): String = resources.getString(
        when (type) {
            BikeType.MOTORCYCLE -> R.string.profile_bike_type_motorcycle
            BikeType.BICYCLE -> R.string.profile_bike_type_bicycle
        }
    )

    fun styleName(style: BikeStyle, resources: Resources): String = resources.getString(
        when (style) {
            BikeStyle.STREET -> R.string.profile_style_street
            BikeStyle.SPORT -> R.string.profile_style_sport
            BikeStyle.TOURING -> R.string.profile_style_touring
            BikeStyle.ADVENTURE -> R.string.profile_style_adventure
            BikeStyle.CRUISER -> R.string.profile_style_cruiser
            BikeStyle.OFF_ROAD -> R.string.profile_style_off_road
            BikeStyle.ROAD -> R.string.profile_style_road
            BikeStyle.GRAVEL -> R.string.profile_style_gravel
            BikeStyle.MOUNTAIN -> R.string.profile_style_mountain
            BikeStyle.CITY -> R.string.profile_style_city
            BikeStyle.E_BIKE -> R.string.profile_style_e_bike
        }
    )

    fun errorText(error: RemoteError, resources: Resources): String = resources.getString(
        when (error) {
            RemoteError.Network -> R.string.profile_error_network
            RemoteError.NotFound -> R.string.profile_error_not_found
            RemoteError.LoginRequired, RemoteError.SessionExpired -> R.string.profile_error_login
            is RemoteError.Unknown -> when (error.code) {
                "USERNAME_TAKEN" -> R.string.profile_username_taken
                "INVALID_USERNAME" -> R.string.profile_username_invalid
                "GARAGE_FULL" -> R.string.profile_error_garage_full
                "WEAK_PASSWORD" -> R.string.profile_error_weak_password
                "INVALID_CURRENT_PASSWORD" -> R.string.profile_error_wrong_password
                "UNSUPPORTED_MEDIA_TYPE", "MEDIA_TOO_LARGE", "MEDIA_NOT_FOUND" -> R.string.profile_error_photo
                else -> R.string.profile_error_generic
            }
        }
    )
}
