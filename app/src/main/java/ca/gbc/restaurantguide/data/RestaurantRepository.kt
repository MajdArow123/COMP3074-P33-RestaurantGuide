package ca.gbc.restaurantguide.data

import ca.gbc.restaurantguide.model.Restaurant

/**
 * In-memory data source with sample restaurants for the UI prototype.
 * The screens only talk to this object, so swapping it for Room later
 * will not require changing the UI code much.
 */
object RestaurantRepository {

    private val restaurants = mutableListOf(
        Restaurant(
            id = 1, name = "Sansotei Ramen", address = "179 Dundas St W, Toronto, ON M5G 1C7",
            phones = listOf("647-748-3833"),
            description = "Ramen restaurant on Dundas Street West, downtown Toronto.",
            tags = listOf("Japanese", "Ramen"), rating = 4.5f
        ),
        Restaurant(
            id = 2, name = "Ramen Isshin", address = "421 College St, Toronto, ON M5T 1T1",
            phones = listOf("416-367-4013"),
            description = "Ramen restaurant on College Street, near Kensington Market.",
            tags = listOf("Japanese", "Ramen"), rating = 4f
        ),
        Restaurant(
            id = 3, name = "Shawarma Wrap & Roll", address = "519 Yonge St, Toronto, ON M4Y 1Y3",
            phones = listOf("416-929-9727"),
            description = "Shawarma wraps and rolls on Yonge Street.",
            tags = listOf("Middle Eastern", "Takeout"), rating = 4f
        ),
        Restaurant(
            id = 4, name = "Mars Uptown Diner", address = "2363 Yonge St, Toronto, ON M4P 2C8",
            phones = listOf("416-322-7111"),
            description = "Diner on Yonge Street in Toronto's Uptown area.",
            tags = listOf("Diner", "Canadian"), rating = 3.5f
        ),
        Restaurant(
            id = 5, name = "Regency Restaurant", address = "1423 Gerrard St E, Toronto, ON M4L 1Z7",
            phones = listOf("416-778-7366"),
            description = "Restaurant on Gerrard Street East in the Gerrard India Bazaar area.",
            tags = listOf("Indian", "Restaurant"), rating = 3.5f
        )
    )

    private var nextId = 7L

    fun getAll(): List<Restaurant> = restaurants.sortedBy { it.name.lowercase() }

    fun getById(id: Long): Restaurant? = restaurants.find { it.id == id }

    /** Search by name or tag text, optionally limited to one selected tag. */
    fun search(query: String, tag: String?): List<Restaurant> {
        val q = query.trim().lowercase()
        return getAll().filter { r ->
            val matchesQuery = q.isEmpty() ||
                r.name.lowercase().contains(q) ||
                r.tags.any { it.lowercase().contains(q) }
            val matchesTag = tag == null || r.tags.any { it.equals(tag, ignoreCase = true) }
            matchesQuery && matchesTag
        }
    }

    fun allTags(): List<String> =
        restaurants.flatMap { it.tags }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }

    /** Adds a new restaurant (id = 0) or replaces an existing one. Returns its id. */
    fun save(restaurant: Restaurant): Long {
        if (restaurant.id == 0L) {
            val newRestaurant = restaurant.copy(id = nextId++)
            restaurants.add(newRestaurant)
            return newRestaurant.id
        }
        val index = restaurants.indexOfFirst { it.id == restaurant.id }
        if (index >= 0) restaurants[index] = restaurant else restaurants.add(restaurant)
        return restaurant.id
    }

    fun updateRating(id: Long, rating: Float) {
        getById(id)?.let { save(it.copy(rating = rating)) }
    }

    fun delete(id: Long) {
        restaurants.removeAll { it.id == id }
    }
}
