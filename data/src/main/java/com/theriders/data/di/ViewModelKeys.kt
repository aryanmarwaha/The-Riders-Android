package com.theriders.data.di

import com.theriders.data.chat.repository.ChatMembersRepositoryImpl
import com.theriders.data.chat.repository.ChatRepositoryImpl
import com.theriders.data.local.photo.DraftPhotoStoreImpl
import com.theriders.data.remote.api.AuthApi
import com.theriders.data.remote.api.ConversationsApi
import com.theriders.data.remote.api.RidesApi
import com.theriders.data.remote.api.UsersApi
import com.theriders.data.remote.google.RoutesApi
import com.theriders.data.repository.AuthRepositoryImpl
import com.theriders.data.repository.ConversationRepositoryImpl
import com.theriders.data.repository.FeatureToggleRepositoryImpl
import com.theriders.data.repository.PlacesRepositoryImpl
import com.theriders.data.repository.ProfileRepositoryImpl
import com.theriders.data.repository.RideCreationRepositoryImpl
import com.theriders.data.repository.RideDetailsRepositoryImpl
import com.theriders.data.repository.RideDraftRepositoryImpl
import com.theriders.data.repository.RideRepositoryImpl
import com.theriders.data.repository.RoutesRepositoryImpl
import com.theriders.data.repository.UserSessionRepositoryImpl
import com.theriders.domain.chat.repository.ChatMembersRepository
import com.theriders.domain.chat.repository.ChatRepository
import com.theriders.domain.repository.AuthRepository
import com.theriders.domain.repository.ConversationRepository
import com.theriders.domain.repository.DraftPhotoStore
import com.theriders.domain.repository.FeatureToggleRepository
import com.theriders.domain.repository.PlacesRepository
import com.theriders.domain.repository.ProfileRepository
import com.theriders.domain.repository.RideCreationRepository
import com.theriders.domain.repository.RideDetailsRepository
import com.theriders.domain.repository.RideDraftRepository
import com.theriders.domain.repository.RideRepository
import com.theriders.domain.repository.RoutesRepository
import com.theriders.domain.repository.UserSessionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import retrofit2.Retrofit
import javax.inject.Named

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

    @Provides
    @ViewModelScoped
    fun bindFeatureToggleRepository(impl: FeatureToggleRepositoryImpl): FeatureToggleRepository =
        impl

    @Provides
    @ViewModelScoped
    fun provideRidesApi(retrofit: Retrofit): RidesApi = retrofit.create(RidesApi::class.java)

    @Provides
    @ViewModelScoped
    fun provideUsersApi(retrofit: Retrofit): UsersApi = retrofit.create(UsersApi::class.java)

    @Provides
    @ViewModelScoped
    fun bindRideRepository(impl: RideRepositoryImpl): RideRepository = impl

    @Provides
    @ViewModelScoped
    fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository = impl

    // ---------------------------------------------------------------- create ride

    @Provides
    @ViewModelScoped
    fun provideConversationsApi(retrofit: Retrofit): ConversationsApi =
        retrofit.create(ConversationsApi::class.java)

    @Provides
    @ViewModelScoped
    fun provideRoutesApi(@Named(ApplicationKeys.CUSTOM_OK_HTTP_CLIENT_FOR_GOOGLE) retrofit: Retrofit): RoutesApi =
        retrofit.create(RoutesApi::class.java)

    @Provides
    @ViewModelScoped
    fun bindPlacesRepository(impl: PlacesRepositoryImpl): PlacesRepository = impl

    @Provides
    @ViewModelScoped
    fun bindRoutesRepository(impl: RoutesRepositoryImpl): RoutesRepository = impl

    @Provides
    @ViewModelScoped
    fun bindRideDraftRepository(impl: RideDraftRepositoryImpl): RideDraftRepository = impl

    @Provides
    @ViewModelScoped
    fun bindDraftPhotoStore(impl: DraftPhotoStoreImpl): DraftPhotoStore = impl

    @Provides
    @ViewModelScoped
    fun bindRideCreationRepository(impl: RideCreationRepositoryImpl): RideCreationRepository = impl

    @Provides
    @ViewModelScoped
    fun bindConversationRepository(impl: ConversationRepositoryImpl): ConversationRepository = impl

    // ---------------------------------------------------------------- ride details

    @Provides
    @ViewModelScoped
    fun bindRideDetailsRepository(impl: RideDetailsRepositoryImpl): RideDetailsRepository = impl

    // ---------------------------------------------------------------- chat

    @Provides
    @ViewModelScoped
    fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository = impl

    @Provides
    @ViewModelScoped
    fun bindChatMembersRepository(impl: ChatMembersRepositoryImpl): ChatMembersRepository = impl
}
