package ca.gbc.restaurantguide.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Queries on `tags` and on the `restaurant_tags` join table. */
@Dao
interface TagDao {

    /** Tags used by at least one restaurant: these become the filter chips on the list. */
    @Query(
        """
        SELECT * FROM tags
        WHERE id IN (SELECT tagId FROM restaurant_tags)
        ORDER BY name COLLATE NOCASE
        """
    )
    fun observeUsed(): Flow<List<TagEntity>>

    /** Every tag ever created: offered as chips on the Add/Edit screen. */
    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE")
    suspend fun getAll(): List<TagEntity>

    /** Case-insensitive thanks to the NOCASE column. */
    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): TagEntity?

    /** Returns the new id, or -1 if a tag with that name already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefs(refs: List<RestaurantTagCrossRef>)

    @Query("DELETE FROM restaurant_tags WHERE restaurantId = :restaurantId")
    suspend fun deleteCrossRefsForRestaurant(restaurantId: Long)
}
