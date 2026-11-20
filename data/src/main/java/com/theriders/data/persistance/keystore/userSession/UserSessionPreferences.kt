package com.theriders.data.persistance.keystore.userSession

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** Keys of the `user_session` Preferences DataStore. */
internal object UserSessionPreferences {
    const val FILE_NAME = "user_session"

    val ENCRYPTED_ACCESS_TOKEN = stringPreferencesKey("encrypted_access_token")
    val TOKEN_TYPE = stringPreferencesKey("token_type")
    val EXPIRES_AT = longPreferencesKey("expires_at_epoch_millis")
    val USER_ID = stringPreferencesKey("user_id")
    val EMAIL = stringPreferencesKey("email")
    val PHONE_NUMBER = stringPreferencesKey("phone_number")
    val DISPLAY_NAME = stringPreferencesKey("display_name")
    val PROFILE_COMPLETE = booleanPreferencesKey("profile_complete")
    val IS_GUEST = booleanPreferencesKey("is_guest")
}
