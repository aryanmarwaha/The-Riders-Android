package com.theriders.ui.pages.profile.developerOptions

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.PersistableBundle
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.ui.pages.profile.developerOptions.contract.DeveloperOptionsEffect
import com.theriders.ui.pages.profile.developerOptions.screen.DeveloperOptionsScreen
import com.theriders.ui.pages.profile.developerOptions.viewModels.DeveloperOptionsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

/**
 * `Routes.DeveloperOptions`. Blocks screenshots / the recents preview while shown (tokens on screen), copies tokens
 * as sensitive clipboard content and clears a copied auth token after a minute.
 */
@Composable
fun DeveloperOptionsHost(onClose: () -> Unit) {
    val viewModel: DeveloperOptionsViewModel = hiltViewModel<DeveloperOptionsViewModel.Impl>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)

    DisposableEffect(context) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    // "Expires in 42 min" stays current while the screen is open.
    val now by produceState(Instant.now()) {
        while (true) {
            delay(TICK_MS.milliseconds)
            value = Instant.now()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                DeveloperOptionsEffect.Close -> close()
                is DeveloperOptionsEffect.Copy -> {
                    SensitiveClipboard.copy(
                        context,
                        effect.text,
                        effect.sensitive,
                        effect.clearAfterSeconds
                    )
                    Toast.makeText(context, effect.messageRes, Toast.LENGTH_SHORT).show()
                }

                is DeveloperOptionsEffect.ShowMessage ->
                    Toast.makeText(context, effect.messageRes, Toast.LENGTH_SHORT).show()
            }
        }
    }

    DeveloperOptionsScreen(state = state, onIntent = viewModel::handleIntent, now = now)
}

/**
 * Copies tokens: marked sensitive (Android 13+ hides the clipboard preview), and optionally cleared after a delay if
 * the clipboard still holds the same text. The clear outlives the screen (process-wide scope, main thread).
 */
private object SensitiveClipboard {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun copy(context: Context, text: String, sensitive: Boolean, clearAfterSeconds: Long?) {
        val clipboard =
            context.applicationContext.getSystemService(ClipboardManager::class.java) ?: return
        val clip = ClipData.newPlainText(null, text)
        if (sensitive) {
            clip.description.extras =
                PersistableBundle().apply { putBoolean(EXTRA_IS_SENSITIVE, true) }
        }
        clipboard.setPrimaryClip(clip)
        if (clearAfterSeconds != null) {
            scope.launch {
                delay((clearAfterSeconds * 1_000).milliseconds)
                val current = clipboard.primaryClip?.takeIf { it.itemCount > 0 }
                    ?.getItemAt(0)?.text?.toString()
                if (current == text) clipboard.clearPrimaryClip()
            }
        }
    }

    /** `ClipDescription.EXTRA_IS_SENSITIVE` (API 33); the literal works on older versions too (ignored there). */
    private const val EXTRA_IS_SENSITIVE = "android.content.extra.IS_SENSITIVE"
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private const val TICK_MS = 30_000L
