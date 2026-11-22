package com.theriders.domain.devoptions.usecase

import com.theriders.domain.chat.repository.PushRegistrationRepository
import com.theriders.domain.devoptions.model.AuthTokenInfo
import com.theriders.domain.devoptions.model.BuildInfo
import com.theriders.domain.devoptions.model.DevUnlockResult
import com.theriders.domain.devoptions.model.PushTokenInfo
import com.theriders.domain.devoptions.repository.DebugInfoRepository
import com.theriders.domain.devoptions.repository.DeveloperOptionsRepository
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import javax.inject.Inject

class ObserveDeveloperOptionsUseCase @Inject constructor(private val repository: DeveloperOptionsRepository) {
    val isAlwaysOn: Boolean get() = repository.isAlwaysOn
    operator fun invoke(): Flow<Boolean> = repository.observeAvailable()
}

class UnlockDeveloperOptionsUseCase @Inject constructor(private val repository: DeveloperOptionsRepository) {
    suspend operator fun invoke(password: String): DevUnlockResult = repository.tryUnlock(password)
}

class GetDeveloperOptionsLockoutUseCase @Inject constructor(private val repository: DeveloperOptionsRepository) {
    suspend operator fun invoke(): Instant? = repository.lockedUntil()
}

class TurnOffDeveloperOptionsUseCase @Inject constructor(private val repository: DeveloperOptionsRepository) {
    suspend operator fun invoke() = repository.turnOff()
}

class GetAuthTokenInfoUseCase @Inject constructor(private val repository: DebugInfoRepository) {
    suspend operator fun invoke(): AuthTokenInfo = repository.authToken()
}

class GetPushTokenInfoUseCase @Inject constructor(private val repository: DebugInfoRepository) {
    suspend operator fun invoke(): PushTokenInfo = repository.pushToken()
}

class GetBuildInfoUseCase @Inject constructor(private val repository: DebugInfoRepository) {
    operator fun invoke(): BuildInfo = repository.buildInfo()
}

/** "Re-register this phone": sends the current FCM token to the server again (no-op for guests). */
class ReRegisterPushUseCase @Inject constructor(private val push: PushRegistrationRepository) {
    suspend operator fun invoke() = push.registerCurrentToken()
}
