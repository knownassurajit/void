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
}
