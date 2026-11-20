package com.theriders.data.repository.config

import com.theriders.data.persistance.dataStore.featureFlag.RemoteConfigSource
import com.theriders.domain.model.feature.FeatureToggle
import com.theriders.domain.repository.FeatureToggleRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class FeatureToggleRepositoryImpl @Inject constructor(
    private val remoteConfigSource: RemoteConfigSource,
) : FeatureToggleRepository {

    override suspend fun isEnabled(toggle: FeatureToggle): Boolean = try {
        remoteConfigSource.getBoolean(toggle.key) ?: toggle.defaultValue
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        toggle.defaultValue
    }
}
