package com.theriders.data.persistance.dataStore.devoptions

import android.content.Context
import androidx.core.content.edit
import com.theriders.data.buildconfig.DeveloperOptionsConfig
import com.theriders.domain.devoptions.model.DevUnlockResult
import com.theriders.domain.devoptions.repository.DeveloperOptionsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Developer options flag, wrong-try counter and lockout, in device SharedPreferences (not the session store: they
 * survive logout). The password itself is never stored: only its salted hash comes in through [config].
 */
@Singleton
class DeveloperOptionsStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val config: DeveloperOptionsConfig,
) : DeveloperOptionsRepository {

    private val prefs get() = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
    private val available = MutableStateFlow<Boolean?>(null)

    override val isAlwaysOn: Boolean get() = config.alwaysOn

    override fun observeAvailable(): Flow<Boolean> =
        if (config.alwaysOn) flowOf(true)
        else available
            .onStart {
                if (available.value == null) available.value =
                    withContext(Dispatchers.IO) { prefs.getBoolean(KEY_AVAILABLE, false) }
            }
            .filterNotNull()

    override suspend fun tryUnlock(password: String): DevUnlockResult =
        withContext(Dispatchers.IO) {
            val p = prefs
            when {
                config.alwaysOn || p.getBoolean(
                    KEY_AVAILABLE,
                    false
                ) -> return@withContext DevUnlockResult.AlreadyOn

                config.passwordSha256.isBlank() -> return@withContext DevUnlockResult.Unavailable
            }
            val now = Instant.now()
            val lockedUntil =
                p.getLong(KEY_LOCKED_UNTIL, 0L).takeIf { it > 0 }?.let(Instant::ofEpochMilli)
            if (lockedUntil != null && now.isBefore(lockedUntil)) return@withContext DevUnlockResult.LockedOut(
                lockedUntil
            )

            if (matches(password)) {
                p.edit {
                    putBoolean(KEY_AVAILABLE, true)
                    remove(KEY_FAILED)
                    remove(KEY_LOCKED_UNTIL)
                }
                available.value = true
                DevUnlockResult.Unlocked
            } else {
                // A finished lockout starts a fresh round of tries.
                val failed = (if (lockedUntil != null) 0 else p.getInt(KEY_FAILED, 0)) + 1
                if (failed >= MAX_TRIES) {
                    val until = now.plus(LOCKOUT)
                    p.edit {
                        putInt(KEY_FAILED, 0)
                        putLong(KEY_LOCKED_UNTIL, until.toEpochMilli())
                    }
                    DevUnlockResult.LockedOut(until)
                } else {
                    p.edit {
                        putInt(KEY_FAILED, failed)
                        remove(KEY_LOCKED_UNTIL)
                    }
                    DevUnlockResult.Wrong(triesLeft = MAX_TRIES - failed)
                }
            }
        }

    override suspend fun lockedUntil(): Instant? = withContext(Dispatchers.IO) {
        prefs.getLong(KEY_LOCKED_UNTIL, 0L).takeIf { it > 0 }?.let(Instant::ofEpochMilli)
            ?.takeIf { Instant.now().isBefore(it) }
    }

    override suspend fun turnOff() {
        if (config.alwaysOn) return
        withContext(Dispatchers.IO) { prefs.edit { putBoolean(KEY_AVAILABLE, false) } }
        available.value = false
    }

    /** Hash the typed password the same way as the build did; constant-time compare. */
    private fun matches(password: String): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((SALT + password).toByteArray(Charsets.UTF_8))
        val typed = digest.joinToString("") { "%02x".format(it) }
        return MessageDigest.isEqual(
            typed.toByteArray(Charsets.US_ASCII),
            config.passwordSha256.trim().lowercase().toByteArray(Charsets.US_ASCII),
        )
    }

    private companion object {
        const val FILE_NAME = "developer_options"
        const val KEY_AVAILABLE = "is_developer_options_available"
        const val KEY_FAILED = "failed_attempts"
        const val KEY_LOCKED_UNTIL = "locked_until"
        const val SALT = "theriders-devopts:"
        const val MAX_TRIES = 5
        val LOCKOUT: Duration = Duration.ofMinutes(5)
    }
}
