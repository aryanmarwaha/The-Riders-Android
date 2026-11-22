package com.theriders.data.di

import com.theriders.data.persistance.dataStore.chat.NotificationPromptStore
import com.theriders.data.repository.chat.ChatMembersRepositoryImpl
import com.theriders.data.repository.chat.ChatRepositoryImpl
import com.theriders.data.persistance.dataStore.createRideDraft.DraftPhotoStoreImpl
import com.theriders.data.remote.profile.clients.ProfileApi
import com.theriders.data.repository.user.AccountRepositoryImpl
import com.theriders.data.repository.user.GarageRepositoryImpl
import com.theriders.data.repository.user.MyProfileRepositoryImpl
import com.theriders.data.repository.user.MyRidesRepositoryImpl
import com.theriders.data.repository.user.NotificationSettingsRepositoryImpl
import com.theriders.data.repository.user.RiderProfileRepositoryImpl
import com.theriders.data.remote.auth.AuthApi
import com.theriders.data.remote.chat.ConversationsApi
import com.theriders.data.remote.rides.RidesApi
import com.theriders.data.remote.google.RoutesApi
import com.theriders.data.repository.auth.AuthRepositoryImpl
import com.theriders.data.repository.chat.ConversationRepositoryImpl
import com.theriders.data.repository.config.FeatureToggleRepositoryImpl
import com.theriders.data.repository.google.PlacesRepositoryImpl
import com.theriders.data.repository.rides.RideCreationRepositoryImpl
import com.theriders.data.repository.rides.RideDetailsRepositoryImpl
import com.theriders.data.repository.rides.RideDraftRepositoryImpl
import com.theriders.data.remote.feedback.FeedbackApi
import com.theriders.data.repository.devoptions.DebugInfoRepositoryImpl
import com.theriders.data.repository.feedback.FeedbackRepositoryImpl
import com.theriders.domain.feedback.repository.FeedbackRepository
import com.theriders.data.repository.explore.RideSearchRepositoryImpl
import com.theriders.domain.devoptions.repository.DebugInfoRepository
import com.theriders.data.repository.rides.RideRepositoryImpl
import com.theriders.domain.explore.repository.RideSearchRepository
import com.theriders.data.repository.google.RoutesRepositoryImpl
import com.theriders.data.repository.user.UserSessionRepositoryImpl
import com.theriders.domain.chat.repository.ChatMembersRepository
import com.theriders.domain.chat.repository.ChatRepository
import com.theriders.domain.chat.repository.NotificationPromptRepository
import com.theriders.domain.profile.repository.AccountRepository
import com.theriders.domain.profile.repository.GarageRepository
import com.theriders.domain.profile.repository.MyProfileRepository
import com.theriders.domain.profile.repository.MyRidesRepository
import com.theriders.domain.profile.repository.NotificationSettingsRepository
import com.theriders.domain.profile.repository.RiderProfileRepository
import com.theriders.domain.repository.AuthRepository
import com.theriders.domain.repository.ConversationRepository
import com.theriders.domain.repository.DraftPhotoStore
import com.theriders.domain.repository.FeatureToggleRepository
import com.theriders.domain.repository.PlacesRepository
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
 * Stateless helpers ([com.theriders.data.mapper.auth.AuthErrorMapper],
 * [com.theriders.data.persistance.keystore.userSession.TokenCipher]) are unscoped @Inject classes resolved here too.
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
    fun bindRideRepository(impl: RideRepositoryImpl): RideRepository = impl

    @Provides
    @ViewModelScoped
    fun bindRideSearchRepository(impl: RideSearchRepositoryImpl): RideSearchRepository = impl

    @Provides
    @ViewModelScoped
    fun bindDebugInfoRepository(impl: DebugInfoRepositoryImpl): DebugInfoRepository = impl

    // ---------------------------------------------------------------- feedback

    @Provides
    @ViewModelScoped
    fun provideFeedbackApi(retrofit: Retrofit): FeedbackApi =
        retrofit.create(FeedbackApi::class.java)

    @Provides
    @ViewModelScoped
    fun bindFeedbackRepository(impl: FeedbackRepositoryImpl): FeedbackRepository = impl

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
    fun bindNotificationPromptRepository(impl: NotificationPromptStore): NotificationPromptRepository =
        impl

    @Provides
    @ViewModelScoped
    fun bindChatMembersRepository(impl: ChatMembersRepositoryImpl): ChatMembersRepository = impl

    // ---------------------------------------------------------------- profile

    @Provides
    @ViewModelScoped
    fun provideProfileApi(retrofit: Retrofit): ProfileApi = retrofit.create(ProfileApi::class.java)

    @Provides
    @ViewModelScoped
    fun bindMyProfileRepository(impl: MyProfileRepositoryImpl): MyProfileRepository = impl

    @Provides
    @ViewModelScoped
    fun bindRiderProfileRepository(impl: RiderProfileRepositoryImpl): RiderProfileRepository = impl

    @Provides
    @ViewModelScoped
    fun bindGarageRepository(impl: GarageRepositoryImpl): GarageRepository = impl

    @Provides
    @ViewModelScoped
    fun bindMyRidesRepository(impl: MyRidesRepositoryImpl): MyRidesRepository = impl

    @Provides
    @ViewModelScoped
    fun bindNotificationSettingsRepository(impl: NotificationSettingsRepositoryImpl): NotificationSettingsRepository =
        impl

    @Provides
    @ViewModelScoped
    fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository = impl
}
