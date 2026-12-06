package ca.gbc.restaurantguide

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import ca.gbc.restaurantguide.data.RestaurantRepository
import ca.gbc.restaurantguide.data.db.AppDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application class (registered in AndroidManifest.xml). It owns the single
 * RestaurantRepository that every ViewModel uses. The database is opened lazily,
 * the first time it is needed.
 */
class RestaurantGuideApp : Application() {

    val repository: RestaurantRepository by lazy {
        RestaurantRepository(AppDatabase.getInstance(this))
    }

    /** Background work that belongs to the whole app rather than to one screen. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // At every start, put the restaurants that have no map position yet on the map
        // (the sample restaurants right after installing). Screens showing them update by
        // themselves, because they observe the database.
        appScope.launch {
            try {
                repository.fillMissingPositions(this@RestaurantGuideApp)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // For example the database could not be opened: try again on the next start
                Log.w(TAG, "Could not look up the missing map positions", e)
            }
        }
    }

    private companion object {
        const val TAG = "RestaurantGuideApp"
    }
}

/** Shortcut used by the ViewModel factories to reach the shared repository. */
val CreationExtras.repository: RestaurantRepository
    get() = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as RestaurantGuideApp).repository
