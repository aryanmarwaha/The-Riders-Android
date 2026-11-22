package com.theriders.graph

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.theriders.ui.pages.bottomNavPage.BottomNavPage
import com.theriders.ui.pages.chat.addMembers.AddMembersHost
import com.theriders.ui.pages.chat.info.ChatInfoHost
import com.theriders.ui.pages.chat.thread.ChatThreadHost
import com.theriders.ui.pages.createRide.CreateRideHost
import com.theriders.ui.pages.editRide.EditRideHost
import com.theriders.domain.notifications.model.NotificationDestination
import com.theriders.ui.pages.exploreRides.ExploreRidesHost
import com.theriders.ui.pages.login.LoginFlowHost
import com.theriders.ui.pages.notifications.list.NotificationsHost
import com.theriders.ui.pages.profile.developerOptions.DeveloperOptionsHost
import com.theriders.ui.pages.profile.edit.EditProfileHost
import com.theriders.ui.pages.profile.feedback.FeedbackHost
import com.theriders.ui.pages.profile.garage.GarageHost
import com.theriders.ui.pages.profile.garageBike.GarageBikeHost
import com.theriders.ui.pages.profile.myRides.MyRidesHost
import com.theriders.ui.pages.profile.notifications.NotificationSettingsHost
import com.theriders.ui.pages.profile.rider.RiderProfileHost
import com.theriders.ui.pages.profile.settings.SettingsHost
import com.theriders.ui.pages.rideDetails.RideDetailsHost

@Composable
fun MainNavGraph(
    startDestination: Routes,
    onCommand: () -> Unit,
    modifier: Modifier = Modifier,
    /** A chat to open (notification tap); [onChatOpened] is called once it has been navigated to. */
    pendingChatId: String? = null,
    onChatOpened: () -> Unit = {},
    /** A `theriders://…` link to open (notification tap); [onDeepLinkOpened] is called once handled. */
    pendingDeepLink: String? = null,
    onDeepLinkOpened: () -> Unit = {},
) {
    val navController = rememberNavController()
    LaunchedEffect(pendingDeepLink) {
        if (pendingDeepLink != null) {
            navController.openNotificationDestination(NotificationDestination.parse(pendingDeepLink))
            onDeepLinkOpened()
        }
    }
    LaunchedEffect(pendingChatId) {
        if (pendingChatId != null) {
            navController.navigate(Routes.ChatThread(pendingChatId)) { launchSingleTop = true }
            onChatOpened()
        }
    }
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = NavTransitions.enter,
        exitTransition = NavTransitions.exit,
        popEnterTransition = NavTransitions.popEnter,
        popExitTransition = NavTransitions.popExit,
    ) {
        // Login is a root swap, not a step forward: fade through instead of sliding.
        composable<Routes.Login>(
            enterTransition = NavTransitions.fadeThroughEnter,
            exitTransition = NavTransitions.fadeThroughExit,
            popEnterTransition = NavTransitions.fadeThroughEnter,
            popExitTransition = NavTransitions.fadeThroughExit,
        ) {
            LoginFlowHost(
                // TODO(profile-setup): route to profile setup when !effect.profileComplete.
                onLoginCompleted = { navController.leaveLoginForHome() },
                onContinueAsGuest = { navController.leaveLoginForHome() },
            )
        }
        // Only ever entered from Login (or cleared back to): fade through like Login itself.
        composable<Routes.BottomNav>(enterTransition = NavTransitions.fadeThroughEnter) { entry ->
            BottomNavPage(onCommand, navController, ridesResults = entry.savedStateHandle)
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
                // The rides feed refreshes too, then the new ride replaces the create flow on the stack.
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
        composable<Routes.RideDetails> { entry ->
            val rideEdited by entry.savedStateHandle
                .getStateFlow(RIDE_EDITED_RESULT_KEY, false)
                .collectAsStateWithLifecycle()
            RideDetailsHost(
                rideEdited = rideEdited,
                onRideEditedHandled = { entry.savedStateHandle[RIDE_EDITED_RESULT_KEY] = false },
                onOpenEdit = { rideId ->
                    navController.navigate(Routes.EditRide(rideId)) { launchSingleTop = true }
                },
                onClose = { navController.popBackStack() },
                // Login pops back here afterwards; the screen reloads for the logged-in viewer.
                onOpenLogin = { navController.navigate(Routes.Login) { launchSingleTop = true } },
                onOpenChat = { id ->
                    navController.navigate(Routes.ChatThread(id)) {
                        launchSingleTop = true
                    }
                },
                onOpenRider = { userId ->
                    navController.navigate(Routes.RiderProfile(userId)) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable<Routes.EditRide> {
            EditRideHost(
                onClose = { changed ->
                    if (changed) {
                        navController.previousBackStackEntry?.savedStateHandle?.set(
                            RIDE_EDITED_RESULT_KEY,
                            true
                        )
                    }
                    navController.popBackStack()
                },
                onSaved = { openChatId ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(
                        RIDE_EDITED_RESULT_KEY,
                        true
                    )
                    navController.popBackStack()
                    // "Save and tell the crew": the chat opens on top of the ride's details.
                    if (openChatId != null) {
                        navController.navigate(Routes.ChatThread(openChatId)) {
                            launchSingleTop = true
                        }
                    }
                },
                onOpenLogin = { navController.navigate(Routes.Login) { launchSingleTop = true } },
            )
        }
        composable<Routes.ChatThread> {
            ChatThreadHost(
                onClose = { navController.popBackStack() },
                onOpenInfo = { id ->
                    navController.navigate(Routes.ChatInfo(id)) {
                        launchSingleTop = true
                    }
                },
                onOpenRide = { rideId ->
                    navController.navigate(Routes.RideDetails(rideId)) {
                        launchSingleTop = true
                    }
                },
                onOpenRider = { userId ->
                    navController.navigate(Routes.RiderProfile(userId)) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable<Routes.ChatInfo> {
            ChatInfoHost(
                onClose = { navController.popBackStack() },
                // Left the chat: drop the thread too and go back to where it was opened from.
                onLeftChat = {
                    if (!navController.popBackStack<Routes.ChatThread>(inclusive = true)) navController.popBackStack()
                },
                onOpenRide = { rideId ->
                    navController.navigate(Routes.RideDetails(rideId)) {
                        launchSingleTop = true
                    }
                },
                onOpenAddMembers = { id ->
                    navController.navigate(Routes.ChatAddMembers(id)) {
                        launchSingleTop = true
                    }
                },
                onOpenRider = { userId ->
                    navController.navigate(Routes.RiderProfile(userId)) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable<Routes.ChatAddMembers> {
            AddMembersHost(onClose = { navController.popBackStack() })
        }

        // ---------------------------------------------------------------- profile / my account

        composable<Routes.EditProfile> {
            EditProfileHost(onClose = { navController.popBackStack() })
        }
        composable<Routes.Garage> {
            GarageHost(
                onClose = { navController.popBackStack() },
                onOpenBike = { id ->
                    navController.navigate(Routes.GarageBike(id)) {
                        launchSingleTop = true
                    }
                },
                onOpenLogin = { navController.navigate(Routes.Login) { launchSingleTop = true } },
            )
        }
        composable<Routes.GarageBike> {
            GarageBikeHost(onClose = { navController.popBackStack() })
        }
        composable<Routes.MyRides> {
            MyRidesHost(
                onClose = { navController.popBackStack() },
                onOpenRide = { id ->
                    navController.navigate(Routes.RideDetails(id)) {
                        launchSingleTop = true
                    }
                },
                onOpenLogin = { navController.navigate(Routes.Login) { launchSingleTop = true } },
            )
        }
        composable<Routes.ExploreRides> {
            ExploreRidesHost(
                onClose = { navController.popBackStack() },
                onOpenRide = { id ->
                    navController.navigate(Routes.RideDetails(id)) {
                        launchSingleTop = true
                    }
                },
                onOpenLogin = { navController.navigate(Routes.Login) { launchSingleTop = true } },
            )
        }
        composable<Routes.Settings> {
            SettingsHost(
                onClose = { navController.popBackStack() },
                onOpenNotifications = {
                    navController.navigate(Routes.NotificationSettings) {
                        launchSingleTop = true
                    }
                },
                onOpenEditProfile = {
                    navController.navigate(Routes.EditProfile) {
                        launchSingleTop = true
                    }
                },
                onSignedOut = { navController.navigateToLoginClearingStack() },
                onOpenDeveloperOptions = {
                    navController.navigate(Routes.DeveloperOptions) { launchSingleTop = true }
                },
            )
        }
        composable<Routes.Feedback> {
            FeedbackHost(
                onClose = { navController.popBackStack() },
                onOpenLogin = { navController.navigate(Routes.Login) { launchSingleTop = true } },
            )
        }
        composable<Routes.DeveloperOptions> {
            DeveloperOptionsHost(onClose = { navController.popBackStack() })
        }
        composable<Routes.NotificationSettings> {
            NotificationSettingsHost(onClose = { navController.popBackStack() })
        }
        composable<Routes.Notifications> {
            NotificationsHost(
                onClose = { navController.popBackStack() },
                onOpenLogin = { navController.navigate(Routes.Login) { launchSingleTop = true } },
                onOpen = { destination -> navController.openNotificationDestination(destination) },
            )
        }
        composable<Routes.RiderProfile> {
            RiderProfileHost(
                onClose = { navController.popBackStack() },
                onOpenRide = { id ->
                    navController.navigate(Routes.RideDetails(id)) {
                        launchSingleTop = true
                    }
                },
            )
        }
    }
}

/** Where a notification (or its tray push) leads. Unknown links open the Notifications screen. */
private fun NavController.openNotificationDestination(destination: NotificationDestination?) {
    val route: Routes = when (destination) {
        is NotificationDestination.Ride -> Routes.RideDetails(destination.rideId)
        is NotificationDestination.Chat -> Routes.ChatThread(destination.conversationId)
        NotificationDestination.EditProfile -> Routes.EditProfile
        NotificationDestination.Garage -> Routes.Garage
        NotificationDestination.Notifications, null -> Routes.Notifications
    }
    navigate(route) { launchSingleTop = true }
}

/** Logged out or account deleted: nothing behind Login, so back leaves the app. */
private fun NavController.navigateToLoginClearingStack() {
    navigate(Routes.Login) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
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
