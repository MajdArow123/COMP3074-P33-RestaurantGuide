package ca.gbc.restaurantguide

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import ca.gbc.restaurantguide.data.RestaurantRepository
import ca.gbc.restaurantguide.data.db.AppDatabase

/**
 * Application class (registered in AndroidManifest.xml). It owns the single
 * RestaurantRepository that every ViewModel uses. The database is opened lazily,
 * the first time a screen needs it.
 */
class RestaurantGuideApp : Application() {
    val repository: RestaurantRepository by lazy {
        RestaurantRepository(AppDatabase.getInstance(this))
    }
}

/** Shortcut used by the ViewModel factories to reach the shared repository. */
val CreationExtras.repository: RestaurantRepository
    get() = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as RestaurantGuideApp).repository
