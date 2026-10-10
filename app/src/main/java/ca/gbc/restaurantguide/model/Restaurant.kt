package ca.gbc.restaurantguide.model

/**
 * One restaurant saved by the user.
 * In the UI prototype this lives in memory; in the next milestone it becomes a Room entity.
 */
data class Restaurant(
    val id: Long = 0L,
    val name: String,
    val address: String,
    val phones: List<String> = emptyList(),
    val description: String = "",
    val tags: List<String> = emptyList(),
    val rating: Float = 0f
)
