package ca.gbc.restaurantguide.ui.map

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import ca.gbc.restaurantguide.R
import ca.gbc.restaurantguide.model.Restaurant
import ca.gbc.restaurantguide.util.RestaurantIntents
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

/**
 * Full-screen map. The map itself is still a placeholder image;
 * the Google Maps SDK (MapView + marker + my location) is added in the next phase.
 */
class FullMapFragment : Fragment(R.layout.fragment_full_map) {

    private val viewModel: FullMapViewModel by viewModels { FullMapViewModel.Factory }
    private var current: Restaurant? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val nameText = view.findViewById<TextView>(R.id.text_name)
        val addressText = view.findViewById<TextView>(R.id.text_address)

        view.findViewById<FloatingActionButton>(R.id.fab_my_location).setOnClickListener {
            Toast.makeText(requireContext(), R.string.location_coming_soon, Toast.LENGTH_SHORT).show()
        }
        view.findViewById<MaterialButton>(R.id.button_directions).setOnClickListener {
            current?.let { RestaurantIntents.directions(requireContext(), it.address) }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.restaurant.collect { restaurant ->
                    current = restaurant
                    nameText.text = restaurant?.name.orEmpty()
                    addressText.text = restaurant?.address.orEmpty()
                }
            }
        }
    }
}
