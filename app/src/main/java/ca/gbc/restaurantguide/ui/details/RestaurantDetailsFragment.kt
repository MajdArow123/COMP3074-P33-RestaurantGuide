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
import ca.gbc.restaurantguide.util.RestaurantIntents
import ca.gbc.restaurantguide.util.navigateSafely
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

    private lateinit var nameText: TextView
    private lateinit var ratingBar: RatingBar
    private lateinit var tagGroup: ChipGroup
    private lateinit var addressText: TextView
    private lateinit var phonesContainer: LinearLayout
    private lateinit var descriptionText: TextView
    private lateinit var descriptionTitle: TextView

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

        // The user can change the rating directly on this screen
        ratingBar.setOnRatingBarChangeListener { _, rating, fromUser ->
            if (fromUser) {
                viewModel.setRating(rating)
                Toast.makeText(requireContext(), getString(R.string.rating_updated, rating), Toast.LENGTH_SHORT).show()
            }
        }

        view.findViewById<View>(R.id.map_preview).setOnClickListener { openFullMap() }
        view.findViewById<MaterialButton>(R.id.button_full_map).setOnClickListener { openFullMap() }
        view.findViewById<MaterialButton>(R.id.button_directions).setOnClickListener {
            current?.let { RestaurantIntents.directions(requireContext(), it.address) }
        }
        view.findViewById<MaterialButton>(R.id.button_share).setOnClickListener {
            current?.let { RestaurantIntents.share(requireContext(), it) }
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
    }

    private fun openFullMap() {
        navigateSafely(
            R.id.action_details_to_map,
            bundleOf(ARG_RESTAURANT_ID to restaurantId)
        )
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

    override fun onDestroyView() {
        // Close the dialog with the screen (e.g. on rotation) so it does not leak
        deleteDialog?.dismiss()
        deleteDialog = null
        super.onDestroyView()
    }
}
