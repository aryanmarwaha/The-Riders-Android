package com.theriders.domain.chat.usecase

import com.theriders.domain.chat.repository.PushRegistrationRepository
import javax.inject.Inject

class RegisterPushTokenUseCase @Inject constructor(
    private val push: PushRegistrationRepository,
) {
    suspend operator fun invoke(newToken: String? = null) {
        if (newToken != null) push.onNewToken(newToken) else push.registerCurrentToken()
    }
}

class UnregisterPushTokenUseCase @Inject constructor(
    private val push: PushRegistrationRepository,
) {
    suspend operator fun invoke() = push.unregister()
}

/** An incoming chat push: should it be shown, and keep the cache current. */
class HandleChatPushUseCase @Inject constructor(
    private val realtime: com.theriders.domain.chat.repository.ChatRealtime,
) {
    /** @return false when the chat is on screen (no notification). */
    operator fun invoke(conversationId: String?): Boolean {
        realtime.onPushReceived(conversationId)
        return conversationId == null || !realtime.isShowing(conversationId)
    }
}

/** True until the notification permission prompt has been shown once on this phone. */
class ShouldAskNotificationPermissionUseCase @Inject constructor(
    private val prompts: com.theriders.domain.chat.repository.NotificationPromptRepository,
) {
    suspend operator fun invoke(): Boolean = !prompts.wasAsked()
}

class MarkNotificationPermissionAskedUseCase @Inject constructor(
    private val prompts: com.theriders.domain.chat.repository.NotificationPromptRepository,
) {
    suspend operator fun invoke() = prompts.markAsked()
}
