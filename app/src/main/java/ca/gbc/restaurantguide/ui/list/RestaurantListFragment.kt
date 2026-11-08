package ca.gbc.restaurantguide.ui.list

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.MenuProvider
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ca.gbc.restaurantguide.R
import ca.gbc.restaurantguide.model.Restaurant
import ca.gbc.restaurantguide.util.ARG_RESTAURANT_ID
import ca.gbc.restaurantguide.util.NO_RESTAURANT
import ca.gbc.restaurantguide.util.navigateSafely
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

/**
 * Home screen: list of saved restaurants with search (name or tag), tag filter chips,
 * a Sort menu (name / rating / newest) and swipe-to-delete with an Undo Snackbar.
 */
class RestaurantListFragment : Fragment(R.layout.fragment_restaurant_list) {

    private val viewModel: RestaurantListViewModel by viewModels { RestaurantListViewModel.Factory }

    private lateinit var adapter: RestaurantAdapter
    private lateinit var searchInput: TextInputEditText
    private lateinit var tagChips: ChipGroup
    private lateinit var emptyState: View
    private lateinit var emptyImage: ImageView
    private lateinit var emptyText: TextView
    private lateinit var fab: FloatingActionButton

    /** Tags the chips were last built from, so we only rebuild them when the tags change. */
    private var chipTags: List<String>? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        chipTags = null

        searchInput = view.findViewById(R.id.search_input)
        tagChips = view.findViewById(R.id.chip_group_tags)
        emptyState = view.findViewById(R.id.empty_state)
        emptyImage = view.findViewById(R.id.image_empty)
        emptyText = view.findViewById(R.id.text_empty)
        val recycler = view.findViewById<RecyclerView>(R.id.recycler_restaurants)
        fab = view.findViewById(R.id.fab_add)

        adapter = RestaurantAdapter { restaurant ->
            navigateSafely(
                R.id.action_list_to_details,
                bundleOf(ARG_RESTAURANT_ID to restaurant.id)
            )
        }
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter
        attachSwipeToDelete(recycler)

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

            override fun onPrepareMenu(menu: Menu) {
                // Tick the sort option that is currently in use
                val checkedId = when (viewModel.sortOrder.value) {
                    SortOrder.NAME -> R.id.sort_name
                    SortOrder.RATING -> R.id.sort_rating
                    SortOrder.NEWEST -> R.id.sort_newest
                }
                menu.findItem(checkedId)?.isChecked = true
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                val sort = when (menuItem.itemId) {
                    R.id.sort_name -> SortOrder.NAME
                    R.id.sort_rating -> SortOrder.RATING
                    R.id.sort_newest -> SortOrder.NEWEST
                    else -> null
                }
                if (sort != null) {
                    viewModel.setSortOrder(sort)
                    menuItem.isChecked = true
                    return true
                }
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
                    viewModel.state.collect { state ->
                        if (state == null) return@collect // still loading
                        adapter.submit(state.restaurants)
                        showEmptyState(state)
                    }
                }
            }
        }
    }

    /**
     * Two different empty messages: "No restaurants yet" (with an icon) when nothing has been
     * saved, and "No restaurants match your search" when a search or tag filter finds nothing.
     */
    private fun showEmptyState(state: ListState) {
        if (state.restaurants.isNotEmpty()) {
            emptyState.visibility = View.GONE
            return
        }
        emptyState.visibility = View.VISIBLE
        emptyImage.visibility = if (state.isFiltering) View.GONE else View.VISIBLE
        emptyText.setText(if (state.isFiltering) R.string.empty_list else R.string.empty_database)
    }

    /**
     * Swipe a card left or right to delete it. A Snackbar offers Undo, which saves the
     * same restaurant again (same id, phones, tags, rating and date added).
     */
    private fun attachSwipeToDelete(recycler: RecyclerView) {
        val callback = object : ItemTouchHelper.SimpleCallback(
            0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                val restaurant = adapter.itemAt(position)
                if (restaurant == null) {
                    // The list changed during the swipe: put the card back instead of crashing
                    if (position != RecyclerView.NO_POSITION) adapter.notifyItemChanged(position)
                    return
                }
                adapter.removeAt(position)
                viewModel.delete(restaurant)
                showUndoSnackbar(restaurant)
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(recycler)
    }

    private fun showUndoSnackbar(restaurant: Restaurant) {
        val root = view ?: return
        Snackbar.make(
            root,
            getString(R.string.restaurant_deleted_named, restaurant.name),
            Snackbar.LENGTH_LONG
        )
            .setAnchorView(fab)
            .setAction(R.string.undo) { viewModel.restore(restaurant) }
            .show()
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
