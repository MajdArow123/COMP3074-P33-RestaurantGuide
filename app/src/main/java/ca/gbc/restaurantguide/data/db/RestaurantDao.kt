package ca.gbc.restaurantguide.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Queries on the `restaurants` table. Methods returning Flow re-emit automatically
 * whenever one of the tables they read from changes.
 */
@Dao
interface RestaurantDao {

    @Transaction
    @Query("SELECT * FROM restaurants ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<RestaurantWithDetails>>

    @Transaction
    @Query("SELECT * FROM restaurants WHERE id = :id")
    fun observeById(id: Long): Flow<RestaurantWithDetails?>

    @Transaction
    @Query("SELECT * FROM restaurants WHERE id = :id")
    suspend fun getById(id: Long): RestaurantWithDetails?

    /**
     * Name or any tag contains [query] (LIKE ignores case), and, when [tag] is not null,
     * the restaurant has exactly that tag. An empty query matches everything.
     * [query] must already have %, _ and \ escaped (see RestaurantRepository).
     */
    @Transaction
    @Query(
        """
        SELECT * FROM restaurants
        WHERE (
            name LIKE '%' || :query || '%' ESCAPE '\'
            OR id IN (
                SELECT rt.restaurantId FROM restaurant_tags rt
                JOIN tags t ON t.id = rt.tagId
                WHERE t.name LIKE '%' || :query || '%' ESCAPE '\'
            )
        )
        AND (
            :tag IS NULL OR id IN (
                SELECT rt.restaurantId FROM restaurant_tags rt
                JOIN tags t ON t.id = rt.tagId
                WHERE t.name = :tag
            )
        )
        ORDER BY name COLLATE NOCASE
        """
    )
    fun search(query: String, tag: String?): Flow<List<RestaurantWithDetails>>

    @Insert
    suspend fun insert(restaurant: RestaurantEntity): Long

    /** Returns the number of rows changed (0 if the restaurant no longer exists). */
    @Update
    suspend fun update(restaurant: RestaurantEntity): Int

    @Query("DELETE FROM restaurants WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE restaurants SET rating = :rating WHERE id = :id")
    suspend fun updateRating(id: Long, rating: Float)

    /** Restaurants whose address has not been placed on the map yet. */
    @Query("SELECT * FROM restaurants WHERE latitude IS NULL OR longitude IS NULL")
    suspend fun getWithoutPosition(): List<RestaurantEntity>

    /**
     * Saves a map position, but only while the address is still the one that was looked up
     * (if the user edited it in the meantime, nothing changes and 0 is returned).
     */
    @Query(
        """
        UPDATE restaurants SET latitude = :latitude, longitude = :longitude
        WHERE id = :id AND address = :address
        """
    )
    suspend fun updatePosition(id: Long, address: String, latitude: Double, longitude: Double): Int
}
