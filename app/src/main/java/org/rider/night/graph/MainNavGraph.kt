package org.rider.night.graph

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.rider.night.ui.pages.bottomNavPage.BottomNavPage

@Composable
fun MainNavGraph(onCommand: () -> Unit, modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Routes.BottomNav,
        modifier = modifier
    ) {
        composable<Routes.BottomNav> { BottomNavPage(onCommand, navController) }
    }
}