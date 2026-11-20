package com.theriders.data.persistance.commonDataBase.createRideDraft

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One saved create-ride draft. The list columns are denormalised for the draft picker; the full draft is
 * [payloadJson] ([RideDraftPayload]) so adding fields never needs a schema change.
 */
@Entity(tableName = "ride_drafts")
data class RideDraftEntity(
    @PrimaryKey val id: String,
    val title: String,
    @ColumnInfo(name = "start_name") val startName: String?,
    @ColumnInfo(name = "end_name") val endName: String?,
    @ColumnInfo(name = "updated_at") val updatedAtMillis: Long,
    @ColumnInfo(name = "payload_json") val payloadJson: String,
)
