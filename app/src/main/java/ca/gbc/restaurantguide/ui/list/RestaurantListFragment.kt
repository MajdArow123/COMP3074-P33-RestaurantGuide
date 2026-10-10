package ca.gbc.restaurantguide.ui.list

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.MenuProvider
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ca.gbc.restaurantguide.R
import ca.gbc.restaurantguide.data.RestaurantRepository
import ca.gbc.restaurantguide.util.ARG_RESTAURANT_ID
import ca.gbc.restaurantguide.util.NO_RESTAURANT
import ca.gbc.restaurantguide.util.navigateSafely
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText

/** Home screen: list of saved restaurants with search (name or tag) and tag filter chips. */
class RestaurantListFragment : Fragment(R.layout.fragment_restaurant_list) {

    private lateinit var adapter: RestaurantAdapter
    private lateinit var searchInput: TextInputEditText
    private lateinit var tagChips: ChipGroup
    private lateinit var emptyText: TextView
    private var selectedTag: String? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Keep the selected tag chip after a screen rotation (the search text is kept already)
        savedInstanceState?.getString(STATE_SELECTED_TAG)?.let { selectedTag = it }

        searchInput = view.findViewById(R.id.search_input)
        tagChips = view.findViewById(R.id.chip_group_tags)
        emptyText = view.findViewById(R.id.text_empty)
        val recycler = view.findViewById<RecyclerView>(R.id.recycler_restaurants)
        val fab = view.findViewById<FloatingActionButton>(R.id.fab_add)

        adapter = RestaurantAdapter { restaurant ->
            navigateSafely(
                R.id.action_list_to_details,
                bundleOf(ARG_RESTAURANT_ID to restaurant.id)
            )
        }
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter

        searchInput.doAfterTextChanged { refreshList() }

        fab.setOnClickListener {
            navigateSafely(
                R.id.action_list_to_addEdit,
                bundleOf(ARG_RESTAURANT_ID to NO_RESTAURANT)
            )
        }

        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_list, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                if (menuItem.itemId == R.id.action_about) {
                    navigateSafely(R.id.action_list_to_about)
                    return true
                }
                return false
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onResume() {
        super.onResume()
        // Data may have changed on another screen (add / edit / delete)
        buildTagChips()
        refreshList()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_SELECTED_TAG, selectedTag)
    }

    private fun buildTagChips() {
        tagChips.setOnCheckedStateChangeListener(null)
        tagChips.removeAllViews()

        val tags = RestaurantRepository.allTags()
        if (selectedTag != null && tags.none { it.equals(selectedTag, ignoreCase = true) }) {
            selectedTag = null
        }

        for (tag in tags) {
            val chip = layoutInflater.inflate(R.layout.chip_filter, tagChips, false) as Chip
            chip.id = View.generateViewId()
            chip.text = tag
            tagChips.addView(chip)
            if (tag.equals(selectedTag, ignoreCase = true)) chip.isChecked = true
        }

        tagChips.setOnCheckedStateChangeListener { group, checkedIds ->
            selectedTag = checkedIds.firstOrNull()?.let { id ->
                group.findViewById<Chip>(id).text.toString()
            }
            refreshList()
        }
    }

    private fun refreshList() {
        val results = RestaurantRepository.search(searchInput.text?.toString().orEmpty(), selectedTag)
        adapter.submit(results)
        emptyText.visibility = if (results.isEmpty()) View.VISIBLE else View.GONE
    }

    companion object {
        private const val STATE_SELECTED_TAG = "selectedTag"
    }
}
