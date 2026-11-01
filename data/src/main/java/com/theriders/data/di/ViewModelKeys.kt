package com.theriders.data.di

import com.theriders.data.remote.api.AuthApi
import com.theriders.data.repository.AuthRepositoryImpl
import com.theriders.data.repository.UserSessionRepositoryImpl
import com.theriders.domain.repository.AuthRepository
import com.theriders.domain.repository.UserSessionRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import retrofit2.Retrofit

/**
 * ViewModel-scoped dependencies of :data: one instance per ViewModel, released with it.
 * Stateless helpers ([com.theriders.data.remote.error.AuthErrorMapper],
 * [com.theriders.data.local.session.TokenCipher]) are unscoped @Inject classes resolved here too.
 */
@Module
@InstallIn(ViewModelComponent::class)
class ViewModelKeys {

    @Provides
    @ViewModelScoped
    fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository = impl

    @Provides
    @ViewModelScoped
    fun bindUserSessionRepository(impl: UserSessionRepositoryImpl): UserSessionRepository = impl

    @Provides
    @ViewModelScoped
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)
}
