package com.theriders.domain.usecase.profile

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.profile.UserProfile
import com.theriders.domain.model.profile.Viewer
import com.theriders.domain.repository.ProfileRepository
import com.theriders.domain.repository.UserSessionRepository
import javax.inject.Inject

/**
 * Who is using the app, for greetings and guest checks. Never fails: if the profile can't be fetched, the
 * logged-in user is described from the stored session instead.
 */
class GetViewerUseCase @Inject constructor(
    private val userSessionRepository: UserSessionRepository,
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(): Viewer {
        val session = userSessionRepository.currentSession() ?: return Viewer.Guest
        val profile = when (val result = profileRepository.getMyProfile()) {
            is DomainResult.Success -> result.data
            is DomainResult.Failure -> UserProfile(
                id = session.userId,
                displayName = session.displayName,
                firstName = null,
                lastName = null,
            )
        }
        return Viewer.Member(profile)
    }
}
