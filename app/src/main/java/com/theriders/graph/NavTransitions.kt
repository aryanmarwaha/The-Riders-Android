package com.theriders.graph

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.navigation.NavBackStackEntry

/**
 * Motion for [MainNavGraph], following Material 3 motion:
 * - **Push / pop** (detail screens): shared-axis X. The new screen slides in from the end while fading in; the old
 *   one drifts a quarter width to the start and fades out. Pop (back, incl. predictive back) mirrors it.
 * - **Root changes** (login ↔ app): fade-through. The old screen fades out quickly, the new one fades and scales
 *   up from 92 %.
 *
 * Durations: 300 ms for movement (emphasized-decelerate in, emphasized-accelerate out), fades split 90/210 ms so the
 * two screens barely overlap. Respects the system "remove animations" setting through Compose's animation scale.
 */
object NavTransitions {

    const val DURATION_MS = 300
    private const val FADE_OUT_MS = 90
    private const val FADE_IN_MS = 210

    /** Material 3 "emphasized decelerate" / "emphasized accelerate". */
    private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    /** How far the screen underneath moves (fraction of the width). */
    private const val PARALLAX = 0.25f

    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        slideIntoContainer(
            AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = tween(DURATION_MS, easing = EmphasizedDecelerate),
        ) + fadeIn(tween(FADE_IN_MS, delayMillis = FADE_OUT_MS, easing = LinearOutSlowInEasing))
    }

    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        slideOutOfContainer(
            AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = tween(DURATION_MS, easing = EmphasizedAccelerate),
            targetOffset = { (it * PARALLAX).toInt() },
        ) + fadeOut(tween(FADE_OUT_MS, easing = FastOutLinearInEasing))
    }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        slideIntoContainer(
            AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = tween(DURATION_MS, easing = EmphasizedDecelerate),
            initialOffset = { (it * PARALLAX).toInt() },
        ) + fadeIn(tween(FADE_IN_MS, delayMillis = FADE_OUT_MS, easing = LinearOutSlowInEasing))
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        slideOutOfContainer(
            AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = tween(DURATION_MS, easing = EmphasizedAccelerate),
        ) + fadeOut(tween(FADE_OUT_MS, easing = FastOutLinearInEasing))
    }

    /** Fade-through for root swaps (login ↔ app). */
    val fadeThroughEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition =
        {
            fadeIn(tween(FADE_IN_MS, delayMillis = FADE_OUT_MS, easing = LinearOutSlowInEasing)) +
                    scaleIn(
                        tween(
                            FADE_IN_MS,
                            delayMillis = FADE_OUT_MS,
                            easing = EmphasizedDecelerate
                        ), initialScale = 0.92f
                    )
        }

    val fadeThroughExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        fadeOut(tween(FADE_OUT_MS, easing = FastOutLinearInEasing)) +
                scaleOut(tween(FADE_OUT_MS, easing = FastOutLinearInEasing), targetScale = 1.02f)
    }
}
