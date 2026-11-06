package ca.gbc.restaurantguide.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One row of the `restaurants` table. Phones and tags live in their own tables. */
@Entity(tableName = "restaurants")
data class RestaurantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val address: String,
    /** Filled in by the Geocoder (next phase); null when the address could not be located. */
    val latitude: Double? = null,
    val longitude: Double? = null,
    val description: String = "",
    val rating: Float = 0f,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * One phone number of a restaurant (a restaurant can have many).
 * CASCADE: deleting the restaurant deletes its phones too.
 */
@Entity(
    tableName = "phones",
    foreignKeys = [
        ForeignKey(
            entity = RestaurantEntity::class,
            parentColumns = ["id"],
            childColumns = ["restaurantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("restaurantId")]
)
data class PhoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val restaurantId: Long,
    val number: String
)

/**
 * A tag such as "Japanese". The name is stored as typed, but NOCASE collation makes
 * "japanese" and "Japanese" the same tag (the unique index and `=` comparisons ignore case).
 */
@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String
)

/** Join table for the many-to-many link between restaurants and tags. */
@Entity(
    tableName = "restaurant_tags",
    primaryKeys = ["restaurantId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = RestaurantEntity::class,
            parentColumns = ["id"],
            childColumns = ["restaurantId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("restaurantId"), Index("tagId")]
)
data class RestaurantTagCrossRef(
    val restaurantId: Long,
    val tagId: Long
)
