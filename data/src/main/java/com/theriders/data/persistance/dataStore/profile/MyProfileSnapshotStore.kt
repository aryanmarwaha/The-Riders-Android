package com.theriders.data.persistance.dataStore.profile

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.theriders.data.persistance.keystore.userSession.UserSessionPreferences
import com.theriders.data.mapper.profile.toDomain
import com.theriders.data.mapper.profile.toDto
import com.theriders.data.remote.profile.clients.MyProfileDto
import com.theriders.domain.profile.model.MyProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject

/**
 * The signed-in rider's profile snapshot, stored next to the session in the `user_session` DataStore. Login and
 * logout clear that whole file, so the snapshot never outlives its account. Contains no secrets (no tokens).
 */
class MyProfileSnapshotStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
) {
    val profile: Flow<MyProfile?> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> prefs[SNAPSHOT]?.let(::decode) }
        .distinctUntilChanged()

    /** Written only while [profile] belongs to the stored session (a late response after logout is dropped). */
    suspend fun save(profile: MyProfile) {
        val encoded = json.encodeToString(MyProfileDto.serializer(), profile.toDto())
        dataStore.edit { prefs ->
            if (prefs[UserSessionPreferences.USER_ID] == profile.id) prefs[SNAPSHOT] = encoded
        }
    }

    private fun decode(raw: String): MyProfile? = try {
        json.decodeFromString(MyProfileDto.serializer(), raw).toDomain()
    } catch (e: SerializationException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    private companion object {
        val SNAPSHOT = stringPreferencesKey("my_profile_snapshot")
    }
}
