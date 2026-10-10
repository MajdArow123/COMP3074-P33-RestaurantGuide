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

    inner class RestaurantViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val name: TextView = view.findViewById(R.id.text_name)
        private val rating: RatingBar = view.findViewById(R.id.rating_bar)
        private val ratingValue: TextView = view.findViewById(R.id.text_rating)
        private val tags: TextView = view.findViewById(R.id.text_tags)
        private val address: TextView = view.findViewById(R.id.text_address)

        fun bind(restaurant: Restaurant) {
            name.text = restaurant.name
            rating.rating = restaurant.rating
            ratingValue.text = String.format("%.1f", restaurant.rating)
            tags.text = restaurant.tags.joinToString("  ·  ")
            tags.visibility = if (restaurant.tags.isEmpty()) View.GONE else View.VISIBLE
            address.text = restaurant.address
            itemView.setOnClickListener { onClick(restaurant) }
        }
    }
}
