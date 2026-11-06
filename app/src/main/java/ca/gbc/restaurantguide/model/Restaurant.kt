package ca.gbc.restaurantguide.model

/**
 * One restaurant saved by the user, in the simple shape the screens use.
 * It is stored in Room across several tables (see data/db) and converted with toModel().
 */
data class Restaurant(
    val id: Long = 0L,
    val name: String,
    val address: String,
    val phones: List<String> = emptyList(),
    val description: String = "",
    val tags: List<String> = emptyList(),
    val rating: Float = 0f,
    /** Map position from the Geocoder; null until the address has been located. */
    val latitude: Double? = null,
    val longitude: Double? = null,
    /** When the restaurant was first added (0 = not saved yet). */
    val createdAt: Long = 0L
)
