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
            id = 1, name = "Sakura Sushi Bar", address = "401 Spadina Ave, Toronto, ON",
            phones = listOf("416-555-0141"),
            description = "Fresh sushi and ramen. Try the salmon aburi roll.",
            tags = listOf("Japanese", "Sushi"), rating = 4.5f
        ),
        Restaurant(
            id = 2, name = "Nonna's Trattoria", address = "88 College St, Toronto, ON",
            phones = listOf("416-555-0177", "416-555-0178"),
            description = "Homemade pasta, cozy place for dinner with family.",
            tags = listOf("Italian", "Pasta"), rating = 4f
        ),
        Restaurant(
            id = 3, name = "Shawarma Corner", address = "250 Yonge St, Toronto, ON",
            phones = listOf("647-555-0102"),
            description = "Quick and cheap lunch near campus. Big portions.",
            tags = listOf("Middle Eastern", "Takeout"), rating = 4.5f
        ),
        Restaurant(
            id = 4, name = "Maple Leaf Diner", address = "12 Front St E, Toronto, ON",
            phones = listOf("416-555-0199"),
            description = "Classic breakfast all day.",
            tags = listOf("Breakfast", "Canadian"), rating = 3.5f
        ),
        Restaurant(
            id = 5, name = "Green Bowl Café", address = "300 Bloor St W, Toronto, ON",
            phones = emptyList(),
            description = "Healthy bowls, smoothies and good coffee.",
            tags = listOf("Vegan", "Café"), rating = 4f
        ),
        Restaurant(
            id = 6, name = "Spice Route Kitchen", address = "1500 Gerrard St E, Toronto, ON",
            phones = listOf("416-555-0123"),
            description = "Spicy curries and fresh naan.",
            tags = listOf("Indian", "Takeout"), rating = 3f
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
