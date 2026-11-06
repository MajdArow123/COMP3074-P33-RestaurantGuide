package ca.gbc.restaurantguide.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ca.gbc.restaurantguide.data.RestaurantRepository
import ca.gbc.restaurantguide.model.Restaurant
import ca.gbc.restaurantguide.repository
import ca.gbc.restaurantguide.util.ARG_RESTAURANT_ID
import ca.gbc.restaurantguide.util.NO_RESTAURANT
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Loads one restaurant (by the id passed in the navigation arguments) and changes it. */
class RestaurantDetailsViewModel(
    private val repository: RestaurantRepository,
    private val restaurantId: Long
) : ViewModel() {

    /** Re-emits after every edit; emits null once the restaurant is deleted. */
    val restaurant: Flow<Restaurant?> = repository.observeById(restaurantId)

    fun setRating(rating: Float) {
        viewModelScope.launch { repository.updateRating(restaurantId, rating) }
    }

    /** Suspends until the row is gone, so the screen can close right after. */
    suspend fun delete() {
        repository.delete(restaurantId)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val id = createSavedStateHandle().get<Long>(ARG_RESTAURANT_ID) ?: NO_RESTAURANT
                RestaurantDetailsViewModel(repository, id)
            }
        }
    }
}
