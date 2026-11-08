package ca.gbc.restaurantguide.ui.list

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RatingBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import ca.gbc.restaurantguide.R
import ca.gbc.restaurantguide.model.Restaurant

/** Shows each restaurant as a card: name, stars + "★ 4.5" chip, tags, address and first phone. */
class RestaurantAdapter(
    private val onClick: (Restaurant) -> Unit
) : RecyclerView.Adapter<RestaurantAdapter.RestaurantViewHolder>() {

    private var items: List<Restaurant> = emptyList()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(newItems: List<Restaurant>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RestaurantViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_restaurant, parent, false)
        return RestaurantViewHolder(view)
    }

    override fun onBindViewHolder(holder: RestaurantViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    /** The restaurant shown at [position], or null if the position is no longer valid. */
    fun itemAt(position: Int): Restaurant? = items.getOrNull(position)

    /**
     * Removes a swiped card right away (before the database confirms), so the swiped view is
     * cleaned up properly. The database update that follows then sends the same list.
     */
    fun removeAt(position: Int) {
        if (position !in items.indices) return
        items = items.toMutableList().apply { removeAt(position) }
        notifyItemRemoved(position)
    }

    inner class RestaurantViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val name: TextView = view.findViewById(R.id.text_name)
        private val rating: RatingBar = view.findViewById(R.id.rating_bar)
        private val ratingValue: TextView = view.findViewById(R.id.text_rating)
        private val tags: TextView = view.findViewById(R.id.text_tags)
        private val address: TextView = view.findViewById(R.id.text_address)
        private val phone: TextView = view.findViewById(R.id.text_phone)

        fun bind(restaurant: Restaurant) {
            name.text = restaurant.name
            rating.rating = restaurant.rating
            ratingValue.text = itemView.context.getString(R.string.rating_chip, restaurant.rating)
            tags.text = restaurant.tags.joinToString("  ·  ")
            tags.visibility = if (restaurant.tags.isEmpty()) View.GONE else View.VISIBLE
            address.text = restaurant.address
            // Only the first phone fits on a card; all of them are on the Details screen
            val firstPhone = restaurant.phones.firstOrNull { it.isNotBlank() }
            phone.text = firstPhone.orEmpty()
            phone.visibility = if (firstPhone == null) View.GONE else View.VISIBLE
            itemView.setOnClickListener { onClick(restaurant) }
        }
    }
}
