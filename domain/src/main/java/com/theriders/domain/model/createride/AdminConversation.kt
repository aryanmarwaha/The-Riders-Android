package com.theriders.domain.model.createride

/** A group chat the user owns or admins: something a new ride can attach to. */
data class AdminConversation(
    val id: String,
    val title: String,
    val memberCount: Int,
    val isOwner: Boolean,
    val pictureUrl: String?,
)
