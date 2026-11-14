package com.theriders.domain.model.feature

/**
 * Every remotely controlled feature flag.
 *
 * @param key Remote Config parameter name (create it as a Boolean in the Firebase console).
 * @param defaultValue used when Remote Config hasn't been fetched yet, is offline, or the key is missing.
 */
enum class FeatureToggle(val key: String, val defaultValue: Boolean) {
    /** Phone number tab on the login screen. Off until the backend has an SMS provider. */
    LOGIN_WITH_PHONE(key = "login_with_phone_enabled", defaultValue = false),
}
