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
import com.theriders.ui.pages.rideDetails.RideDetailsHost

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
                // Home refreshes too, then the new ride replaces the create flow on the stack.
                onViewRide = { rideId ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(
                        RIDE_CREATED_RESULT_KEY,
                        true
                    )
                    navController.navigate(Routes.RideDetails(rideId)) {
                        popUpTo<Routes.CreateRide> { inclusive = true }
                    }
                },
            )
        }
        composable<Routes.RideDetails> {
            RideDetailsHost(
                onClose = { navController.popBackStack() },
                // Login pops back here afterwards; the screen reloads for the logged-in viewer.
                onOpenLogin = { navController.navigate(Routes.Login) { launchSingleTop = true } },
            )
        }
    }
}

/**
 * Opened from another screen (Home, ride details, …) → go back to it; it reloads for the new session.
 * Login as the start destination → replace it with Home.
 */
private fun NavController.leaveLoginForHome() {
    if (previousBackStackEntry != null) {
        popBackStack()
        return
    }
    navigate(Routes.BottomNav) {
        popUpTo<Routes.Login> { inclusive = true }
        launchSingleTop = true
    }
}
