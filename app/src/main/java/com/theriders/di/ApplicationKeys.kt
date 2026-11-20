package com.theriders.di

import com.theriders.BuildConfig
import com.theriders.data.buildconfig.MapsConfig
import com.theriders.data.buildconfig.NetworkConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * App-wide bindings owned by :app. Only build configuration lives here;
 * shared infrastructure is in [com.theriders.data.di.ApplicationKeys].
 */
@Module
@InstallIn(SingletonComponent::class)
class ApplicationKeys {

    @Provides
    @Singleton
    fun provideNetworkConfig(): NetworkConfig = NetworkConfig(
        // Retrofit requires a trailing slash on the base URL.
        baseUrl = BuildConfig.API_BASE_URL.let { if (it.endsWith("/")) it else "$it/" },
        enableHttpLogging = BuildConfig.DEBUG,
    )

    /** From local.properties GOOGLE_MAPS_API_KEY (via BuildConfig); never hardcoded or committed. */
    @Provides
    @Singleton
    fun provideMapsConfig(): MapsConfig = MapsConfig(apiKey = BuildConfig.GOOGLE_MAPS_API_KEY)
}
