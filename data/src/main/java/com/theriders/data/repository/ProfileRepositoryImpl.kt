package com.theriders.data.repository

import com.theriders.data.mapper.toDomain
import com.theriders.data.remote.api.UsersApi
import com.theriders.data.remote.error.RemoteErrorMapper
import com.theriders.domain.model.profile.UserProfile
import com.theriders.domain.repository.ProfileRepository
import com.theriders.domain.repository.RemoteOutcome
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ProfileRepositoryImpl @Inject constructor(
    private val api: UsersApi,
    private val errorMapper: RemoteErrorMapper,
) : ProfileRepository {

    private val io: CoroutineDispatcher = Dispatchers.IO

    override suspend fun getMyProfile(): RemoteOutcome<UserProfile> =
        withContext(io) { errorMapper.call { api.me().toDomain() } }
}
