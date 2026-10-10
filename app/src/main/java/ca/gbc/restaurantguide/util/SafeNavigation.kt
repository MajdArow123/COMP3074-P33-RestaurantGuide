package ca.gbc.restaurantguide.util

import android.os.Bundle
import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController

/**
 * Navigates only if the action belongs to the screen that is showing right now.
 *
 * A fast double tap (or tapping two buttons at once) sends two clicks. The second click
 * arrives after the screen has already changed, and a plain navigate() then crashes with
 * "Navigation action cannot be found from the current destination".
 */
fun Fragment.navigateSafely(@IdRes actionId: Int, args: Bundle? = null) {
    val navController = findNavController()
    if (navController.currentDestination?.getAction(actionId) != null) {
        navController.navigate(actionId, args)
    }
}
