package com.theriders.application

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.theriders.data.persistance.chatDataBase.manager.ChatSyncManager
import com.theriders.ui.pages.chat.push.ChatNotifications
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Starts the app-scoped chat sync engine (socket while in the foreground, push token) and gives WorkManager the
 * Hilt worker factory (chat sends run as Hilt workers; the default initializer is removed in the manifest).
 */
@HiltAndroidApp
class TheRidersApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory
    @Inject
    lateinit var chatSync: ChatSyncManager

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        ChatNotifications.ensureChannel(this)
        chatSync.start()
    }
}
