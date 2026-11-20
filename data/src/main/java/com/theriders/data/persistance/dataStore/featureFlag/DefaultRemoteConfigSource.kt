package com.theriders.data.persistance.dataStore.featureFlag

import javax.inject.Inject

/** Placeholder until Firebase Remote Config is wired: every flag uses its default value. */
class DefaultRemoteConfigSource @Inject constructor() : RemoteConfigSource {
    override suspend fun getBoolean(key: String): Boolean? = null
}
