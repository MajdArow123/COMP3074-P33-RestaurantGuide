package ca.gbc.restaurantguide.ui.splash

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import ca.gbc.restaurantguide.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Shows the logo for about 2 seconds, then opens the Restaurant List. */
class SplashFragment : Fragment(R.layout.fragment_splash) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            delay(SPLASH_DELAY_MS)
            val nav = findNavController()
            if (nav.currentDestination?.id == R.id.splashFragment) {
                nav.navigate(R.id.action_splash_to_list)
            }
        }
    }

    companion object {
        private const val SPLASH_DELAY_MS = 2000L
    }
}
