package com.theriders.ui.pages.profile.edit.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theriders.domain.common.DomainResult
import com.theriders.domain.profile.model.ProfileEdit
import com.theriders.domain.profile.model.UsernameCheck
import com.theriders.domain.profile.usecase.CheckUsernameUseCase
import com.theriders.domain.profile.usecase.ObserveMyProfileUseCase
import com.theriders.domain.profile.usecase.RefreshMyProfileUseCase
import com.theriders.domain.profile.usecase.UpdateProfileUseCase
import com.theriders.domain.model.common.RemoteError
import com.theriders.ui.pages.profile.edit.contract.EditProfileAction
import com.theriders.ui.pages.profile.edit.contract.EditProfileCommand
import com.theriders.ui.pages.profile.edit.contract.EditProfileEffect
import com.theriders.ui.pages.profile.edit.contract.EditProfileIntent
import com.theriders.ui.pages.profile.edit.contract.EditProfileResult
import com.theriders.ui.pages.profile.edit.contract.EditProfileState
import com.theriders.ui.pages.profile.edit.contract.UsernameStatus
import com.theriders.ui.pages.profile.edit.reducer.EditProfileReducer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface EditProfileViewModel {
    val uiState: StateFlow<EditProfileState>
    val effects: Flow<EditProfileEffect>
    fun handleIntent(intent: EditProfileIntent)

    @HiltViewModel
    class Impl @Inject constructor(
        private val reducer: EditProfileReducer,
        private val observeMyProfile: ObserveMyProfileUseCase,
        private val refreshMyProfile: RefreshMyProfileUseCase,
        private val checkUsername: CheckUsernameUseCase,
        private val updateProfile: UpdateProfileUseCase,
    ) : ViewModel(), EditProfileViewModel {

        private val state = MutableStateFlow(EditProfileState())
        override val uiState: StateFlow<EditProfileState> = state.asStateFlow()

        private val effectChannel = Channel<EditProfileEffect>(Channel.BUFFERED)
        override val effects: Flow<EditProfileEffect> = effectChannel.receiveAsFlow()

        private var usernameJob: Job? = null

        init {
            viewModelScope.launch {
                // The snapshot is normally there (Profile tab fetched it); otherwise fetch once.
                val cached = observeMyProfile().first()
                if (cached != null) {
                    dispatch(EditProfileResult.Loaded(cached))
                } else {
                    when (val result = refreshMyProfile()) {
                        is DomainResult.Success -> dispatch(EditProfileResult.Loaded(result.data))
                        is DomainResult.Failure -> dispatch(EditProfileResult.LoadFailed(result.error))
                        null -> dispatch(EditProfileResult.LoadFailed(RemoteError.LoginRequired))
                    }
                }
            }
        }

        override fun handleIntent(intent: EditProfileIntent) = dispatch(intent)

        private fun dispatch(action: EditProfileAction) {
            val reduction = reducer.reduce(state.value, action)
            state.value = reduction.state
            reduction.effects.forEach { effectChannel.trySend(it) }
            reduction.commands.forEach(::execute)
        }

        private fun execute(command: EditProfileCommand) {
            when (command) {
                is EditProfileCommand.CheckUsername -> {
                    usernameJob?.cancel()
                    usernameJob = viewModelScope.launch {
                        delay(USERNAME_DEBOUNCE_MS)
                        val status = when (val result = checkUsername(command.username)) {
                            is DomainResult.Success -> when (result.data) {
                                UsernameCheck.AVAILABLE -> UsernameStatus.AVAILABLE
                                UsernameCheck.TAKEN -> UsernameStatus.TAKEN
                                UsernameCheck.RESERVED -> UsernameStatus.RESERVED
                                UsernameCheck.INVALID -> UsernameStatus.INVALID
                            }
                            // Can't check right now: let the server decide on save.
                            is DomainResult.Failure -> UsernameStatus.AVAILABLE
                        }
                        dispatch(EditProfileResult.UsernameChecked(command.username, status))
                    }
                }

                EditProfileCommand.CancelUsernameCheck -> usernameJob?.cancel()

                is EditProfileCommand.Save -> viewModelScope.launch {
                    when (val result = updateProfile(command.state.toEdit())) {
                        is DomainResult.Success -> dispatch(EditProfileResult.Saved(result.data))
                        is DomainResult.Failure -> dispatch(EditProfileResult.SaveFailed(result.error))
                    }
                }
            }
        }

        /** Only changed fields are sent; an emptied optional field is sent as "" (clear). */
        private fun EditProfileState.toEdit(): ProfileEdit {
            val o = original
            fun changed(value: String, old: String?): String? =
                value.trim().takeIf { it != old.orEmpty() }
            return ProfileEdit(
                displayName = changed(displayName, o?.displayName),
                firstName = changed(firstName, o?.firstName),
                lastName = changed(lastName, o?.lastName),
                username = CheckUsernameUseCase.normalize(username)
                    .takeIf { it != o?.username.orEmpty() },
                bio = changed(bio, o?.bio),
                homeCity = changed(homeCity, o?.homeCity),
                newAvatarUri = newAvatarUri,
                newCoverUri = newCoverUri,
                removeAvatar = removeAvatar,
                removeCover = removeCover,
            )
        }

        override fun onCleared() {
            effectChannel.close()
            super.onCleared()
        }

        private companion object {
            const val USERNAME_DEBOUNCE_MS = 400L
        }
    }
}
