package com.theriders.data.config

/**
 * Provided by the :app module (from BuildConfig) so :data stays free of build-type logic.
 * @param baseUrl must end with "/".
 */
data class NetworkConfig(
    val baseUrl: String,
    val enableHttpLogging: Boolean,
)
