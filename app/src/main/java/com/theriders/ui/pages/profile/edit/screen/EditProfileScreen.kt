package com.theriders.ui.pages.profile.edit.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.domain.profile.usecase.CheckUsernameUseCase
import com.theriders.ui.pages.profile.common.FieldTone
import com.theriders.ui.pages.profile.common.ProfileAvatar
import com.theriders.ui.pages.profile.common.ProfileCover
import com.theriders.ui.pages.profile.common.ProfilePrimaryButton
import com.theriders.ui.pages.profile.common.ProfileText
import com.theriders.ui.pages.profile.common.ProfileTextField
import com.theriders.ui.pages.profile.common.ProfileTopBar
import com.theriders.ui.pages.profile.edit.contract.EditField
import com.theriders.ui.pages.profile.edit.contract.EditProfileIntent
import com.theriders.ui.pages.profile.edit.contract.EditProfileState
import com.theriders.ui.pages.profile.edit.contract.UsernameStatus
import com.theriders.ui.preview.ProfilePreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.ChipScrim
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.ObsidianBlack

@Composable
fun EditProfileScreen(
    state: EditProfileState,
    onIntent: (EditProfileIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val avatarPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) onIntent(EditProfileIntent.AvatarPicked(uri.toString()))
        }
    val coverPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) onIntent(EditProfileIntent.CoverPicked(uri.toString()))
        }
    val imageOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    val profile = state.original
    val seed = profile?.id.orEmpty()

    Column(
        modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ProfileTopBar(
            stringResource(R.string.profile_edit_title),
            onBack = { onIntent(EditProfileIntent.BackClicked) })
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    ProfileCover(
                        seed,
                        url = state.coverUrl,
                        cacheKey = profile?.coverKey,
                        localUri = state.newCoverUri
                    )
                    PhotoChip(
                        text = stringResource(R.string.profile_edit_change_cover),
                        onClick = { coverPicker.launch(imageOnly) },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                    )
                }
                Box(Modifier.offset(y = (-44).dp)) {
                    ProfileAvatar(
                        name = state.displayName.ifBlank { profile?.displayName },
                        seed = seed,
                        url = state.avatarUrl,
                        cacheKey = profile?.avatarKey,
                        localUri = state.newAvatarUri,
                        size = 96.dp,
                    )
                    val changePhoto = stringResource(R.string.profile_edit_change_photo)
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(IceWhite)
                            .clickable(role = Role.Button) { avatarPicker.launch(imageOnly) }
                            .semantics { contentDescription = changePhoto },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_camera),
                            null,
                            tint = ObsidianBlack,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Row(
                    Modifier.offset(y = (-32).dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (state.newAvatarUri != null || state.avatarUrl != null) {
                        TextAction(stringResource(R.string.profile_edit_remove_photo)) {
                            onIntent(
                                EditProfileIntent.AvatarRemoved
                            )
                        }
                    }
                    if (state.newCoverUri != null || state.coverUrl != null) {
                        TextAction(stringResource(R.string.profile_edit_remove_cover)) {
                            onIntent(
                                EditProfileIntent.CoverRemoved
                            )
                        }
                    }
                }
            }
            Column(
                Modifier.offset(y = (-28).dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                ProfileTextField(
                    label = stringResource(R.string.profile_field_display_name),
                    value = state.displayName,
                    onValueChange = {
                        onIntent(
                            EditProfileIntent.FieldChanged(
                                EditField.DISPLAY_NAME,
                                it
                            )
                        )
                    },
                    hint = if (state.isLoaded && !state.displayNameValid) stringResource(R.string.profile_field_display_name_error)
                    else stringResource(R.string.profile_field_display_name_hint),
                    tone = if (state.isLoaded && !state.displayNameValid) FieldTone.BAD else FieldTone.NEUTRAL,
                    capitalization = KeyboardCapitalization.Words,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileTextField(
                        label = stringResource(R.string.profile_field_first_name),
                        value = state.firstName,
                        onValueChange = {
                            onIntent(
                                EditProfileIntent.FieldChanged(
                                    EditField.FIRST_NAME,
                                    it
                                )
                            )
                        },
                        tone = if (state.isLoaded && !state.firstNameValid) FieldTone.BAD else FieldTone.NEUTRAL,
                        capitalization = KeyboardCapitalization.Words,
                        modifier = Modifier.weight(1f),
                    )
                    ProfileTextField(
                        label = stringResource(R.string.profile_field_last_name),
                        value = state.lastName,
                        onValueChange = {
                            onIntent(
                                EditProfileIntent.FieldChanged(
                                    EditField.LAST_NAME,
                                    it
                                )
                            )
                        },
                        capitalization = KeyboardCapitalization.Words,
                        modifier = Modifier.weight(1f),
                    )
                }
                val (usernameHint, usernameTone) = usernameHint(state.usernameStatus)
                ProfileTextField(
                    label = stringResource(R.string.profile_field_username),
                    value = state.username,
                    onValueChange = {
                        onIntent(
                            EditProfileIntent.FieldChanged(
                                EditField.USERNAME,
                                it
                            )
                        )
                    },
                    prefix = "@",
                    placeholder = stringResource(R.string.profile_field_username_placeholder),
                    hint = usernameHint,
                    tone = usernameTone,
                    capitalization = KeyboardCapitalization.None,
                )
                ProfileTextField(
                    label = stringResource(R.string.profile_field_home_city),
                    value = state.homeCity,
                    onValueChange = {
                        onIntent(
                            EditProfileIntent.FieldChanged(
                                EditField.HOME_CITY,
                                it
                            )
                        )
                    },
                    placeholder = stringResource(R.string.profile_field_home_city_placeholder),
                    capitalization = KeyboardCapitalization.Words,
                )
                ProfileTextField(
                    label = stringResource(R.string.profile_field_bio),
                    value = state.bio,
                    onValueChange = { onIntent(EditProfileIntent.FieldChanged(EditField.BIO, it)) },
                    placeholder = stringResource(R.string.profile_field_bio_placeholder),
                    maxLength = EditProfileState.BIO_MAX,
                    singleLine = false,
                    minLines = 3,
                )
            }
        }
        ProfilePrimaryButton(
            text = stringResource(R.string.profile_edit_save),
            onClick = { onIntent(EditProfileIntent.SaveClicked) },
            enabled = state.canSave,
            loading = state.isSaving,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
        )
    }
}

@Composable
private fun usernameHint(status: UsernameStatus): Pair<String, FieldTone> = when (status) {
    UsernameStatus.UNCHANGED -> stringResource(
        R.string.profile_username_rules,
        CheckUsernameUseCase.MIN,
        CheckUsernameUseCase.MAX
    ) to FieldTone.NEUTRAL

    UsernameStatus.EMPTY -> stringResource(R.string.profile_username_cleared) to FieldTone.NEUTRAL
    UsernameStatus.CHECKING -> stringResource(R.string.profile_username_checking) to FieldTone.NEUTRAL
    UsernameStatus.AVAILABLE -> stringResource(R.string.profile_username_available) to FieldTone.GOOD
    UsernameStatus.TAKEN -> stringResource(R.string.profile_username_taken) to FieldTone.BAD
    UsernameStatus.RESERVED -> stringResource(R.string.profile_username_reserved) to FieldTone.BAD
    UsernameStatus.INVALID -> stringResource(
        R.string.profile_username_rules,
        CheckUsernameUseCase.MIN,
        CheckUsernameUseCase.MAX
    ) to FieldTone.BAD
}

@Composable
private fun PhotoChip(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(ChipScrim)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_camera),
            null,
            tint = IceWhite,
            modifier = Modifier.size(16.dp)
        )
        Text(text, style = ProfileText.small.copy(color = IceWhite))
    }
}

@Composable
private fun TextAction(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = ProfileText.small.copy(color = CoralRed),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

@Preview(widthDp = 390, heightDp = 1120)
@Composable
private fun EditProfilePreview() {
    val me = ProfilePreviewSamples.me
    TheRidersTheme {
        EditProfileScreen(
            EditProfileState(
                original = me,
                displayName = me.displayName.orEmpty(),
                firstName = me.firstName.orEmpty(),
                lastName = me.lastName.orEmpty(),
                username = "aryan.rides",
                homeCity = me.homeCity.orEmpty(),
                bio = me.bio.orEmpty(),
                usernameStatus = UsernameStatus.AVAILABLE,
            ),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun EditProfileTakenPreview() {
    val me = ProfilePreviewSamples.me
    TheRidersTheme {
        EditProfileScreen(
            EditProfileState(
                original = me,
                displayName = "A",
                firstName = "Aryan",
                username = "meerarides",
                usernameStatus = UsernameStatus.TAKEN
            ),
            onIntent = {},
        )
    }
}
