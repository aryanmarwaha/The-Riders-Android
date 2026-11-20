package com.theriders.data.persistance.chatDataBase

import androidx.room.Database
import androidx.room.RoomDatabase
import com.theriders.data.persistance.chatDataBase.entity.ChatConversationEntity
import com.theriders.data.persistance.chatDataBase.dao.ChatDao
import com.theriders.data.persistance.chatDataBase.entity.ChatMemberEntity
import com.theriders.data.persistance.chatDataBase.entity.ChatMessageEntity
import kotlinx.serialization.Serializable

/**
 * Chat cache, kept apart from [com.theriders.data.persistance.commonDataBase.TheRidersDatabase] (ride drafts): everything here can be
 * fetched again from the backend, so a schema change may drop it (destructive migration) without touching drafts.
 * The only local-only rows are unsent messages, which are short-lived. Cleared on logout / account switch.
 */
@Database(
    entities = [ChatConversationEntity::class, ChatMessageEntity::class, ChatMemberEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class ChatDatabase : RoomDatabase() {

    abstract fun chatDao(): ChatDao

    companion object {
        const val FILE_NAME = "theriders_chat.db"
    }
}

/** One image of a message as stored in `images_json`: server key/URL, or a local file while sending. */
@Serializable
data class StoredImage(
    val mediaKey: String? = null,
    val url: String? = null,
    val localPath: String? = null,
    val width: Int? = null,
    val height: Int? = null,
)
