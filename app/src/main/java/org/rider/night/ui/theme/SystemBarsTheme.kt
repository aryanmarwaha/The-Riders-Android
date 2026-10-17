package org.rider.night.ui.theme

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.WindowCompat

@Composable
fun SystemBarsTheme(isStatusBarLight: Boolean = false, isNavigationBarLight: Boolean = false) {
    val activity = LocalActivity.current as? Activity
    LaunchedEffect(activity, isStatusBarLight, isNavigationBarLight) {
        val window = activity?.window ?: return@LaunchedEffect
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = isStatusBarLight
            isAppearanceLightNavigationBars = isNavigationBarLight
        }
    }
}