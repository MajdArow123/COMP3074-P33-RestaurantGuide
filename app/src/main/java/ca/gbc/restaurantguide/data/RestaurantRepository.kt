package ca.gbc.restaurantguide.data

import android.content.Context
import androidx.room.withTransaction
import ca.gbc.restaurantguide.data.db.AppDatabase
import ca.gbc.restaurantguide.data.db.PhoneEntity
import ca.gbc.restaurantguide.data.db.RestaurantEntity
import ca.gbc.restaurantguide.data.db.RestaurantTagCrossRef
import ca.gbc.restaurantguide.data.db.TagEntity
import ca.gbc.restaurantguide.data.db.toModel
import ca.gbc.restaurantguide.model.Restaurant
import ca.gbc.restaurantguide.util.GeocodingHelper
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * The only class the screens use to read and write restaurants. It hides the Room tables
 * (restaurants, phones, tags, restaurant_tags) behind the simple [Restaurant] model.
 *
 * Reads are Flows that update by themselves when the data changes.
 * Writes run in NonCancellable: once started, a write always finishes, even if the
 * screen that started it closes or rotates half-way through.
 */
class RestaurantRepository(private val db: AppDatabase) {

    private val restaurantDao = db.restaurantDao()
    private val tagDao = db.tagDao()
    private val phoneDao = db.phoneDao()

    fun observeAll(): Flow<List<Restaurant>> =
        restaurantDao.observeAll().map { list -> list.map { it.toModel() } }

    /** Emits null if the restaurant does not exist (for example after it was deleted). */
    fun observeById(id: Long): Flow<Restaurant?> =
        restaurantDao.observeById(id).map { it?.toModel() }

    suspend fun getById(id: Long): Restaurant? = restaurantDao.getById(id)?.toModel()

    /** Search by name or tag text, optionally limited to one selected tag. */
    fun search(query: String, tag: String?): Flow<List<Restaurant>> =
        restaurantDao.search(escapeLike(query.trim()), tag)
            .map { list -> list.map { it.toModel() } }

    /** Names of tags that at least one restaurant uses (the list's filter chips). */
    fun observeTags(): Flow<List<String>> =
        tagDao.observeUsed().map { tags -> tags.map { it.name } }

    /** Names of every tag ever created (the Add/Edit chips). */
    suspend fun getAllTags(): List<String> = tagDao.getAll().map { it.name }

    /**
     * Adds a new restaurant (id = 0) or updates an existing one, replacing its phones and
     * tags. Everything happens in one transaction, so a failure leaves nothing half-saved.
     * Returns the restaurant's id.
     */
    suspend fun save(restaurant: Restaurant): Long = withContext(NonCancellable) {
        db.withTransaction {
            val entity = RestaurantEntity(
                id = restaurant.id,
                name = restaurant.name,
                address = restaurant.address,
                latitude = restaurant.latitude,
                longitude = restaurant.longitude,
                description = restaurant.description,
                rating = restaurant.rating,
                createdAt = if (restaurant.createdAt > 0) restaurant.createdAt else System.currentTimeMillis()
            )

            // update() changes 0 rows if the restaurant was deleted meanwhile: insert it again
            val id = if (restaurant.id == 0L || restaurantDao.update(entity) == 0) {
                restaurantDao.insert(entity)
            } else {
                restaurant.id
            }

            phoneDao.deleteForRestaurant(id)
            phoneDao.insertAll(restaurant.phones.map { PhoneEntity(restaurantId = id, number = it) })

            tagDao.deleteCrossRefsForRestaurant(id)
            val tagIds = restaurant.tags
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .mapNotNull { name -> findOrCreateTag(name) }
            tagDao.insertCrossRefs(tagIds.map { RestaurantTagCrossRef(restaurantId = id, tagId = it) })

            id
        }
    }

    suspend fun updateRating(id: Long, rating: Float) = withContext(NonCancellable) {
        restaurantDao.updateRating(id, rating)
    }

    /** Phones and tag links are removed automatically (CASCADE foreign keys). */
    suspend fun delete(id: Long) = withContext(NonCancellable) {
        restaurantDao.deleteById(id)
    }

    /**
     * Finds the map position of every restaurant that has none yet (the sample restaurants
     * after the first install, or one saved while the Geocoder could not find its address)
     * and saves it. Only latitude/longitude change: the address text stays as it was typed.
     * A restaurant the Geocoder cannot find is skipped and tried again on the next app start.
     */
    suspend fun fillMissingPositions(context: Context) {
        for (restaurant in restaurantDao.getWithoutPosition()) {
            val result = GeocodingHelper.geocode(context, restaurant.address) ?: continue
            withContext(NonCancellable) {
                restaurantDao.updatePosition(
                    restaurant.id, restaurant.address, result.latitude, result.longitude
                )
            }
        }
    }

    /** Returns the id of the tag with this name (any case), creating it if needed. */
    private suspend fun findOrCreateTag(name: String): Long? {
        val newId = tagDao.insert(TagEntity(name = name))
        return if (newId != -1L) newId else tagDao.findByName(name)?.id
    }

    /** Makes %, _ and \ typed by the user match literally inside SQL LIKE. */
    private fun escapeLike(text: String): String =
        text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}
