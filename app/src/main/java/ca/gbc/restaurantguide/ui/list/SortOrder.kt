package ca.gbc.restaurantguide.ui.list

import ca.gbc.restaurantguide.model.Restaurant

/**
 * The three ways the home list can be sorted (chosen from the toolbar's Sort menu).
 * Sorting happens in memory on the search results, so it works together with search and tag filters.
 */
enum class SortOrder(val comparator: Comparator<Restaurant>) {
    /** Alphabetical, ignoring upper/lower case. */
    NAME(compareBy<Restaurant, String>(String.CASE_INSENSITIVE_ORDER) { it.name }),

    /** Best rated first; equal ratings are shown alphabetically. */
    RATING(compareByDescending<Restaurant> { it.rating }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }),

    /** Most recently added first. */
    NEWEST(compareByDescending<Restaurant> { it.createdAt }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
}
