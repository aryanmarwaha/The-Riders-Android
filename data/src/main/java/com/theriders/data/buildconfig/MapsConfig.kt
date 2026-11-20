package com.theriders.data.buildconfig

/**
 * Google Maps Platform key (Maps SDK, Places (New), Routes API), provided by :app from BuildConfig.
 * Blank when GOOGLE_MAPS_API_KEY isn't set in local.properties: search and routing then fail with a clear error.
 */
data class MapsConfig(
    val apiKey: String,
) {
    val isConfigured: Boolean get() = apiKey.isNotBlank()
}
