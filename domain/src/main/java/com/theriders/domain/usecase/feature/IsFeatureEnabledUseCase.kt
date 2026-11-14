package com.theriders.domain.usecase.feature

import com.theriders.domain.model.feature.FeatureToggle
import com.theriders.domain.repository.FeatureToggleRepository
import javax.inject.Inject

class IsFeatureEnabledUseCase @Inject constructor(
    private val featureToggleRepository: FeatureToggleRepository,
) {
    suspend operator fun invoke(toggle: FeatureToggle): Boolean =
        featureToggleRepository.isEnabled(toggle)
}
