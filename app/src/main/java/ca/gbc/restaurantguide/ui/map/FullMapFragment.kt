package ca.gbc.restaurantguide.ui.map

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import ca.gbc.restaurantguide.R
import ca.gbc.restaurantguide.data.RestaurantRepository
import ca.gbc.restaurantguide.util.ARG_RESTAURANT_ID
import ca.gbc.restaurantguide.util.NO_RESTAURANT
import ca.gbc.restaurantguide.util.RestaurantIntents
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton

/**
 * Full-screen map. In the UI prototype the map is a placeholder image;
 * the Google Maps SDK (MapView + marker + my location) is added in the Functional Prototype.
 */
class FullMapFragment : Fragment(R.layout.fragment_full_map) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val id = arguments?.getLong(ARG_RESTAURANT_ID, NO_RESTAURANT) ?: NO_RESTAURANT
        val restaurant = RestaurantRepository.getById(id)

        view.findViewById<TextView>(R.id.text_name).text = restaurant?.name.orEmpty()
        view.findViewById<TextView>(R.id.text_address).text = restaurant?.address.orEmpty()

        view.findViewById<FloatingActionButton>(R.id.fab_my_location).setOnClickListener {
            Toast.makeText(requireContext(), R.string.location_coming_soon, Toast.LENGTH_SHORT).show()
        }
        view.findViewById<MaterialButton>(R.id.button_directions).setOnClickListener {
            restaurant?.let { RestaurantIntents.directions(requireContext(), it.address) }
        }
    }
}
