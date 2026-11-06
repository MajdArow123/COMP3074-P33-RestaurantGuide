package ca.gbc.restaurantguide.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

/** Queries on the `phones` table. Phones are always replaced as a whole list on save. */
@Dao
interface PhoneDao {

    @Insert
    suspend fun insertAll(phones: List<PhoneEntity>)

    @Query("DELETE FROM phones WHERE restaurantId = :restaurantId")
    suspend fun deleteForRestaurant(restaurantId: Long)
}
