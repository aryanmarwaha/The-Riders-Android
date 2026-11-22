package com.theriders.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.chuckerteam.chucker.api.ChuckerInterceptor
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.net.PlacesClient
import com.theriders.data.persistance.chatDataBase.dao.ChatDao
import com.theriders.data.persistance.chatDataBase.ChatDatabase
import com.theriders.data.remote.chat.ChatApi
import com.theriders.data.repository.user.PushRegistrationRepositoryImpl
import com.theriders.data.remote.chat.socket.ChatSocketClient
import com.theriders.data.persistance.chatDataBase.manager.ChatSyncManager
import com.theriders.data.buildconfig.MapsConfig
import com.theriders.data.buildconfig.NetworkConfig
import com.theriders.data.persistance.commonDataBase.TheRidersDatabase
import com.theriders.data.persistance.commonDataBase.createRideDraft.RideDraftDao
import com.theriders.data.persistance.keystore.userSession.UserSessionPreferences
import com.theriders.data.remote.interceptors.AuthTokenInterceptor
import com.theriders.data.persistance.dataStore.featureFlag.DefaultRemoteConfigSource
import com.theriders.data.persistance.dataStore.featureFlag.RemoteConfigSource
import com.theriders.data.remote.interceptors.GoogleApiKeyInterceptor
import com.theriders.data.remote.google.RoutesApi
import com.theriders.domain.chat.repository.ChatRealtime
import com.theriders.domain.chat.repository.PushRegistrationRepository
import com.theriders.data.remote.notifications.NotificationsApi
import com.theriders.data.repository.notifications.NotificationsRepositoryImpl
import com.theriders.domain.notifications.repository.NotificationsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import com.theriders.data.persistance.dataStore.devoptions.DeveloperOptionsStore
import com.theriders.data.persistance.dataStore.explore.RideSearchPreferencesStore
import com.theriders.domain.devoptions.repository.DeveloperOptionsRepository
import com.theriders.domain.explore.repository.RideSearchPreferencesRepository
import javax.inject.Singleton

/**
 * Process-wide dependencies of :data. Keep this list short — only things that must be shared:
 * - DataStore: Android allows exactly one instance per file per process.
 * - Json / OkHttpClient / Retrofit: own connection & thread pools (API, Google REST, storage uploads).
 * - Room database: one instance per process.
 * - PlacesClient: Places SDK is initialised once per process.
 * - Chat infrastructure: the chat cache, the realtime socket / sync engine and push registration outlive screens
 *   (WorkManager and the FCM service use them too).
 * Everything else lives in [ViewModelKeys].
 */
@Module
@InstallIn(SingletonComponent::class)
class ApplicationKeys {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        config: NetworkConfig,
        authTokenInterceptor: AuthTokenInterceptor,
        chuckerInterceptor: ChuckerInterceptor
    ): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            // Bearer token when logged in; guests call public endpoints without one.
            .addInterceptor(authTokenInterceptor)
            .addInterceptor(chuckerInterceptor)
            .apply {
                if (config.enableHttpLogging) {
                    // BASIC = request line + status only: tokens/OTPs/passwords in bodies are never logged.
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BASIC
                            redactHeader("Authorization")
                        }
                    )
                }
            }
            .build()

    @Provides
    @Singleton
    fun provideRetrofit(config: NetworkConfig, client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(config.baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideUserSessionDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile(UserSessionPreferences.FILE_NAME) }
        )

    /**
     * Remote Config is process-wide (Firebase keeps one instance and its fetched values).
     * TODO(firebase): return FirebaseRemoteConfigSource instead of the defaults-only placeholder.
     */
    @Provides
    @Singleton
    fun provideRemoteConfigSource(source: DefaultRemoteConfigSource): RemoteConfigSource = source

    /**
     * Plain client for presigned storage PUTs: no auth interceptor (the API token must never reach S3/MinIO) and
     * longer timeouts for photo uploads.
     */
    @Provides
    @Singleton
    @Named(CUSTOM_OK_HTTP_CLIENT_FOR_S3_UPLOADS)
    fun provideStorageOkHttpClient(
        chuckerInterceptor: ChuckerInterceptor
    ): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(chuckerInterceptor)
            .build()

    /** Google REST APIs (Routes): API key + Android app headers, never the backend token. */
    @Provides
    @Singleton
    @Named(CUSTOM_OK_HTTP_CLIENT_FOR_GOOGLE)
    fun provideGoogleRetrofit(
        json: Json, keyInterceptor: GoogleApiKeyInterceptor,
        chuckerInterceptor: ChuckerInterceptor
    ): Retrofit =
        Retrofit.Builder()
            .baseUrl(RoutesApi.BASE_URL)
            .client(
                OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .addInterceptor(chuckerInterceptor)
                    .addInterceptor(keyInterceptor)
                    .build()
            )
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TheRidersDatabase =
        Room.databaseBuilder(context, TheRidersDatabase::class.java, TheRidersDatabase.FILE_NAME)
            // Only local drafts live here; dropping them on a schema change is acceptable until we ship migrations.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideRideDraftDao(database: TheRidersDatabase): RideDraftDao = database.rideDraftDao()

    /** Only resolved when search is used; requires [MapsConfig.isConfigured] (callers check first). */
    @Provides
    @Singleton
    fun providePlacesClient(
        @ApplicationContext context: Context,
        config: MapsConfig
    ): PlacesClient {
        if (!Places.isInitialized()) Places.initializeWithNewPlacesApiEnabled(
            context,
            config.apiKey
        )
        return Places.createClient(context)
    }

    // ---------------------------------------------------------------- chat (app-scoped)

    /** Chat cache: re-fetchable from the backend, so schema changes may drop it (ride drafts live elsewhere). */
    @Provides
    @Singleton
    fun provideChatDatabase(@ApplicationContext context: Context): ChatDatabase =
        Room.databaseBuilder(context, ChatDatabase::class.java, ChatDatabase.FILE_NAME)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideChatDao(database: ChatDatabase): ChatDao = database.chatDao()

    @Provides
    @Singleton
    fun provideChatApi(retrofit: Retrofit): ChatApi = retrofit.create(ChatApi::class.java)

    @Provides
    @Singleton
    fun bindChatRealtime(impl: ChatSyncManager): ChatRealtime = impl

    @Provides
    @Singleton
    fun bindPushRegistrationRepository(impl: PushRegistrationRepositoryImpl): PushRegistrationRepository =
        impl

    // ---------------------------------------------------------------- notifications (app-scoped: polled for the bell)

    @Provides
    @Singleton
    fun provideNotificationsApi(retrofit: Retrofit): NotificationsApi =
        retrofit.create(NotificationsApi::class.java)

    @Provides
    @Singleton
    fun bindNotificationsRepository(impl: NotificationsRepositoryImpl): NotificationsRepository =
        impl

    @Provides
    @Singleton
    fun provideChatSocketClient(impl: ChatSocketClient.Impl): ChatSocketClient = impl

    // ---------------------------------------------------------------- developer options (device flag)

    @Provides
    @Singleton
    fun bindDeveloperOptionsRepository(impl: DeveloperOptionsStore): DeveloperOptionsRepository =
        impl

    // ---------------------------------------------------------------- explore routes (device memory)

    @Provides
    @Singleton
    fun bindRideSearchPreferencesRepository(impl: RideSearchPreferencesStore): RideSearchPreferencesRepository =
        impl

    companion object {
        const val CUSTOM_OK_HTTP_CLIENT_FOR_S3_UPLOADS = "storageOkHttpClientForS3Uploads"
        const val CUSTOM_OK_HTTP_CLIENT_FOR_GOOGLE = "googleOkHttpClient"
    }
}
