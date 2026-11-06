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
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ca.gbc.restaurantguide.R
import ca.gbc.restaurantguide.util.ARG_RESTAURANT_ID
import ca.gbc.restaurantguide.util.NO_RESTAURANT
import ca.gbc.restaurantguide.util.navigateSafely
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

/** Home screen: list of saved restaurants with search (name or tag) and tag filter chips. */
class RestaurantListFragment : Fragment(R.layout.fragment_restaurant_list) {

    private val viewModel: RestaurantListViewModel by viewModels { RestaurantListViewModel.Factory }

    private lateinit var adapter: RestaurantAdapter
    private lateinit var searchInput: TextInputEditText
    private lateinit var tagChips: ChipGroup
    private lateinit var emptyText: TextView

    /** Tags the chips were last built from, so we only rebuild them when the tags change. */
    private var chipTags: List<String>? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        chipTags = null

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

        searchInput.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }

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

        // The lists update by themselves whenever the database changes (add / edit / delete)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.tags.collect { tags ->
                        if (tags != chipTags) buildTagChips(tags)
                    }
                }
                launch {
                    viewModel.restaurants.collect { results ->
                        if (results == null) return@collect // still loading
                        adapter.submit(results)
                        emptyText.visibility = if (results.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
            }
        }
    }

    private fun buildTagChips(tags: List<String>) {
        chipTags = tags
        tagChips.setOnCheckedStateChangeListener(null)
        tagChips.removeAllViews()

        // The selected tag may be gone (its last restaurant was deleted or edited)
        val selectedTag = viewModel.selectedTag.value
        if (selectedTag != null && tags.none { it.equals(selectedTag, ignoreCase = true) }) {
            viewModel.selectTag(null)
        }

        for (tag in tags) {
            val chip = layoutInflater.inflate(R.layout.chip_filter, tagChips, false) as Chip
            chip.id = View.generateViewId()
            chip.text = tag
            tagChips.addView(chip)
            if (tag.equals(viewModel.selectedTag.value, ignoreCase = true)) chip.isChecked = true
        }

        tagChips.setOnCheckedStateChangeListener { group, checkedIds ->
            viewModel.selectTag(checkedIds.firstOrNull()?.let { id ->
                group.findViewById<Chip>(id)?.text?.toString()
            })
        }
    }
}
