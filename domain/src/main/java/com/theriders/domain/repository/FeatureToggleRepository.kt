package com.theriders.domain.repository

import com.theriders.domain.model.feature.FeatureToggle

interface FeatureToggleRepository {
    /** Current value of [toggle]; falls back to [FeatureToggle.defaultValue]. Never throws. */
    suspend fun isEnabled(toggle: FeatureToggle): Boolean
}
