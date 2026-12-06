package ca.gbc.restaurantguide.ui.edit

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ca.gbc.restaurantguide.data.RestaurantRepository
import ca.gbc.restaurantguide.model.Restaurant
import ca.gbc.restaurantguide.repository
import ca.gbc.restaurantguide.util.ARG_RESTAURANT_ID
import ca.gbc.restaurantguide.util.GeocodeResult
import ca.gbc.restaurantguide.util.GeocodingHelper
import ca.gbc.restaurantguide.util.NO_RESTAURANT
import kotlinx.coroutines.CancellationException

/**
 * Data side of the Add/Edit form: loads the restaurant being edited (if any) and the
 * existing tags, looks addresses up with the Geocoder, and saves the form. Field validation
 * stays in the fragment, because it shows the errors directly on the input fields.
 * [app] is only used to create the Geocoder.
 */
class AddEditViewModel(
    private val app: Application,
    private val repository: RestaurantRepository,
    val restaurantId: Long
) : ViewModel() {

    val isEditing: Boolean get() = restaurantId != NO_RESTAURANT

    /** The restaurant as it was loaded, so saving keeps fields the form does not show. */
    private var original: Restaurant? = null

    /**
     * The form's contents right after it was filled in (see the fragment's formSnapshot()).
     * Compared with the current contents on Back to decide whether to ask "Discard changes?".
     * Kept here so it survives rotation; null until the form has loaded.
     */
    var initialSnapshot: String? = null

    /**
     * Id of a new restaurant once it has been saved. If the screen was rotated during the save,
     * the form is still open; a second Save then updates that row instead of adding a copy.
     */
    private var savedId: Long? = null

    /** The last address found with the Format button, with its map position. */
    private var formatResult: GeocodeResult? = null

    /** What the form needs to fill itself in. */
    class FormData(val restaurant: Restaurant?, val allTags: List<String>)

    suspend fun loadForm(): FormData {
        val restaurant = if (isEditing) repository.getById(restaurantId) else null
        original = restaurant
        return FormData(restaurant, repository.getAllTags())
    }

    /**
     * Format button: asks the Geocoder for the full address and remembers its coordinates
     * for [save]. Returns null if the address was not found.
     */
    suspend fun formatAddress(address: String): GeocodeResult? {
        val result = GeocodingHelper.geocode(app, address)
        if (result != null) formatResult = result
        return result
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
            val location = findLocation(address, base)
            val restaurant = Restaurant(
                id = if (isEditing) restaurantId else savedId ?: 0L,
                name = name,
                address = address,
                phones = phones,
                description = description,
                tags = tags,
                rating = rating,
                latitude = location?.latitude,
                longitude = location?.longitude,
                createdAt = base?.createdAt ?: 0L
            )
            savedId = repository.save(restaurant)
            true
        } catch (e: CancellationException) {
            throw e // the screen closed: not a failure
        } catch (e: Exception) {
            Log.e(TAG, "Could not save restaurant", e)
            false
        }
    }

    /**
     * Coordinates belong to one exact address text. They are kept only while the address is
     * unchanged: the one found by Format, or the one saved before. If the user edited the
     * address afterwards, they are dropped and the address is looked up once more here.
     * Returns null if that fails too: the restaurant is then saved without a map position.
     */
    private suspend fun findLocation(address: String, base: Restaurant?): GeocodeResult? {
        formatResult?.let { if (it.formattedAddress == address) return it }
        val savedLat = base?.latitude
        val savedLng = base?.longitude
        if (base?.address == address && savedLat != null && savedLng != null) {
            return GeocodeResult(address, savedLat, savedLng)
        }
        return GeocodingHelper.geocode(app, address)
    }

    companion object {
        private const val TAG = "AddEditViewModel"

        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                val id = createSavedStateHandle().get<Long>(ARG_RESTAURANT_ID) ?: NO_RESTAURANT
                AddEditViewModel(app, repository, id)
            }
        }
    }
}
