package com.theriders.data.buildconfig

/**
 * Provided by the :app module from BuildConfig.
 *
 * @param passwordSha256 lower-case hex SHA-256 of `"theriders-devopts:" + password`, from local.properties / CI;
 *                       empty = developer options can't be unlocked in this build.
 * @param alwaysOn debug builds: developer options are always available, no password.
 */
data class DeveloperOptionsConfig(
    val passwordSha256: String,
    val alwaysOn: Boolean,
    val versionName: String,
    val versionCode: Int,
    val buildType: String,
    val apiBaseUrl: String,
)
