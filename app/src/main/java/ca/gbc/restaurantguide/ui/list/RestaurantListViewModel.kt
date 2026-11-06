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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/**
 * State of the home list: the search text, the selected tag chip, and the matching
 * restaurants. Changing the query or tag re-runs the SQL search automatically.
 */
class RestaurantListViewModel(
    repository: RestaurantRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    val query = MutableStateFlow("")

    /** Kept in SavedStateHandle so the selected chip survives rotation and process death. */
    val selectedTag: StateFlow<String?> = savedState.getStateFlow(KEY_SELECTED_TAG, null)

    /** null while the first query is still loading (so the empty message does not flash). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val restaurants: StateFlow<List<Restaurant>?> =
        combine(query, selectedTag) { q, tag -> q to tag }
            .flatMapLatest { (q, tag) -> repository.search(q, tag) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tags: StateFlow<List<String>> = repository.observeTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(text: String) {
        query.value = text
    }

    fun selectTag(tag: String?) {
        savedState[KEY_SELECTED_TAG] = tag
    }

    companion object {
        private const val KEY_SELECTED_TAG = "selectedTag"

        val Factory = viewModelFactory {
            initializer { RestaurantListViewModel(repository, createSavedStateHandle()) }
        }
    }
}
