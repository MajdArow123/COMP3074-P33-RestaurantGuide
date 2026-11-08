package ca.gbc.restaurantguide.ui.details

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.LinearLayout
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.bundleOf
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import ca.gbc.restaurantguide.R
import ca.gbc.restaurantguide.model.Restaurant
import ca.gbc.restaurantguide.util.ARG_RESTAURANT_ID
import ca.gbc.restaurantguide.util.NO_RESTAURANT
import ca.gbc.restaurantguide.util.RESTAURANT_ZOOM
import ca.gbc.restaurantguide.util.RestaurantIntents
import ca.gbc.restaurantguide.util.navigateSafely
import ca.gbc.restaurantguide.util.toLatLng
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/** Shows all information about one restaurant plus its actions. */
class RestaurantDetailsFragment : Fragment(R.layout.fragment_restaurant_details) {

    private val viewModel: RestaurantDetailsViewModel by viewModels { RestaurantDetailsViewModel.Factory }

    private var restaurantId: Long = NO_RESTAURANT
    /** Latest copy from the database; null until it has loaded. */
    private var current: Restaurant? = null
    private var deleteDialog: AlertDialog? = null
    private var shareDialog: AlertDialog? = null

    private lateinit var nameText: TextView
    private lateinit var ratingBar: RatingBar
    private lateinit var tagGroup: ChipGroup
    private lateinit var addressText: TextView
    private lateinit var phonesContainer: LinearLayout
    private lateinit var descriptionText: TextView
    private lateinit var descriptionTitle: TextView
    private lateinit var mapPlaceholder: View

    /** Small lite-mode map; null while the screen has no view (it must get our lifecycle calls). */
    private var mapView: MapView? = null
    /** Where the map preview points now, so a rating change does not redraw the map. */
    private var shownPosition: LatLng? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        restaurantId = arguments?.getLong(ARG_RESTAURANT_ID, NO_RESTAURANT) ?: NO_RESTAURANT

        nameText = view.findViewById(R.id.text_name)
        ratingBar = view.findViewById(R.id.rating_bar)
        tagGroup = view.findViewById(R.id.chip_group_tags)
        addressText = view.findViewById(R.id.text_address)
        phonesContainer = view.findViewById(R.id.container_phones)
        descriptionText = view.findViewById(R.id.text_description)
        descriptionTitle = view.findViewById(R.id.text_description_title)
        mapPlaceholder = view.findViewById(R.id.layout_map_placeholder)
        val mapView = view.findViewById<MapView>(R.id.map_view)
        mapView.onCreate(savedInstanceState?.getBundle(MAP_VIEW_STATE))
        this.mapView = mapView

        // The user can change the rating directly on this screen
        ratingBar.setOnRatingBarChangeListener { _, rating, fromUser ->
            if (fromUser) {
                viewModel.setRating(rating)
                Toast.makeText(requireContext(), getString(R.string.rating_updated, rating), Toast.LENGTH_SHORT).show()
            }
        }

        view.findViewById<View>(R.id.map_tap_target).setOnClickListener { openFullMap() }
        view.findViewById<MaterialButton>(R.id.button_full_map).setOnClickListener { openFullMap() }
        view.findViewById<MaterialButton>(R.id.button_directions).setOnClickListener {
            current?.let { RestaurantIntents.directions(requireContext(), it) }
        }
        view.findViewById<MaterialButton>(R.id.button_share).setOnClickListener {
            showShareOptions()
        }

        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_details, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean = when (menuItem.itemId) {
                R.id.action_edit -> {
                    navigateSafely(
                        R.id.action_details_to_addEdit,
                        bundleOf(ARG_RESTAURANT_ID to restaurantId)
                    )
                    true
                }
                R.id.action_delete -> {
                    confirmDelete()
                    true
                }
                else -> false
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)

        // Re-binds automatically after an edit or a rating change
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.restaurant.collect { restaurant ->
                    current = restaurant
                    if (restaurant == null) closeScreen() else bind(restaurant)
                }
            }
        }
    }

    /** Leaves this screen once; safe to call twice (delete + the database emitting null). */
    private fun closeScreen() {
        // The other call may already have closed the screen. The delete still finishes its
        // code afterwards (its database write cannot be cancelled), and findNavController()
        // would crash on a fragment that has left the screen.
        if (!isAdded || view == null) return
        val navController = findNavController()
        if (navController.currentDestination?.id == R.id.restaurantDetailsFragment) {
            navController.popBackStack()
        }
    }

    private fun bind(restaurant: Restaurant) {
        (requireActivity() as AppCompatActivity).supportActionBar?.title = restaurant.name
        nameText.text = restaurant.name
        ratingBar.rating = restaurant.rating
        addressText.text = restaurant.address

        tagGroup.removeAllViews()
        for (tag in restaurant.tags) {
            val chip = Chip(requireContext())
            chip.text = tag
            chip.isClickable = false
            tagGroup.addView(chip)
        }
        tagGroup.visibility = if (restaurant.tags.isEmpty()) View.GONE else View.VISIBLE

        phonesContainer.removeAllViews()
        for (phone in restaurant.phones) {
            val row = layoutInflater.inflate(R.layout.item_phone_row, phonesContainer, false)
            row.findViewById<TextView>(R.id.text_phone).text = phone
            row.setOnClickListener { RestaurantIntents.dial(requireContext(), phone) }
            phonesContainer.addView(row)
        }

        val hasDescription = restaurant.description.isNotBlank()
        descriptionText.text = restaurant.description
        descriptionText.visibility = if (hasDescription) View.VISIBLE else View.GONE
        descriptionTitle.visibility = if (hasDescription) View.VISIBLE else View.GONE

        showLocation(restaurant)
    }

    /** Map with a marker once the address has coordinates, otherwise the placeholder picture. */
    private fun showLocation(restaurant: Restaurant) {
        val mapView = mapView ?: return
        val position = restaurant.toLatLng()
        if (position == null) {
            mapView.visibility = View.INVISIBLE
            mapPlaceholder.visibility = View.VISIBLE
            shownPosition = null
            return
        }
        mapPlaceholder.visibility = View.GONE
        mapView.visibility = View.VISIBLE
        if (position == shownPosition) return
        shownPosition = position
        mapView.getMapAsync { map ->
            map.clear()
            map.addMarker(MarkerOptions().position(position).title(restaurant.name))
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(position, RESTAURANT_ZOOM))
        }
    }

    private fun openFullMap() {
        navigateSafely(
            R.id.action_details_to_map,
            bundleOf(ARG_RESTAURANT_ID to restaurantId)
        )
    }

    /**
     * Share button: lets the user pick Email (required feature), the normal share sheet,
     * or Facebook / X directly. A double tap opens only one dialog.
     */
    private fun showShareOptions() {
        if (shareDialog?.isShowing == true) return
        if (current == null) return
        val options = arrayOf(
            getString(R.string.share_email),
            getString(R.string.share_more_apps),
            getString(R.string.share_facebook),
            getString(R.string.share_x)
        )
        shareDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.share_with)
            .setItems(options) { _, which ->
                // Use the latest copy (the rating may have changed while the dialog was open)
                val restaurant = current ?: return@setItems
                val context = context ?: return@setItems
                when (which) {
                    0 -> RestaurantIntents.email(context, restaurant)
                    1 -> RestaurantIntents.share(context, restaurant)
                    2 -> RestaurantIntents.shareToFacebook(context, restaurant)
                    3 -> RestaurantIntents.shareToX(context, restaurant)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun confirmDelete() {
        // A double tap on Delete must not open two dialogs: the second one would still be
        // open after this screen closes, and its Delete button would crash the app.
        if (deleteDialog?.isShowing == true) return
        val restaurant = current ?: return
        deleteDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, restaurant.name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                Toast.makeText(requireContext(), R.string.restaurant_deleted, Toast.LENGTH_SHORT).show()
                viewLifecycleOwner.lifecycleScope.launch {
                    viewModel.delete()
                    closeScreen()
                }
            }
            .show()
    }

    // A MapView needs the fragment's lifecycle calls (onCreate is called in onViewCreated)

    override fun onStart() {
        super.onStart()
        mapView?.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView?.onResume()
    }

    override fun onPause() {
        mapView?.onPause()
        super.onPause()
    }

    override fun onStop() {
        mapView?.onStop()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // The map keeps its state in a Bundle of its own (as in Google's samples)
        val mapView = mapView ?: return
        val mapState = outState.getBundle(MAP_VIEW_STATE) ?: Bundle().also {
            outState.putBundle(MAP_VIEW_STATE, it)
        }
        mapView.onSaveInstanceState(mapState)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView?.onLowMemory()
    }

    override fun onDestroyView() {
        // Close the dialog with the screen (e.g. on rotation) so it does not leak
        deleteDialog?.dismiss()
        deleteDialog = null
        shareDialog?.dismiss()
        shareDialog = null
        mapView?.onDestroy()
        mapView = null
        shownPosition = null
        super.onDestroyView()
    }

    companion object {
        private const val MAP_VIEW_STATE = "mapViewState"
    }
}
