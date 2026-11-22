package com.theriders.domain.devoptions.repository

import com.theriders.domain.devoptions.model.AuthTokenInfo
import com.theriders.domain.devoptions.model.BuildInfo
import com.theriders.domain.devoptions.model.DevUnlockResult
import com.theriders.domain.devoptions.model.PushTokenInfo
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * The hidden developer options switch, per phone (survives logout). Debug builds have it [isAlwaysOn].
 */
interface DeveloperOptionsRepository {
    val isAlwaysOn: Boolean

    /** True while developer options are on (always true when [isAlwaysOn]). */
    fun observeAvailable(): Flow<Boolean>

    /** Checks [password]; counts wrong tries and locks the field for a while after too many. Never stores it. */
    suspend fun tryUnlock(password: String): DevUnlockResult

    /** Set while a lockout after wrong tries is running. */
    suspend fun lockedUntil(): Instant?

    /** Release builds only: hides developer options again (no effect when [isAlwaysOn]). */
    suspend fun turnOff()
}

/** What the developer options screen shows. Nothing from here is ever logged. */
interface DebugInfoRepository {
    suspend fun authToken(): AuthTokenInfo
    suspend fun pushToken(): PushTokenInfo
    fun buildInfo(): BuildInfo
}
