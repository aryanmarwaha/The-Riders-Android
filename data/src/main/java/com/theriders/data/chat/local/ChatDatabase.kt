package com.theriders.data.chat.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Chat cache, kept apart from [com.theriders.data.local.TheRidersDatabase] (ride drafts): everything here can be
 * fetched again from the backend, so a schema change may drop it (destructive migration) without touching drafts.
 * The only local-only rows are unsent messages, which are short-lived. Cleared on logout / account switch.
 */
@Database(
    entities = [ChatConversationEntity::class, ChatMessageEntity::class, ChatMemberEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ChatDatabase : RoomDatabase() {

    abstract fun chatDao(): ChatDao

    companion object {
        const val FILE_NAME = "theriders_chat.db"
    }
}

/** One image of a message as stored in `images_json`: server key/URL, or a local file while sending. */
@kotlinx.serialization.Serializable
data class StoredImage(
    val mediaKey: String? = null,
    val url: String? = null,
    val localPath: String? = null,
    val width: Int? = null,
    val height: Int? = null,
)
