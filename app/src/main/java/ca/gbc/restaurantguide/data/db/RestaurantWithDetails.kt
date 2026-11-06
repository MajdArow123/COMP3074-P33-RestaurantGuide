package ca.gbc.restaurantguide.data.db

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import ca.gbc.restaurantguide.model.Restaurant

/**
 * A restaurant row together with its phones and tags.
 * Room fills the two lists with extra queries, so DAO methods returning it need @Transaction.
 */
data class RestaurantWithDetails(
    @Embedded val restaurant: RestaurantEntity,
    @Relation(parentColumn = "id", entityColumn = "restaurantId")
    val phones: List<PhoneEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            RestaurantTagCrossRef::class,
            parentColumn = "restaurantId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity>
)

/** Converts the database shape into the simple model the screens use. */
fun RestaurantWithDetails.toModel(): Restaurant = Restaurant(
    id = restaurant.id,
    name = restaurant.name,
    address = restaurant.address,
    // Phone ids grow in insert order, so this keeps the order the user typed them in
    phones = phones.sortedBy { it.id }.map { it.number },
    description = restaurant.description,
    tags = tags.map { it.name }.sortedBy { it.lowercase() },
    rating = restaurant.rating,
    latitude = restaurant.latitude,
    longitude = restaurant.longitude,
    createdAt = restaurant.createdAt
)
