package com.theriders.ui.pages.profile.edit.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.profile.model.MyProfile

/** Username field status shown under the field. */
enum class UsernameStatus { UNCHANGED, EMPTY, CHECKING, AVAILABLE, TAKEN, INVALID, RESERVED }

/**
 * Edit profile form. Text fields hold what is typed; [original] is what the server has. New photos are local
 * picker URIs until Save uploads them.
 */
data class EditProfileState(
    val original: MyProfile? = null,
    val displayName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val username: String = "",
    val homeCity: String = "",
    val bio: String = "",
    val newAvatarUri: String? = null,
    val newCoverUri: String? = null,
    val removeAvatar: Boolean = false,
    val removeCover: Boolean = false,
    val usernameStatus: UsernameStatus = UsernameStatus.UNCHANGED,
    val isSaving: Boolean = false,
) {
    val isLoaded: Boolean get() = original != null

    val displayNameValid: Boolean get() = displayName.trim().length in 2..50
    val firstNameValid: Boolean get() = firstName.trim().isNotEmpty()

    val hasChanges: Boolean
        get() = original != null && (
                displayName.trim() != original.displayName.orEmpty() ||
                        firstName.trim() != original.firstName.orEmpty() ||
                        lastName.trim() != original.lastName.orEmpty() ||
                        username.trim().removePrefix("@")
                            .lowercase() != original.username.orEmpty() ||
                        homeCity.trim() != original.homeCity.orEmpty() ||
                        bio.trim() != original.bio.orEmpty() ||
                        newAvatarUri != null || newCoverUri != null || removeAvatar || removeCover
                )

    /** Save stays disabled while the username is unusable or still being checked. */
    val canSave: Boolean
        get() = isLoaded && hasChanges && !isSaving && displayNameValid && firstNameValid &&
                usernameStatus in setOf(
            UsernameStatus.UNCHANGED,
            UsernameStatus.EMPTY,
            UsernameStatus.AVAILABLE
        )

    /** What the avatar shows: a just-picked photo, nothing (removed), or the current one. */
    val avatarUrl: String? get() = if (removeAvatar) null else original?.avatarUrl
    val coverUrl: String? get() = if (removeCover) null else original?.coverUrl

    companion object {
        const val BIO_MAX = 160
        const val CITY_MAX = 60
        const val NAME_MAX = 50
    }
}

enum class EditField { DISPLAY_NAME, FIRST_NAME, LAST_NAME, USERNAME, HOME_CITY, BIO }

sealed interface EditProfileAction

sealed interface EditProfileIntent : EditProfileAction {
    data class FieldChanged(val field: EditField, val value: String) : EditProfileIntent
    data class AvatarPicked(val uri: String) : EditProfileIntent
    data class CoverPicked(val uri: String) : EditProfileIntent
    data object AvatarRemoved : EditProfileIntent
    data object CoverRemoved : EditProfileIntent
    data object SaveClicked : EditProfileIntent
    data object BackClicked : EditProfileIntent
}

sealed interface EditProfileResult : EditProfileAction {
    data class Loaded(val profile: MyProfile) : EditProfileResult
    data class UsernameChecked(val username: String, val status: UsernameStatus) : EditProfileResult
    data class Saved(val profile: MyProfile) : EditProfileResult
    data class SaveFailed(val error: RemoteError) : EditProfileResult
    data class LoadFailed(val error: RemoteError) : EditProfileResult
}

sealed interface EditProfileCommand {
    data class CheckUsername(val username: String) : EditProfileCommand
    data object CancelUsernameCheck : EditProfileCommand
    data class Save(val state: EditProfileState) : EditProfileCommand
}

sealed interface EditProfileEffect {
    data object Close : EditProfileEffect
    data object Saved : EditProfileEffect
    data class ShowError(val error: RemoteError) : EditProfileEffect
}
