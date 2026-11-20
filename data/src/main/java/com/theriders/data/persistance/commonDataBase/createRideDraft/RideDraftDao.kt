package com.theriders.data.persistance.commonDataBase.createRideDraft

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RideDraftDao {

    @Query("SELECT * FROM ride_drafts ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<RideDraftEntity>>

    @Query("SELECT * FROM ride_drafts WHERE id = :id")
    suspend fun get(id: String): RideDraftEntity?

    @Upsert
    suspend fun upsert(draft: RideDraftEntity)

    @Query("DELETE FROM ride_drafts WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT id FROM ride_drafts")
    suspend fun ids(): List<String>
}
