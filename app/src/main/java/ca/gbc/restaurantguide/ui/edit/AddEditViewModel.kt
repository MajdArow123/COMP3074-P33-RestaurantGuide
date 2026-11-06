package ca.gbc.restaurantguide.ui.edit

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ca.gbc.restaurantguide.data.RestaurantRepository
import ca.gbc.restaurantguide.model.Restaurant
import ca.gbc.restaurantguide.repository
import ca.gbc.restaurantguide.util.ARG_RESTAURANT_ID
import ca.gbc.restaurantguide.util.NO_RESTAURANT
import kotlinx.coroutines.CancellationException

/**
 * Data side of the Add/Edit form: loads the restaurant being edited (if any) and the
 * existing tags, and saves the form. Field validation stays in the fragment, because
 * it shows the errors directly on the input fields.
 */
class AddEditViewModel(
    private val repository: RestaurantRepository,
    val restaurantId: Long
) : ViewModel() {

    val isEditing: Boolean get() = restaurantId != NO_RESTAURANT

    /** The restaurant as it was loaded, so saving keeps fields the form does not show. */
    private var original: Restaurant? = null

    /** What the form needs to fill itself in. */
    class FormData(val restaurant: Restaurant?, val allTags: List<String>)

    suspend fun loadForm(): FormData {
        val restaurant = if (isEditing) repository.getById(restaurantId) else null
        original = restaurant
        return FormData(restaurant, repository.getAllTags())
    }

    /** Returns true when saved, false if the database write failed. */
    suspend fun save(
        name: String,
        address: String,
        phones: List<String>,
        description: String,
        tags: List<String>,
        rating: Float
    ): Boolean {
        return try {
            // original is null if Android killed the app while the form was open
            val base = original ?: if (isEditing) repository.getById(restaurantId) else null
            val restaurant = Restaurant(
                id = if (isEditing) restaurantId else 0L,
                name = name,
                address = address,
                phones = phones,
                description = description,
                tags = tags,
                rating = rating,
                latitude = base?.latitude,
                longitude = base?.longitude,
                createdAt = base?.createdAt ?: 0L
            )
            repository.save(restaurant)
            true
        } catch (e: CancellationException) {
            throw e // the screen closed: not a failure
        } catch (e: Exception) {
            Log.e(TAG, "Could not save restaurant", e)
            false
        }
    }

    companion object {
        private const val TAG = "AddEditViewModel"

        val Factory = viewModelFactory {
            initializer {
                val id = createSavedStateHandle().get<Long>(ARG_RESTAURANT_ID) ?: NO_RESTAURANT
                AddEditViewModel(repository, id)
            }
        }
    }
}
