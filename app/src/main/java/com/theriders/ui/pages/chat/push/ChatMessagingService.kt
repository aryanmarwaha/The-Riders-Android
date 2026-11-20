package com.theriders.ui.pages.chat.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.theriders.domain.chat.usecase.HandleChatPushUseCase
import com.theriders.domain.chat.usecase.RegisterPushTokenUseCase
import com.theriders.domain.notifications.usecase.RefreshNotificationSummaryUseCase
import com.theriders.ui.pages.notifications.push.UpdateNotifications
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * FCM entry point (API.md §5.14). Chat pushes are **data** messages `{ type: "chat.message", title, body,
 * conversationId, messageId }`; the app builds the notification itself and skips it while that chat is on screen.
 */
@AndroidEntryPoint
class ChatMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var handleChatPush: HandleChatPushUseCase
    @Inject
    lateinit var registerPushToken: RegisterPushTokenUseCase

    @Inject
    lateinit var refreshNotifications: RefreshNotificationSummaryUseCase

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        when (data["type"]) {
            // In-app notification feed (API.md §6a): refresh the bell; "new" is also shown in the tray.
            TYPE_NOTIFICATION_SYNC -> {
                refreshNotifications()
                return
            }

            TYPE_NOTIFICATION_NEW -> {
                refreshNotifications()
                UpdateNotifications.show(
                    context = this,
                    notificationId = data["notificationId"].orEmpty(),
                    title = data["title"].orEmpty(),
                    body = data["body"].orEmpty(),
                    deepLink = data["deepLink"],
                )
                return
            }
        }
        if (data["type"] != TYPE_CHAT_MESSAGE) return
        val conversationId = data["conversationId"]
        if (!handleChatPush(conversationId) || conversationId == null) return
        ChatNotifications.show(
            context = this,
            conversationId = conversationId,
            title = data["title"].orEmpty(),
            body = data["body"].orEmpty(),
        )
    }

    override fun onNewToken(token: String) {
        scope.launch { registerPushToken(token) }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val TYPE_CHAT_MESSAGE = "chat.message"
        const val TYPE_NOTIFICATION_SYNC = "notification.sync"
        const val TYPE_NOTIFICATION_NEW = "notification.new"
    }
}
