package ca.gbc.restaurantguide.ui.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ca.gbc.restaurantguide.data.RestaurantRepository
import ca.gbc.restaurantguide.model.Restaurant
import ca.gbc.restaurantguide.repository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * What the home list shows: the matching restaurants (already sorted) and whether a
 * search or tag filter is active, so the screen can pick the right empty message.
 */
data class ListState(
    val restaurants: List<Restaurant>,
    val isFiltering: Boolean
)

/**
 * State of the home list: the search text, the selected tag chip, the sort order and the
 * matching restaurants. Changing the query or tag re-runs the SQL search automatically;
 * changing the sort order re-sorts the current results.
 * Also handles swipe-to-delete and its Undo.
 */
class RestaurantListViewModel(
    private val repository: RestaurantRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    val query = MutableStateFlow("")

    /** Kept in SavedStateHandle so the selected chip survives rotation and process death. */
    val selectedTag: StateFlow<String?> = savedState.getStateFlow(KEY_SELECTED_TAG, null)

    /** Kept in SavedStateHandle so the chosen sort survives rotation. */
    val sortOrder: StateFlow<SortOrder> = savedState.getStateFlow(KEY_SORT, SortOrder.NAME)

    /** null while the first query is still loading (so the empty message does not flash). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<ListState?> =
        combine(query, selectedTag) { q, tag -> q to tag }
            .flatMapLatest { (q, tag) ->
                repository.search(q, tag).map { results ->
                    results to (q.isNotBlank() || tag != null)
                }
            }
            .combine(sortOrder) { (results, filtering), sort ->
                ListState(results.sortedWith(sort.comparator), filtering)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tags: StateFlow<List<String>> = repository.observeTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(text: String) {
        query.value = text
    }

    fun selectTag(tag: String?) {
        savedState[KEY_SELECTED_TAG] = tag
    }

    fun setSortOrder(order: SortOrder) {
        savedState[KEY_SORT] = order
    }

    /** The last swipe-delete, so Undo can wait for it to finish before re-inserting. */
    private var deleteJob: Job? = null

    /** Deletes a swiped restaurant. Its phones and tag links are removed by the database. */
    fun delete(restaurant: Restaurant) {
        deleteJob = viewModelScope.launch {
            try {
                repository.delete(restaurant.id)
            } catch (e: Exception) {
                // Nothing was deleted; the list simply keeps showing the restaurant
            }
        }
    }

    /**
     * Undo for swipe-to-delete: saves the restaurant again with the same id, phones,
     * tags, rating and date added, so it comes back exactly as it was.
     */
    fun restore(restaurant: Restaurant) {
        val pendingDelete = deleteJob
        viewModelScope.launch {
            try {
                pendingDelete?.join()
                repository.save(restaurant)
            } catch (e: Exception) {
                // Could not restore; the app keeps running
            }
        }
    }

    companion object {
        private const val KEY_SELECTED_TAG = "selectedTag"
        private const val KEY_SORT = "sortOrder"

        val Factory = viewModelFactory {
            initializer { RestaurantListViewModel(repository, createSavedStateHandle()) }
        }
    }
}
