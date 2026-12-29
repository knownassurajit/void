package com.knownassurajit.app.launcher.voidlauncher.helper

import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.SwipeTarget
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.NavRouteKind

/**
 * Pure-Kotlin state and timing rules for Focus Mode.
 *
 * In Focus Mode:
 * - App Library (swipe up) and launcher Settings cannot be opened.
 * - Notification bar visibility and swipe-down follow the user's normal configuration.
 * - Left/right panels (Widgets, Notes, Notification Summary) and Home app launches stay usable.
 * - Exiting requires holding the Focus Mode footer button continuously for [EXIT_HOLD_DURATION_MS].
 */
object FocusModeHelper {
    const val EXIT_HOLD_DURATION_MS = 10_000L

    /** Clamped progress fraction in `0f..1f` for the Focus Mode exit hold ring. */
    fun holdProgress(elapsedMs: Long, targetMs: Long = EXIT_HOLD_DURATION_MS): Float {
        if (targetMs <= 0L) return 1f
        return (elapsedMs.coerceAtLeast(0L).toFloat() / targetMs.toFloat()).coerceIn(0f, 1f)
    }

    /** True once the exit button has been held long enough to show the confirmation dialog. */
    fun shouldPromptExit(elapsedMs: Long, targetMs: Long = EXIT_HOLD_DURATION_MS): Boolean =
        elapsedMs >= targetMs

    /** Filters a resolved Home swipe target according to Focus Mode restrictions. */
    fun effectiveSwipeTarget(target: SwipeTarget, focusModeEnabled: Boolean): SwipeTarget {
        if (!focusModeEnabled) return target
        return when (target) {
            is SwipeTarget.Panel -> when (target.route) {
                NavRouteKind.AppDrawer,
                NavRouteKind.Settings -> SwipeTarget.None
                else -> target
            }
            else -> target
        }
    }

    /**
     * Returns true when the launcher must immediately return to Home for Focus Mode:
     * - On any transition into Focus Mode (`false -> true`) regardless of the currently open screen.
     * - Whenever Focus Mode is already active and the user is on a restricted route (`AppDrawer` or `Settings`).
     */
    fun shouldNavigateHomeForFocusMode(
        previousFocusMode: Boolean?,
        focusModeEnabled: Boolean,
        currentRoute: NavRouteKind?,
    ): Boolean {
        if (!focusModeEnabled || currentRoute == null || currentRoute == NavRouteKind.Home) return false
        val justActivated = previousFocusMode == false
        val onRestrictedRoute = currentRoute == NavRouteKind.AppDrawer || currentRoute == NavRouteKind.Settings
        return justActivated || onRestrictedRoute
    }
}
