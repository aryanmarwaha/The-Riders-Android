package com.theriders.data.persistance.dataStore.featureFlag

/**
 * Raw access to remote configuration (Firebase Remote Config).
 *
 * Firebase implementation to add:
 * ```
 * class FirebaseRemoteConfigSource @Inject constructor() : RemoteConfigSource {
 *     private val remoteConfig = Firebase.remoteConfig
 *     override suspend fun getBoolean(key: String): Boolean? {
 *         val value = remoteConfig.getValue(key)
 *         // VALUE_SOURCE_STATIC = key never fetched/missing → let the caller use its default.
 *         return if (value.source == FirebaseRemoteConfig.VALUE_SOURCE_STATIC) null else value.asBoolean()
 *     }
 * }
 * ```
 * then point the binding in [com.theriders.data.di.ApplicationKeys] at it.
 */
interface RemoteConfigSource {
    /** @return the remote value, or null if the key is missing / nothing has been fetched yet. */
    suspend fun getBoolean(key: String): Boolean?
}
