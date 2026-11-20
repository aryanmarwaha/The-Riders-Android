package com.theriders.data.remote.notifications

import kotlinx.serialization.Serializable

@Serializable
data class NotificationActorDto(val userId: String, val displayName: String? = null)

@Serializable
data class NotificationDto(
    val id: String,
    val type: String? = null,
    val templateKey: String? = null,
    val title: String = "",
    val body: String = "",
    val actionLabel: String? = null,
    val icon: String? = null,
    val deepLink: String? = null,
    val actor: NotificationActorDto? = null,
    val createdAt: String,
    val read: Boolean = false,
)

@Serializable
data class NotificationPageDto(
    val items: List<NotificationDto> = emptyList(),
    val nextCursor: String? = null,
    val unreadCount: Long = 0,
    val showBadgeOn: List<String> = emptyList(),
)

@Serializable
data class NotificationSummaryDto(
    val unreadCount: Long = 0,
    val showBadgeOn: List<String> = emptyList(),
)
