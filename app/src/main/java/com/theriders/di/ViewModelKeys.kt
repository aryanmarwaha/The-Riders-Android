package com.theriders.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent

/**
 * ViewModel-scoped bindings owned by :app (presentation). Add @Binds / @Provides here with @ViewModelScoped.
 * Reducers and use cases are @Inject-constructed, so nothing needs binding yet.
 *
 * Rule: anything that needs an Activity/UI Context (e.g. [com.theriders.ui.account.AccountManager])
 * is NOT managed by Hilt — create it in the UI layer.
 */
@Module
@InstallIn(ViewModelComponent::class)
object ViewModelKeys
