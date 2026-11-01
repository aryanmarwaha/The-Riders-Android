package com.theriders.graph

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.theriders.ui.pages.bottomNavPage.BottomNavPage
import com.theriders.ui.pages.login.LoginFlowHost

@Composable
fun MainNavGraph(
    startDestination: Routes,
    onCommand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable<Routes.Login> {
            LoginFlowHost(
                // TODO(profile-setup): route to profile setup when !effect.profileComplete.
                onLoginCompleted = { navController.leaveLoginForHome() },
                onContinueAsGuest = { navController.leaveLoginForHome() },
            )
        }
        composable<Routes.BottomNav> { BottomNavPage(onCommand, navController) }
    }
}

private fun NavController.leaveLoginForHome() {
    navigate(Routes.BottomNav) {
        popUpTo<Routes.Login> { inclusive = true }
        launchSingleTop = true
    }
}
