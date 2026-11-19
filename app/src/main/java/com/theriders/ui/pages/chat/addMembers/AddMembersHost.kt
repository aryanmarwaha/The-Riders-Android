package com.theriders.ui.pages.chat.addMembers

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.R
import com.theriders.ui.pages.chat.addMembers.contract.AddMembersEffect
import com.theriders.ui.pages.chat.addMembers.screen.AddMembersScreen
import com.theriders.ui.pages.chat.addMembers.viewModels.AddMembersViewModel
import com.theriders.ui.pages.chat.common.ChatFormat

/** `Routes.ChatAddMembers` destination. */
@Composable
fun AddMembersHost(onClose: () -> Unit) {
    val viewModel: AddMembersViewModel = hiltViewModel<AddMembersViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                AddMembersEffect.Close -> close()
                is AddMembersEffect.Done -> {
                    Toast.makeText(
                        context,
                        context.resources.getQuantityString(
                            R.plurals.chat_add_done,
                            effect.count,
                            effect.count
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
                    close()
                }

                is AddMembersEffect.ShowError ->
                    Toast.makeText(
                        context,
                        ChatFormat.errorText(effect.error, context.resources),
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
    }
    AddMembersScreen(state, viewModel::handleIntent)
}
