package com.theriders.graph

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.theriders.ui.pages.bottomNavPage.BottomNavPage
import com.theriders.ui.pages.createRide.CreateRideHost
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
        composable<Routes.BottomNav> { entry ->
            BottomNavPage(onCommand, navController, homeResults = entry.savedStateHandle)
        }
        composable<Routes.CreateRide> {
            CreateRideHost(
                onClose = { navController.popBackStack() },
                onPublished = {
                    navController.previousBackStackEntry?.savedStateHandle?.set(
                        RIDE_CREATED_RESULT_KEY,
                        true
                    )
                    navController.popBackStack()
                },
                // The draft is saved first; after login the user comes back to Home and can resume it.
                onOpenLogin = {
                    navController.popBackStack()
                    navController.navigate(Routes.Login) { launchSingleTop = true }
                },
            )
        }
    }
}

private fun NavController.leaveLoginForHome() {
    navigate(Routes.BottomNav) {
        popUpTo<Routes.Login> { inclusive = true }
        launchSingleTop = true
    }
}
