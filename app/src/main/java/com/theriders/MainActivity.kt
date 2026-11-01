package com.theriders

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theriders.graph.MainNavGraph
import com.theriders.ui.theme.TheRidersTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition {
            mainViewModel.startDestination.value == null
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TheRidersTheme {
                val startDestination by mainViewModel.startDestination.collectAsStateWithLifecycle()
                startDestination?.let { start ->
                    MainNavGraph(
                        startDestination = start,
                        onCommand = {}
                    )
                }
            }
        }
    }
}
