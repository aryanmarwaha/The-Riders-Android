package com.theriders.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.theriders.data.local.draft.RideDraftDao
import com.theriders.data.local.draft.RideDraftEntity

/** The app's local database. Only on-device data (drafts) lives here; nothing is a cache of the backend yet. */
@Database(entities = [RideDraftEntity::class], version = 1, exportSchema = false)
abstract class TheRidersDatabase : RoomDatabase() {

    abstract fun rideDraftDao(): RideDraftDao

    companion object {
        const val FILE_NAME = "theriders.db"
    }
}
