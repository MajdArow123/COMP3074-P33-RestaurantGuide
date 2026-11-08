package ca.gbc.restaurantguide

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.MaterialToolbar

/** Single activity that hosts every screen as a Fragment (Navigation Component). */
class MainActivity : AppCompatActivity() {

    private lateinit var navController: NavController
    private lateinit var appBarConfiguration: AppBarConfiguration

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        val navHost = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHost.navController

        // Top-level screens: no back arrow
        appBarConfiguration = AppBarConfiguration(
            setOf(R.id.splashFragment, R.id.restaurantListFragment)
        )
        setupActionBarWithNavController(navController, appBarConfiguration)

        // Hide the toolbar on the Splash screen
        val appBar = findViewById<AppBarLayout>(R.id.app_bar)
        navController.addOnDestinationChangedListener { _, destination, _ ->
            appBar.visibility =
                if (destination.id == R.id.splashFragment) View.GONE else View.VISIBLE
        }
    }

    /**
     * The toolbar's back arrow behaves like the system Back button, so a screen can step in
     * first (the Add/Edit form asks "Discard changes?" before closing).
     */
    override fun onSupportNavigateUp(): Boolean {
        if (onBackPressedDispatcher.hasEnabledCallbacks()) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}
