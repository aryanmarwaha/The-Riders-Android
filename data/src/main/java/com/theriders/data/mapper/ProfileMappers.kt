package com.theriders.data.mapper

import com.theriders.data.remote.dto.UserProfileDto
import com.theriders.domain.model.profile.UserProfile

internal fun UserProfileDto.toDomain() = UserProfile(
    id = id,
    displayName = displayName,
    firstName = firstName,
    lastName = lastName,
)
