package ca.gbc.restaurantguide.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ca.gbc.restaurantguide.data.RestaurantRepository
import ca.gbc.restaurantguide.model.Restaurant
import ca.gbc.restaurantguide.repository
import ca.gbc.restaurantguide.util.ARG_RESTAURANT_ID
import ca.gbc.restaurantguide.util.NO_RESTAURANT
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.Flow

/** Provides the restaurant shown on the full-screen map, and remembers the user's position. */
class FullMapViewModel(repository: RestaurantRepository, restaurantId: Long) : ViewModel() {

    val restaurant: Flow<Restaurant?> = repository.observeById(restaurantId)

    /** Position found with the my-location button; kept here so it survives rotation. */
    var myLocation: LatLng? = null

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val id = createSavedStateHandle().get<Long>(ARG_RESTAURANT_ID) ?: NO_RESTAURANT
                FullMapViewModel(repository, id)
            }
        }
    }
}
