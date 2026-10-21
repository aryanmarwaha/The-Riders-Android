package org.rider.night.ui.pages.bottomNavPage.utils

import androidx.annotation.StringDef

object Constants {
    const val NAVIGATION_SUB_ROUTE = "NAVIGATION_SUB_ROUTE"

    @Retention(AnnotationRetention.SOURCE)
    @Target(
        AnnotationTarget.TYPE,
        AnnotationTarget.VALUE_PARAMETER
    )
    @StringDef(
        HandledSubRoutes.HOME,
        HandledSubRoutes.EXPLORE,
        HandledSubRoutes.RIDES,
        HandledSubRoutes.COMMUNITY,
        HandledSubRoutes.PROFILE
    )
    annotation class BottomNavSubRoute

    object HandledSubRoutes {
        const val HOME = "/"
        const val EXPLORE = "/explore"
        const val RIDES = "/rides"
        const val COMMUNITY = "/community"
        const val PROFILE = "/profile"
    }

    object Layout {

    }
}