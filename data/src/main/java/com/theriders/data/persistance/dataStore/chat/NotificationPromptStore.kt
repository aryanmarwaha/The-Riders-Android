package com.theriders.data.persistance.dataStore.chat

import android.content.Context
import androidx.core.content.edit
import com.theriders.domain.chat.repository.NotificationPromptRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Device-level flags (not the session store: login/logout clear that one, and the permission prompt must stay
 * "already asked" across accounts).
 */
class NotificationPromptStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : NotificationPromptRepository {

    private val prefs get() = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override suspend fun wasAsked(): Boolean =
        withContext(Dispatchers.IO) { prefs.getBoolean(KEY_ASKED, false) }

    override suspend fun markAsked() {
        withContext(Dispatchers.IO) { prefs.edit { putBoolean(KEY_ASKED, true) } }
    }

    private companion object {
        const val FILE_NAME = "device_prompts"
        const val KEY_ASKED = "notification_permission_asked"
    }
}
