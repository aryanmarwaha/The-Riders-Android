package com.theriders.data.repository

import com.theriders.data.local.draft.RideDraftDao
import com.theriders.data.local.draft.RideDraftEntity
import com.theriders.data.local.draft.RideDraftPayload
import com.theriders.data.local.draft.toDomain
import com.theriders.data.local.draft.toPayload
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideDraftSummary
import com.theriders.domain.repository.RideDraftRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.time.Instant
import javax.inject.Inject

class RideDraftRepositoryImpl @Inject constructor(
    private val dao: RideDraftDao,
    private val json: Json,
) : RideDraftRepository {

    override fun observeDrafts(): Flow<List<RideDraftSummary>> = dao.observeAll().map { rows ->
        rows.map {
            RideDraftSummary(
                it.id,
                it.title,
                it.startName,
                it.endName,
                Instant.ofEpochMilli(it.updatedAtMillis)
            )
        }
    }

    /** A payload that no longer decodes is treated as missing (drafts are best-effort local data). */
    override suspend fun get(id: String): RideDraft? = dao.get(id)?.let { row ->
        runCatching {
            json.decodeFromString(RideDraftPayload.serializer(), row.payloadJson).toDomain()
        }.getOrNull()
    }

    override suspend fun save(draft: RideDraft) {
        dao.upsert(
            RideDraftEntity(
                id = draft.id,
                title = draft.title.trim(),
                startName = draft.start?.name?.takeIf { it.isNotBlank() },
                endName = draft.end?.name?.takeIf { it.isNotBlank() },
                updatedAtMillis = draft.updatedAt.toEpochMilli(),
                payloadJson = json.encodeToString(RideDraftPayload.serializer(), draft.toPayload()),
            )
        )
    }

    override suspend fun delete(id: String) = dao.delete(id)

    override suspend fun draftIds(): Set<String> = dao.ids().toSet()
}
